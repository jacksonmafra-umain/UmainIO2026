# Architecture

The app is intentionally a single Gradle module — splitting into `:auth`,
`:data`, `:ui` is straightforward, but for a showcase that fits on a
laptop screen the flat layout reads faster.

```
com.umain.io2026
├── MainActivity.kt          ← single entry point, FragmentActivity
├── auth/                    ← Credential Manager + BiometricPrompt wrappers
│   ├── AuthResult.kt
│   ├── AuthViewModel.kt
│   ├── BiometricAuthenticator.kt
│   └── CredentialAuthClient.kt
├── data/
│   ├── FakeForYouRepository.kt
│   ├── FakeMenuRepository.kt
│   ├── FakeRewardsRepository.kt
│   ├── UserRepository.kt    ← StateFlow<User?> drives the auth gate
│   ├── model/               ← User, MenuItem, Reward, ForYouCard
│   └── util/Money.kt
├── navigation/
│   ├── AppNavGraph.kt       ← Auth vs Main switcher + auth NavHost
│   └── Destinations.kt      ← TopLevelDestination enum + Routes constants
└── ui/
    ├── auth/                ← LoginScreen, RegisterScreen
    ├── common/              ← Buttons, TitleBar, BottomTabBar, EmptyState
    ├── home/HomeScreen.kt
    ├── main/MainScaffold.kt ← Scaffold + ModalNavigationDrawer
    ├── menu/MenuScreen.kt   ← FTU empty state + catalog
    ├── mobilecode/MobileCodeScreen.kt
    ├── profile/ProfileDrawer.kt
    ├── rewards/RewardsScreen.kt
    └── theme/               ← Color.kt, Type.kt, Dimens.kt, Theme.kt
```

## Layering rules

1. **`data`** has no Compose / Activity dependencies, except for the
   `Color` field on `MenuItem` / `ForYouCard` which is sourced from
   `ui.theme.UmainColors`. This is a deliberate convenience for a
   single-module showcase; in a multi-module setup the color would move
   into a tokens module shared between `data` and `ui`.
2. **`auth`** depends on `data` (writes `UserRepository`) and on the
   `androidx.credentials` + `androidx.biometric` artifacts. It contains
   no Composables.
3. **`ui`** depends on `auth` and `data`. It is the only layer that
   imports Compose.
4. **`navigation`** orchestrates `ui` and `auth`; it is the only layer
   that imports `androidx.navigation.compose`.

## State propagation

```
UserRepository.currentUser : StateFlow<User?>
            │
            └── AppNavGraph (collectAsState) ──► swap Auth ↔ Main

AuthViewModel.uiState : StateFlow<AuthUiState>
            │
            └── LoginScreen / RegisterScreen (collectAsStateWithLifecycle)
```

Every screen-level Composable reads its data with
`collectAsStateWithLifecycle` so the flow is paused when the screen
leaves the foreground — important on Android 17, where the system is
aggressive about freezing background work.

## Why a single-activity setup

- BiometricPrompt requires `FragmentActivity` — using a single activity
  keeps fragment-management out of every showcase screen.
- Compose Navigation handles the rest in-process.
- Edge-to-edge ergonomics (status-bar insets, gold band, predictive back)
  are easier to reason about with one window.

## Adding a real backend

Replace the `Fake*Repository` objects with classes injected through your
preferred DI container. The view models already accept dependencies via
constructor, so the call site change is small.
