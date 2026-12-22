# Материалы для сдачи

## Приложения и исходники

| Проект | APK | Проект Android Studio |
| --- | --- | --- |
| Внутреннее хранилище | [04-internal-storage.apk](04-internal-storage.apk) | [04-internal-storage-source.zip](04-internal-storage-source.zip) |
| Камера | [05-camera-capture.apk](05-camera-capture.apk) | [05-camera-capture-source.zip](05-camera-capture-source.zip) |
| Room и связи | [06-room-relations.apk](06-room-relations.apk) | [06-room-relations-source.zip](06-room-relations-source.zip) |
| Кампус: каталог мест | [07-campus-guide.apk](07-campus-guide.apk) | [07-campus-guide-source.zip](07-campus-guide-source.zip) |

Во всех четырёх проектах интерфейс выполнен на XML. Комментарии из исходников и настроек удалены, APK и ZIP обновлены. README.md сохранены, остальные Markdown-файлы удалены.

## Кампус

Карта заменена каталогом мест с поиском, категориями и разделами. Сохранены тёмная тема, заметки и план дня. [Инструкция](../07-campus-guide/README.md).

- [Новый скринкаст](07-campus-guide.mp4) — MP4 / H.264, 720 × 1600, 30 кадров/с, без озвучки.
- [Каталог](07-campus-1-catalog.png), [поиск](07-campus-11-search.png), [карточка места](07-campus-2-place.png).
- [Заметка](07-campus-3-note.png), [список заметок](07-campus-4-library.png), [избранное](07-campus-5-favorites.png).
- [Раздел](07-campus-6-section.png), [новая аудитория](07-campus-7-new-place.png), [выполненное дело](07-campus-8-plan.png).
- [Экран 320 dp](07-campus-9-small.png), [тёмное приложение при светлой теме Android](07-campus-10-system-light.png).

Сборка и Lint прошли. Все **12 тестов** прошли: [результаты](07-campus-test-results.json). [Пользовательский сценарий и сохранение данных](07-campus-ui-checks.json), [проверка обновления старой версии](07-campus-upgrade-check.json), [параметры видео](07-campus-video-metadata.json).

## Остальные проверки

[XML и View Binding](xml-layout-audit.txt), [удаление комментариев](comments-audit.txt). Материалы предыдущих заданий 01–06 сохранены в этой папке.

## Погода по городам

[Исходный проект и инструкция](../08-weather-app/README.md), [APK](../08-weather-app/demo/QuietSky.apk), [видео Retrofit](../08-weather-app/demo/weather-api.mp4), [видео Firebase](../08-weather-app/demo/firebase.mp4), [видео AppMetrica](../08-weather-app/demo/appmetrica.mp4).
