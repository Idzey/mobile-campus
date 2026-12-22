package com.mobilecampus.weather

import com.google.gson.annotations.SerializedName
import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

interface WeatherApi {
    @GET("v1/forecast")
    fun forecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m",
        @Query("daily") daily: String = "weather_code,temperature_2m_max,temperature_2m_min",
        @Query("timezone") timezone: String = "auto",
        @Query("wind_speed_unit") windUnit: String = "ms",
        @Query("forecast_days") days: Int = 5
    ): Call<WeatherResponse>
}

interface GeocodingApi {
    @GET("v1/search")
    fun search(
        @Query("name") name: String,
        @Query("count") count: Int = 8,
        @Query("language") language: String = "ru"
    ): Call<GeocodingResponse>
}

object RetrofitClient {
    private fun retrofit(baseUrl: String): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val weather: WeatherApi = retrofit("https://api.open-meteo.com/")
        .create(WeatherApi::class.java)
    val geocoding: GeocodingApi = retrofit("https://geocoding-api.open-meteo.com/")
        .create(GeocodingApi::class.java)
}

data class City(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val country: String? = null,
    val admin1: String? = null
) {
    val label: String
        get() = listOfNotNull(name, country).distinct().joinToString(", ")
    val searchLabel: String
        get() = listOfNotNull(name, admin1, country).distinct().joinToString(", ")
}

data class GeocodingResponse(val results: List<City>? = null)

data class WeatherResponse(
    val current: CurrentWeather?,
    val daily: DailyWeather?
)

data class CurrentWeather(
    val time: String?,
    @SerializedName("temperature_2m") val temperature: Double?,
    @SerializedName("apparent_temperature") val feelsLike: Double?,
    @SerializedName("relative_humidity_2m") val humidity: Int?,
    @SerializedName("wind_speed_10m") val wind: Double?,
    @SerializedName("weather_code") val weatherCode: Int?,
    @SerializedName("is_day") val isDay: Int?
)

data class DailyWeather(
    val time: List<String>?,
    @SerializedName("weather_code") val weatherCodes: List<Int?>?,
    @SerializedName("temperature_2m_max") val max: List<Double?>?,
    @SerializedName("temperature_2m_min") val min: List<Double?>?
)
