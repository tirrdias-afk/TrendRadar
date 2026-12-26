# Trend Radar

HackerNews-тегі стартаптар мен технологиялық трендтер каталогы (Android, Kotlin).

- **Лента:** 40 танымал жазба, бағыттар бойынша сүзгі, ұпай не уақыт бойынша сұрыптау, іздеу.
- **Радар:** әр бағыттағы жазбалар саны, соңғы 7 күн мен алдыңғы 7 күн.
- **Сақталған:** тредті пікірлерімен офлайн оқу, жеке жазба, «оқылды» белгісі, тақырып пен жазба бойынша іздеу.
- Қазақша және орысша интерфейс, ашық және қараңғы көрініс.

Стек: Jetpack Compose, Coroutines/Flow, Room, Retrofit, Navigation, JUnit, MockWebServer, LeakCanary.

    gradlew.bat testDebugUnitTest    # тесттер
    gradlew.bat assembleRelease      # APK

Дерек көздері: [HackerNews API](https://github.com/HackerNews/API) және [HN Search API](https://hn.algolia.com/api).

![Радар](docs/screenshots/radar.png)
