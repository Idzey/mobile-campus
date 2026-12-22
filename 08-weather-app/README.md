# Тихое небо

Учебное Android-приложение погоды на Kotlin и XML. Показывает текущую температуру, состояние погоды, ощущаемую температуру, влажность, скорость ветра и прогноз на пять дней. Город можно найти по названию. Последний успешно полученный прогноз сохраняется на устройстве.

## Запуск

1. Откройте корневую папку проекта в Android Studio.
2. Установите Android SDK 35 и выберите JDK 17 или 21 в настройках Gradle.
3. Дождитесь окончания Gradle Sync.
4. Выберите эмулятор или подключённый Android-смартфон с Android 8.0 (API 26) или новее.
5. Нажмите Run. Погодный API доступен сразу при наличии интернета.

Сборка APK из терминала Windows:

```powershell
.\gradlew.bat :app:assembleDebug
```

Файл сборки: `app/build/outputs/apk/debug/app-debug.apk`.

Готовый APK для установки: [QuietSky.apk](demo/QuietSky.apk).

Публичный APK позволяет сразу пользоваться погодой. Для активации Firebase и AppMetrica добавьте конфигурации своих проектов по инструкции ниже и пересоберите приложение. Все три сценария демонстрации проверены на Android-эмуляторе с подключёнными сервисами.

## 1. Настройка Retrofit и запрос погоды

Исходный код находится в `app/src/main/java/com/mobilecampus/weather/WeatherApi.kt`.

- `RetrofitClient` создаёт два экземпляра Retrofit с Gson-конвертером.
- `WeatherApi.forecast()` отправляет GET-запрос к Open-Meteo по широте и долготе.
- `GeocodingApi.search()` находит координаты города по названию.
- `MainActivity.loadWeather()` обрабатывает ответ асинхронно через `enqueue()` и обновляет XML-экран.

Для учебного некоммерческого использования погодный API не требует ключа.

Документация: [Open-Meteo](https://open-meteo.com/en/docs), [поиск городов](https://open-meteo.com/en/docs/geocoding-api), [Retrofit](https://square.github.io/retrofit/).

## 2. Видео получения погоды с API

Все три видеодемонстрации записаны на Android-эмуляторе и содержат подписи действий и подтверждения из логов. Формат MP4 / H.264, 1080 × 1920, постоянная частота 30 кадров/с, без звука.

Готовая запись с Android-эмулятора: [weather-api.mp4](demo/weather-api.mp4). На видео выполнены обновление прогноза для Москвы и поиск Казани. Оба города успешно загружены из Open-Meteo. [Лог HTTP 200](demo/weather-api.log).

Скриншоты: [Москва](demo/weather.png), [Казань](demo/kazan.png), [профиль](demo/profile.png).

Запустите приложение, дождитесь сообщения «Прогноз обновлён», введите название другого города, выберите его в списке. Дождитесь обновления температуры и прогноза. Нажмите «Обновить». Для подтверждения HTTP-ответа в Android Studio откройте Logcat и отфильтруйте сообщения по тегу `QuietSkyWeather`. При успешном ответе появляется сообщение `Weather API HTTP 200` с названием города.

## 3. Настройка авторизации Firebase

1. Откройте [Firebase Console](https://console.firebase.google.com/) и создайте проект.
2. Добавьте приложение Android. В поле Android package name укажите строго `com.mobilecampus.weather`.
3. Скачайте `google-services.json` и поместите файл в папку `app/` рядом с `build.gradle.kts`.
4. В Firebase Console откройте **Authentication → Sign-in method**, включите провайдер **Email/Password**.
5. Синхронизируйте Gradle и пересоберите приложение.

Зависимость `firebase-auth` через Firebase BoM и плагин Google Services уже объявлены в Gradle. Плагин применяется при наличии конфигурационного файла. Авторизация реализована в `AccountActivity.kt` через методы `createUserWithEmailAndPassword`, `signInWithEmailAndPassword` и `signOut`.

Документация: [Firebase для Android](https://firebase.google.com/docs/android/setup), [Email/Password](https://firebase.google.com/docs/auth/android/password-auth).

## 4. Демонстрация Firebase

Готовая запись с Android-эмулятора: [firebase.mp4](demo/firebase.mp4). На записи показаны успешная регистрация, выход и повторный вход с одним тестовым аккаунтом. [Лог Firebase](demo/firebase.log) подтверждает все три операции. [Скриншот авторизованного профиля](demo/firebase-registration.png).

Тестовый пользователь создан с адресом `quiets.demo.955463@example.com`. Его можно найти в [Firebase Authentication → Users](https://console.firebase.google.com/).

После подключения проекта откройте «Профиль».

1. Введите тестовый email и пароль длиной от 6 символов, нажмите «Создать аккаунт».
2. Покажите авторизованный профиль с email.
3. В Firebase Console откройте **Authentication → Users** и покажите появившегося пользователя.
4. Вернитесь в приложение, нажмите «Выйти из аккаунта» и выполните повторный вход.
5. Запишите эти действия на видео или снимите экран в Android Studio.

## 5. Подключение AppMetrica

1. Откройте [AppMetrica](https://appmetrica.yandex.ru/) и добавьте приложение Android.
2. Укажите название и идентификатор пакета `com.mobilecampus.weather`. Скопируйте API-ключ приложения.
3. Добавьте строку в корневой файл `local.properties` (сохраните существующую строку `sdk.dir`, если она есть):

```properties
appmetrica.apiKey=ВАШ_API_КЛЮЧ
```

4. Синхронизируйте Gradle, пересоберите и запустите приложение.

SDK подключён в `app/build.gradle.kts`. В `WeatherApplication.kt` происходит активация SDK через `AppMetrica.activate`, а события передаются через `AppMetrica.reportEvent`.

| Событие | Действие |
|---|---|
| `app_open` | Запуск процесса приложения |
| `weather_loaded` | Успешный ответ погодного API |
| `weather_error` | Ошибка загрузки погоды |
| `weather_refresh` | Нажатие «Обновить» |
| `city_search` | Запуск поиска города |
| `city_selected` | Выбор города |
| `profile_open` | Открытие профиля |
| `registration_success` | Успешная регистрация |
| `login_success` | Успешный вход |
| `logout` | Выход из аккаунта |
| `auth_error` | Ошибка авторизации |
| `demo_event` | Нажатие кнопки тестового события |

Документация: [AppMetrica Android SDK](https://appmetrica.yandex.ru/docs/ru/sdk/android/analytics/quick-start).

## 6. Демонстрация AppMetrica

Готовая запись с Android-эмулятора: [appmetrica.mp4](demo/appmetrica.mp4). На записи показано обновление погоды, открытие профиля и отправка события `demo_event`. [Лог SDK](demo/appmetrica.log) содержит подтверждение `Event sent: demo_event`. [Скриншот](demo/appmetrica.png).

1. После настройки ключа запустите приложение, выполните поиск города, обновите прогноз.
2. Откройте профиль. В разделе AppMetrica нажмите «Отправить тестовое событие».
3. В Logcat по тегу `QuietSkyAnalytics` найдите `Event reported: demo_event`.
4. Откройте отчёт **События** в кабинете AppMetrica и дождитесь появления `demo_event` и других событий. Доставка и обработка могут занять некоторое время.
5. Запишите на видео действия в приложении и результат в отчёте.

## Запись видео в Android Studio

Откройте запущенный эмулятор в окне Running Devices и используйте кнопку записи экрана. Также можно воспользоваться ADB:

```powershell
adb shell screenrecord /sdcard/weather-demo.mp4
# Остановить запись сочетанием Ctrl+C
adb pull /sdcard/weather-demo.mp4 .
```

Для просмотра списков пользователей и отчётов о событиях в веб-консолях войдите в аккаунты Firebase и AppMetrica, которым принадлежат проекты. До добавления конфигурации приложение показывает состояние интеграций и позволяет пользоваться погодой.
