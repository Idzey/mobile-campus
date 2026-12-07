package com.example.campusguide.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.combine

class CampusRepository(private val database: CampusDatabase) {
    val dao = database.dao()
    val state = combine(dao.observeSections(), dao.observePlaces(), dao.observeNotes(), dao.observeTasks()) { maps, places, notes, tasks ->
        CampusState(maps, places, notes, tasks, ready = true)
    }

    suspend fun seed() = database.withTransaction {
        if (dao.getMeta("demo_initialized") != null) return@withTransaction
        val campus = dao.saveSection(CampusSection(title = "Главный кампус", subtitle = "Корпуса и общие сервисы"))
        val floor = dao.saveSection(CampusSection(title = "Корпус А · 1 этаж", subtitle = "Помещения первого этажа", preset = "floor"))
        val libraryNote = dao.saveNote(CampusNote(title = "Всё о библиотеке", category = "Сервисы", favorite = true,
            body = "Пространство для спокойной работы\n\nБиблиотека находится в отдельном корпусе рядом с центральной аллеей. Здесь удобно готовиться к семинарам и работать с печатными материалами.\n\nЧто взять с собой\n\nСтуденческий билет, список нужных книг и ноутбук. Уточните актуальное расписание у администратора.\n\nЭто демонстрационный кампус. Адреса и правила можно заменить своими."))
        val classNote = dao.saveNote(CampusNote(title = "А-101: подготовка к практике", category = "Учёба",
            body = "Перед занятием\n\nЗарядите ноутбук, откройте Android Studio и проверьте, что учебный проект собирается.\n\nНа практике\n\nРазберите XML-разметку, запустите приложение и сохраните результаты работы. Информация об аудитории находится в разделе первого этажа каталога."))
        val relaxNote = dao.saveNote(CampusNote(title = "Где встретиться с командой", category = "Отдых",
            body = "Короткая встреча\n\nКофейня «Перемена» подходит для обсуждения идей между занятиями.\n\nРабота над проектом\n\nВ коворкинге первого корпуса можно устроить совместную работу. Запишите встречу в «Мой день» и привяжите её к месту в каталоге."))
        dao.saveNote(CampusNote(title = "Первый день: мой чек-лист", category = "Личное",
            body = "С чего начать\n\nНайдите свой учебный корпус, библиотеку и учебный офис в каталоге. Введите название или описание в строку поиска.\n\nДобавьте свои места\n\nНажмите «Добавить», выберите раздел и категорию, укажите название и расположение. К месту можно прикрепить заметку и запланировать посещение.\n\nРазделы каталога\n\nВ меню разделов создайте свой корпус или группу помещений. Все данные останутся на этом устройстве."))
        dao.savePlace(CampusPlace(mapId = campus, name = "Корпус А", category = "Учёба", description = "Главный учебный корпус. Вход со стороны центральной площади.", x = .285f, y = .37f))
        val library = dao.savePlace(CampusPlace(mapId = campus, name = "Библиотека", category = "Сервисы", description = "Читальные залы и учебная литература. Вход с северной аллеи.", x = .72f, y = .29f, noteId = libraryNote))
        dao.savePlace(CampusPlace(mapId = campus, name = "Кофейня «Перемена»", category = "Отдых", description = "Кофе и короткие встречи между занятиями.", x = .73f, y = .70f, noteId = relaxNote))
        dao.savePlace(CampusPlace(mapId = campus, name = "Спортцентр", category = "Отдых", description = "Место для тренировок и студенческих секций.", x = .27f, y = .76f))
        val classroom = dao.savePlace(CampusPlace(mapId = floor, name = "Аудитория А-101", category = "Учёба", description = "Первый этаж, левое крыло. Практические занятия и семинары.", x = .25f, y = .30f, noteId = classNote))
        dao.savePlace(CampusPlace(mapId = floor, name = "Учебный офис", category = "Сервисы", description = "Справки, организационные вопросы и помощь студентам.", x = .75f, y = .30f))
        val coworking = dao.savePlace(CampusPlace(mapId = floor, name = "Коворкинг", category = "Учёба", description = "Общее пространство для проектной работы.", x = .51f, y = .73f, noteId = relaxNote))
        dao.saveTask(DayTask(title = "Практика по Android", date = Dates.today(), time = "10:30", placeId = classroom, placeLabel = "Аудитория А-101"))
        dao.saveTask(DayTask(title = "Забрать учебники", date = Dates.today(), time = "12:10", placeId = library, placeLabel = "Библиотека"))
        dao.saveTask(DayTask(title = "Встреча проектной команды", date = Dates.today(), time = "13:00", placeId = coworking, placeLabel = "Коворкинг"))
        dao.saveMeta(AppMeta("demo_initialized", "1"))
    }
}
