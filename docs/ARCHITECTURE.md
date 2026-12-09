# Directline Architecture

Directline is a single-module (`:app`), local-first, offline-first Android application built with **Kotlin**, **Jetpack Compose**, **Hilt**, **Room**, and **DataStore** using **Pragmatic Clean MVVM + Unidirectional Data Flow (UDF)**.

## Layer Responsibilities

| Layer | Package | Responsibilities |
| --- | --- | --- |
| **Presentation** | `com.directline.feature.*`, `com.directline.core.designsystem`, `com.directline.core.navigation`, `com.directline.core.ui`, `com.directline.widget` | Stateless Jetpack Compose screens and feature sub-components, Material 3 design system, `@HiltViewModel` classes exposing `StateFlow<*UiState>`, consuming `*UiAction`, and emitting one-off `*UiEffect` events via `Channel`. |
| **Domain** | `com.directline.domain.*` | Pure Kotlin domain models, repository interfaces, and multi-collaborator use cases (`LaunchWhatsAppUseCase`, `DeleteAllLocalDataUseCase`). |
| **Data** | `com.directline.data.*` | Room & DataStore repository implementations (`TemplateRepositoryImpl`, `HistoryRepositoryImpl`, `PreferencesRepositoryImpl`), predefined template localization (`PredefinedTemplates`), and entity-to-domain mappers (`EntityMappers`). |
| **Core** | `com.directline.core.*` | WhatsApp Click to Chat pipeline, `libphonenumber` validation, template variable processor, incoming share extractor, Biometric/Device-Credential App Lock (`core.security`), Google AdMob (`core.ads`), Room DB, DataStore, and `UiText` / `PlatformActions`. |
| **DI** | `com.directline.di` | Hilt `@Module` bindings (`DatabaseModule`, `RepositoryModule`, `WhatsAppModule`). |

## Unidirectional Data Flow (UDF)

Every feature screen follows a strict UDF loop:

```mermaid
flowchart LR
    Screen["Compose Screen & Components"] -- "onAction(UiAction)" --> VM["@HiltViewModel"]
    VM -- "StateFlow<UiState>" --> Screen
    VM -- "Channel<UiEffect> (UiText / Clipboard / Share)" --> Screen
    VM --> UC["Domain Use Cases / Repositories"]
    UC --> Data["Room / DataStore / WhatsApp Pipeline"]
```

- **State down**: Single immutable `StateFlow<*UiState>` collected via `collectAsStateWithLifecycle()`.
- **Events up**: Sealed `*UiAction` interface dispatched via `viewModel.onAction(...)`.
- **One-off effects**: `Channel<*UiEffect>` exposed as `Flow` for snackbars (using localized `UiText`), clipboard copy, and share intents — keeping transient events out of persistent UI state.

## WhatsApp Integration Pipeline

WhatsApp logic is strictly isolated from the UI and ViewModels:

```mermaid
flowchart LR
    UI["Compose UI / ViewModel"] --> UC["LaunchWhatsAppUseCase"]
    UC --> WL["WhatsAppLauncher"]
    WL --> PV["PhoneNumberValidator (libphonenumber)"]
    WL --> DB["WhatsAppDestinationBuilder (500-char max)"]
    DB --> ME["MessageEncoder (UTF-8 URL encoding)"]
    WL --> IL["AndroidIntentLauncher (ACTION_VIEW)"]
    UC --> HR["HistoryRepository (Launch Attempt Snapshot)"]
```

## Database Schema (Room)

```mermaid
erDiagram
    TEMPLATE_CATEGORY ||--o{ MESSAGE_TEMPLATE : contains
    INTERACTION_HISTORY {
        string id PK
        string phoneNumberSnapshot
        string messagePreview
        string actionType
        long createdAt
    }
```

- Deleting a template category sets `message_templates.categoryId` to `NULL`.
- `interaction_history` stores phone number and message preview snapshots independently so history remains intact even if templates or preferences change.

## Security, Widget & Ads

- **App Lock (`core.security`)**: Delegates authentication to AndroidX `BiometricPrompt` (`BIOMETRIC_WEAK or DEVICE_CREDENTIAL`), supporting biometrics, PIN, pattern, and password without storing custom credentials. Enables `FLAG_SECURE` while active and re-locks on background (`ON_STOP`).
- **Home Screen Widget (`widget.DirectlineWidgetProvider`)**: Provides quick **New Chat** and **Paste Number** actions without exposing sensitive phone numbers on the home screen.
- **Ads (`core.ads`)**: Google AdMob adaptive banner and frequency-capped interstitials using official test IDs in `debug` builds.

## Navigation

Adaptive navigation (`NavigationBar` on compact screens, `NavigationRail` on medium screens, `PermanentNavigationDrawer` on expanded screens) provides direct access to 4 top-level tabs:

1. **Direct Chat** — WhatsApp / WA Business selector, country code & phone validation, 500-char message composer with quick presets and template bottom sheet, link preview, and recent destinations.
2. **Templates** — Reusable message templates with dynamic `{{variable}}` substitution and live localization of predefined templates (EN / ES / PT).
3. **History** — Local log of WhatsApp launch attempts grouped by day with quick reopen and link copy.
4. **Settings** — Theme, app language, defaults (app, country, message), App Lock security toggle, local data deletion, feedback email, and legal info sheets.
