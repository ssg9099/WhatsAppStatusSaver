# Android Project Architecture & AI Rules

## Tech Stack & Architecture
- **Language:** 100% Kotlin (Coroutines + StateFlow for async/state; no RxJava or LiveData).
- **UI:** Jetpack Compose with Material 3. Keep composables stateless; hoist state to ViewModels.
- **Architecture:** MVVM + Clean Architecture (`ui` -> `domain` -> `data`). UI layer must never import data/network models directly—always map to domain/UI models.
- **DI:** Hilt / ViewModels (`@HiltViewModel`, `@Inject`).
- **Networking & Storage:** DataStore Preferences for app settings; Storage Access Framework (SAF) / DocumentFile for media access; ExoPlayer / Media3 & Coil for media playback and image loading.

- **App language:** Use AppCompatDelegate with AppCompatActivity and automatic locale storage. Before showing the navigation graph, check the first-launch language prompt in MainViewModel. DataStore remembers confirmation, including System default. Keep the English defaults, all translated resources, the shared searchable language picker and `res/xml/locales_config.xml` in sync.

## Key Project Paths
- **Navigation graph:** `app/src/main/java/com/statussaver/whatsapp/ui/navigation/NavGraph.kt`
- **Theme & Design System:** `app/src/main/java/com/statussaver/whatsapp/ui/theme/`
- **Data & Repository:** `app/src/main/java/com/statussaver/whatsapp/data/`

## Coding & Verification Rules
1. **No hardcoded strings or dimensions:** Put user-facing text in `res/values/strings.xml` and spacing/sizing in theme tokens.
2. **Error handling:** Wrap repository calls in a `Result<T>` sealed interface; never expose raw exceptions to the UI.
3. **Compose Previews:** Every new screen or reusable component must include a `@Preview` composable with mock data.
4. **Build & Test check:** After editing Kotlin or Gradle files, verify compilation using `./gradlew testDebugUnitTest` before finishing.
5. **Documentation sync:** If you modify the architecture, navigation flow, or add a major dependency, update this `AGENTS.md` file to reflect the change.
