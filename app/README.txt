# Камень-Ножницы-Бумага (Онлайн PvP)

Индивидуальный проект по дисциплине «МДК.01.03. Разработка мобильных приложений».
Выполнил: студент группы 407-ИС-23 Бойко Ярослав Сергеевич.
Руководитель: Кусков Фёдор Витальевич.

## О проекте
Мобильное приложение для игры в «Камень-Ножницы-Бумага» с поддержкой сетевого мультиплеера, рейтингом ELO и ИИ-соперником. Реализовано на Jetpack Compose + Firebase.

## Технологический стек
| Слой | Технология |
|------|------------|
| Язык | Kotlin |
| UI | Jetpack Compose, Material 3 |
| Аутентификация | Firebase Auth (анонимная) |
| База данных | Firebase Realtime Database |
| Асинхронность | Kotlin Coroutines |
| Тесты | JUnit 4 |

## Архитектура проекта

Проект построен по принципу разделения слоёв:
app/src/main/java/com/example/knb/
├── Models.kt ← Слой данных (модели БД)
├── GameLogic.kt ← Бизнес-логика (ELO, правила, ИИ)
├── UIComponents.kt ← Переиспользуемые UI-компоненты
├── Screens.kt ← Экраны приложения (Compose)
└── MainActivity.kt ← Точка входа + контроллер навигации


### Схема базы данных Firebase Realtime Database
knb-database/
├── users/
│ └── {uid}/
│ ├── nickname: "Игрок"
│ ├── avatarId: 0
│ ├── elo: 1000
│ ├── wins: 5
│ ├── losses: 2
│ └── xp: 250
│
├── rooms/
│ └── {roomId}/ ← 4-значный код комнаты
│ ├── hostId, guestId
│ ├── hostChoice, guestChoice (ROCK/PAPER/SCISSORS)
│ ├── hostScore, guestScore
│ ├── round, status (waiting/playing/finished/abandoned)
│ └── isRanked: true/false
│
└── search_queue/
└── {uid}/ ← Очередь матчмейкинга
├── elo: 1000
└── roomId: "" ← Заполняется при подборе соперника


##  Основные фичи
1. Рейтинговый матч — поиск соперника с ELO ±150.
2. Приватные комнаты — игра с другом по 4-значному коду.
3. Игра с ботом — 3 уровня сложности (Easy/Normal/Hard).
4. Система ELO — динамический K-фактор (32/24/16).
5. Обработка разрыва  — `onDisconnect` в Firebase.
6. Экран автора — программный LinearLayout, как требует ТЗ.

## Сборка и запуск
1. Открыть проект в Android Studio Hedgehog или новее.
2. Добавить свой `google-services.json` из Firebase Console в папку `app/`.
3. Синхронизировать Gradle.
4. Запустить на эмуляторе или реальном устройстве (Android 8.0+).

## Тестирование
Юнит-тесты покрывают:
- Правила игры (`determineResult`).
- Формулу ELO (`calculateEloChange`).

Запуск: `./gradlew test` или через Android Studio → Run `GameLogicTest`.

## Скриншоты
Скриншоты экранов находятся в папке `screenshots/`

## Лицензия
Учебный проект. Свободное использование в образовательных целях.

