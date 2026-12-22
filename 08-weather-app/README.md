# Android-приложение погоды «Тихое небо»

В рамках работы разработано приложение на Kotlin с XML-интерфейсом, получением прогноза погоды через Retrofit, авторизацией пользователей через Firebase Authentication и сбором событий в AppMetrica.

## Материалы для проверки

| № | Пункт задания | Материалы |
|---|---|---|
| 1 | Исходный код настройки Retrofit и запроса | [WeatherApi.kt](app/src/main/java/com/mobilecampus/weather/WeatherApi.kt), [MainActivity.kt](app/src/main/java/com/mobilecampus/weather/MainActivity.kt) |
| 2 | Видео получения погоды с API | [Видео](demo/weather-api.mp4), [скачать MP4](https://raw.githubusercontent.com/Idzey/mobile-campus/main/08-weather-app/demo/weather-api.mp4), [лог API](demo/weather-api.log) |
| 3 | Настройка авторизации Firebase | [Конфигурация Gradle](app/build.gradle.kts), [AccountActivity.kt](app/src/main/java/com/mobilecampus/weather/AccountActivity.kt), [настройка Firebase](#firebase-authentication) |
| 4 | Демонстрация работы Firebase | [Видео](demo/firebase.mp4), [скачать MP4](https://raw.githubusercontent.com/Idzey/mobile-campus/main/08-weather-app/demo/firebase.mp4), [лог авторизации](demo/firebase.log) |
| 5 | Подключение AppMetrica | [Конфигурация Gradle](app/build.gradle.kts), [WeatherApplication.kt](app/src/main/java/com/mobilecampus/weather/WeatherApplication.kt), [настройка AppMetrica](#appmetrica) |
| 6 | Демонстрация работы AppMetrica | [Видео](demo/appmetrica.mp4), [скачать MP4](https://raw.githubusercontent.com/Idzey/mobile-campus/main/08-weather-app/demo/appmetrica.mp4), [лог SDK](demo/appmetrica.log) |

[Скачать APK приложения](demo/QuietSky.apk) · [Исходный код Android](app/src/main)

Все видео записаны на Android-эмуляторе в формате MP4 (H.264, 720 × 1600, 30 кадров/с).

## Интерфейс приложения

<p>
  <img src="demo/weather.png" width="190" alt="Текущая погода в Москве" />
  <img src="demo/kazan.png" width="190" alt="Результат поиска погоды в Казани" />
  <img src="demo/firebase-registration.png" width="190" alt="Авторизованный профиль пользователя" />
  <img src="demo/appmetrica.png" width="190" alt="Подтверждение передачи события AppMetrica" />
</p>

Пользователь может искать города, обновлять текущую погоду, просматривать температуру, влажность, скорость ветра и прогноз на пять дней. Последний успешно полученный прогноз сохраняется на устройстве. В профиле доступны регистрация, вход, выход из аккаунта и отправка тестового события аналитики.

## Реализация

| Компонент | Технология |
|---|---|
| Язык и интерфейс | Kotlin, XML, View Binding |
| Погодные данные | Open-Meteo Forecast API и Geocoding API |
| HTTP-запросы | Retrofit 2.11.0, Gson |
| Авторизация | Firebase Authentication, Email/Password |
| Аналитика | AppMetrica Android SDK 8.6.0 |
| Android | API 26 и выше, compileSdk 35 |

### Retrofit

В `WeatherApi.kt` настроены два экземпляра Retrofit с Gson-конвертером. Поиск определяет координаты города через Geocoding API, затем метод `forecast()` запрашивает текущую погоду и прогноз по широте и долготе. В `MainActivity.kt` ответ обрабатывается асинхронно с помощью `enqueue()` и данные выводятся на экран.

### Firebase Authentication

Регистрация, вход и выход реализованы в `AccountActivity.kt` через методы `createUserWithEmailAndPassword()`, `signInWithEmailAndPassword()` и `signOut()`.

Настройка проекта Firebase

1. Создать проект в [Firebase Console](https://console.firebase.google.com/).
2. Добавить Android-приложение с идентификатором `com.mobilecampus.weather`.
3. Скачать `google-services.json` и поместить его в папку `app/`.
4. Включить Email/Password в разделе Authentication → Sign-in method.
5. Синхронизировать Gradle и пересобрать приложение.

### AppMetrica

SDK подключён в `app/build.gradle.kts` и активируется при запуске приложения в `WeatherApplication.kt`. События передаются через `AppMetrica.reportEvent()`.

Настройка AppMetrica

1. Добавить Android-приложение в [AppMetrica](https://appmetrica.yandex.ru/) и получить API-ключ SDK.
2. В корневом файле `local.properties` добавить свой ключ, сохранив существующие настройки Android SDK.

```properties
appmetrica.apiKey=ВАШ_API_КЛЮЧ
```

3. Синхронизировать Gradle, пересобрать и запустить приложение.

Приложение отправляет события `app_open`, `weather_loaded`, `weather_refresh`, `city_search`, `city_selected`, `profile_open`, `registration_success`, `login_success`, `logout`, `demo_event` и события ошибок.

## Результаты проверки

Сборка APK завершилась успешно. Функциональность проверена на Android-эмуляторе Pixel 8a с подключёнными сервисами.

| Проверка | Результат |
|---|---|
| Запрос погоды в Москве и Казани | HTTP 200 для обоих городов. Текущая погода и прогноз отображаются. |
| Регистрация нового пользователя | Firebase подтвердил регистрацию. |
| Выход и повторный вход | Firebase подтвердил обе операции. |
| Отправка событий аналитики | SDK AppMetrica подтвердил отправку `weather_refresh`, `weather_loaded` и `demo_event`. |

Подтверждения сохранены в [логе погодного API](demo/weather-api.log), [логе Firebase](demo/firebase.log) и [логе AppMetrica](demo/appmetrica.log).

## Запуск проекта

1. Открыть папку проекта в Android Studio.
2. Установить Android SDK 35 и выбрать JDK 17 или 21.
3. Выполнить Gradle Sync.
4. Запустить `app` на эмуляторе или устройстве с Android 8.0 и новее.

Команда сборки APK в Windows

```powershell
.\gradlew.bat :app:assembleDebug
```

Готовый файл находится в `app/build/outputs/apk/debug/app-debug.apk`.

APK из публичного репозитория доступен для проверки погоды сразу. Для воспроизведения сценариев авторизации и аналитики при собственной сборке необходимо добавить конфигурацию Firebase и API-ключ AppMetrica по указанной выше инструкции. Видеодемонстрации показывают работу приложения с подключёнными сервисами.
