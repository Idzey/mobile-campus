package com.mobilecampus.weather

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import com.google.gson.Gson
import com.mobilecampus.weather.databinding.ActivityMainBinding
import com.mobilecampus.weather.databinding.ItemForecastBinding
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

class MainActivity : Activity() {
    private lateinit var binding: ActivityMainBinding
    private val preferences by lazy { getSharedPreferences("weather_cache", MODE_PRIVATE) }
    private val gson = Gson()
    private val russian = Locale.forLanguageTag("ru-RU")
    private var city = City("Москва", 55.7558, 37.6176, "Россия")
    private var weatherCall: Call<WeatherResponse>? = null
    private var searchCall: Call<GeocodingResponse>? = null
    private var searchLoading = false
    private var weatherLoading = false
    private var hasWeather = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.profileButton.setOnClickListener {
            startActivity(Intent(this, AccountActivity::class.java))
        }
        binding.refreshButton.setOnClickListener {
            Analytics.event("weather_refresh")
            loadWeather()
        }
        binding.searchButton.setOnClickListener { searchCity() }
        binding.cityInput.setOnEditorActionListener { _, action, _ ->
            if (action == EditorInfo.IME_ACTION_SEARCH) {
                searchCity()
                true
            } else false
        }

        runCatching {
            preferences.getString("city", null)?.let { gson.fromJson(it, City::class.java) }
        }.getOrNull()?.let { city = it }
        binding.location.text = city.label
        runCatching {
            preferences.getString("weather", null)?.let { gson.fromJson(it, WeatherResponse::class.java) }
        }.getOrNull()?.takeIf { it.current != null }?.let {
            renderWeather(it)
            binding.statusText.text = "Сохранённый прогноз"
        }
        loadWeather()
    }

    private fun searchCity() {
        val query = binding.cityInput.text.toString().trim()
        if (query.length < 2) {
            binding.cityInput.error = "Введите хотя бы 2 символа"
            return
        }
        (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager)
            .hideSoftInputFromWindow(binding.cityInput.windowToken, 0)
        searchCall?.cancel()
        Analytics.event("city_search")
        searchLoading = true
        updateProgress()
        val call = RetrofitClient.geocoding.search(query)
        searchCall = call
        call.enqueue(object : Callback<GeocodingResponse> {
            override fun onResponse(call: Call<GeocodingResponse>, response: Response<GeocodingResponse>) {
                if (call !== searchCall || isFinishing || isDestroyed) return
                searchLoading = false
                updateProgress()
                if (!response.isSuccessful) {
                    showSearchError("Ошибка поиска (HTTP ${response.code()})")
                    return
                }
                val results = response.body()?.results.orEmpty()
                if (results.isEmpty()) {
                    showSearchError("Город не найден. Попробуйте другое название.")
                    return
                }
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Выберите город")
                    .setItems(results.map { it.searchLabel }.toTypedArray()) { _, index ->
                        selectCity(results[index])
                    }
                    .setNegativeButton("Отмена", null)
                    .show()
            }

            override fun onFailure(call: Call<GeocodingResponse>, t: Throwable) {
                if (call !== searchCall || isFinishing || isDestroyed) return
                searchLoading = false
                updateProgress()
                showSearchError("Не удалось найти город. Проверьте подключение к интернету.")
            }
        })
    }

    private fun showSearchError(message: String) {
        binding.cityInput.error = message
    }

    private fun selectCity(selected: City) {
        city = selected
        binding.cityInput.text.clear()
        preferences.edit().putString("city", gson.toJson(city)).remove("weather").apply()
        clearWeather()
        Analytics.event("city_selected")
        loadWeather()
    }

    private fun clearWeather() {
        hasWeather = false
        binding.location.text = city.label
        binding.dateText.text = "Погода сейчас"
        binding.temperature.text = "—°"
        binding.condition.text = "Ожидаем данные"
        binding.weatherIcon.setImageResource(R.drawable.ic_partly_cloudy)
        binding.rangeText.text = "Макс. —     Мин. —"
        binding.feelsLike.text = "—"
        binding.humidity.text = "—"
        binding.wind.text = "—"
        binding.forecastList.removeAllViews()
        binding.forecastList.addView(binding.emptyForecast)
    }

    private fun loadWeather() {
        weatherCall?.cancel()
        weatherLoading = true
        binding.statusText.text = if (hasWeather) "Обновляем прогноз…" else "Получаем прогноз…"
        updateProgress()
        val call = RetrofitClient.weather.forecast(city.latitude, city.longitude)
        weatherCall = call
        call.enqueue(object : Callback<WeatherResponse> {
            override fun onResponse(call: Call<WeatherResponse>, response: Response<WeatherResponse>) {
                if (call !== weatherCall || isFinishing || isDestroyed) return
                weatherLoading = false
                updateProgress()
                val weather = response.body()
                if (response.isSuccessful && weather?.current != null) {
                    renderWeather(weather)
                    preferences.edit().putString("weather", gson.toJson(weather)).apply()
                    binding.statusText.text = "Прогноз обновлён"
                    Log.i("QuietSkyWeather", "Weather API HTTP ${response.code()}, city=${city.name}")
                    Analytics.event("weather_loaded")
                } else {
                    weatherError("Ошибка получения прогноза (HTTP ${response.code()})")
                }
            }

            override fun onFailure(call: Call<WeatherResponse>, t: Throwable) {
                if (call !== weatherCall || isFinishing || isDestroyed) return
                weatherLoading = false
                updateProgress()
                Log.w("QuietSkyWeather", "Forecast request failed", t)
                weatherError("Нет связи с погодным API. Повторите запрос.")
            }
        })
    }

    private fun weatherError(message: String) {
        binding.statusText.text = if (hasWeather) "Сохранённый прогноз. $message" else message
        if (!hasWeather) binding.condition.text = "Нет данных"
        Analytics.event("weather_error")
    }

    private fun updateProgress() {
        binding.progress.visibility = if (searchLoading || weatherLoading) View.VISIBLE else View.GONE
        binding.searchButton.isEnabled = !searchLoading
        binding.refreshButton.isEnabled = !weatherLoading
    }

    private fun renderWeather(weather: WeatherResponse) {
        val current = weather.current ?: return
        hasWeather = true
        binding.location.text = city.label
        binding.dateText.text = current.time?.let { time ->
            runCatching {
                LocalDateTime.parse(time).format(DateTimeFormatter.ofPattern("d MMMM, HH:mm", russian))
            }.getOrDefault(time)
        } ?: "Погода сейчас"
        binding.temperature.text = degrees(current.temperature)
        binding.condition.text = weatherDescription(current.weatherCode)
        binding.weatherIcon.setImageResource(weatherIcon(current.weatherCode, current.isDay != 0))
        binding.feelsLike.text = degrees(current.feelsLike)
        binding.humidity.text = current.humidity?.let { "$it%" } ?: "—"
        binding.wind.text = current.wind?.let { String.format(russian, "%.1f", it) } ?: "—"
        val daily = weather.daily
        binding.rangeText.text = "Макс. ${degrees(daily?.max?.firstOrNull())}     Мин. ${degrees(daily?.min?.firstOrNull())}"
        binding.forecastList.removeAllViews()
        val dates = daily?.time.orEmpty()
        if (dates.isEmpty()) {
            binding.forecastList.addView(binding.emptyForecast)
        } else {
            dates.forEachIndexed { index, date ->
                val row = ItemForecastBinding.inflate(layoutInflater, binding.forecastList, false)
                row.day.text = if (index == 0) "Сегодня" else runCatching {
                    LocalDate.parse(date).format(DateTimeFormatter.ofPattern("EEE, d MMM", russian))
                        .replaceFirstChar { it.titlecase(russian) }
                }.getOrDefault(date)
                val code = daily?.weatherCodes?.getOrNull(index)
                row.icon.setImageResource(weatherIcon(code))
                row.icon.contentDescription = weatherDescription(code)
                row.min.text = degrees(daily?.min?.getOrNull(index))
                row.max.text = degrees(daily?.max?.getOrNull(index))
                row.divider.visibility = if (index == dates.lastIndex) View.GONE else View.VISIBLE
                binding.forecastList.addView(row.root)
            }
        }
    }

    private fun degrees(value: Double?): String = value?.let { "${it.roundToInt()}°" } ?: "—"

    override fun onDestroy() {
        weatherCall?.cancel()
        searchCall?.cancel()
        super.onDestroy()
    }
}

private fun weatherDescription(code: Int?): String = when (code) {
    0 -> "Ясно"
    1, 2 -> "Переменная облачность"
    3 -> "Пасмурно"
    45, 48 -> "Туман"
    51, 53, 55, 56, 57 -> "Морось"
    61, 63, 65, 66, 67 -> "Дождь"
    71, 73, 75, 77, 85, 86 -> "Снег"
    80, 81, 82 -> "Ливень"
    95, 96, 99 -> "Гроза"
    else -> "Нет данных"
}

private fun weatherIcon(code: Int?, isDay: Boolean = true): Int = when (code) {
    0 -> if (isDay) R.drawable.ic_sun else R.drawable.ic_moon
    1, 2 -> if (isDay) R.drawable.ic_partly_cloudy else R.drawable.ic_moon
    45, 48 -> R.drawable.ic_fog
    51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> R.drawable.ic_rain
    71, 73, 75, 77, 85, 86 -> R.drawable.ic_snow
    95, 96, 99 -> R.drawable.ic_storm
    else -> R.drawable.ic_cloud
}
