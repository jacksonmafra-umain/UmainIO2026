# User flow

## Cold start

1. `MainActivity` calls `installSplashScreen()` **before** `super.onCreate`,
   handing the splash drawable to the Android 12+ SplashScreen API. The
   themed splash uses brand gold (`#FFBC0D`) and the launcher icon.
2. `enableEdgeToEdge()` extends Compose painting under the system bars so
   the title-bar gold band can reach the very top of the window.
3. `AppNavGraph` reads `UserRepository.currentUser` and renders either the
   **Auth graph** (when the flow is null) or the **Main scaffold**.

## Auth flow

```
Login ──► [Sign in]
            │
            ├──► AuthViewModel.signInWithCredentialManager(activity)
            │        │
            │        └──► CredentialManager.getCredential
            │
            ├──► AuthResult.Success
            │        │
            │        ├──► BiometricGate.canAuthenticate(activity)?
            │        │        │
            │        │        ├──► Yes → rememberBiometricSignInLauncher().launch()
            │        │        │            └──► onSuccess → viewModel.commit(success)
            │        │        │            └──► onError → viewModel.reportError(msg)
            │        │        │
            │        │        └──► No  → viewModel.commit(success)
            │        │
            │        └──► UserRepository.signIn(...)
            │
            └──► AuthResult.NoCredentialAvailable / Cancelled / Failure
                     └──► viewModel.reportError(...)

Login ──► [Create account] ──► Register screen
Register ──► [Create account] ──► CredentialManager.createCredential
                                    └──► UserRepository.signIn(...)
```

The biometric step lives in [`LoginScreen`](../app/src/main/java/com/umain/io2026/ui/auth/LoginScreen.kt)
because `androidx.biometric:biometric-compose`'s
[`rememberBiometricSignInLauncher`](../app/src/main/java/com/umain/io2026/auth/BiometricGate.kt)
wraps `rememberAuthenticationLauncher` and registers an
`ActivityResultContract` — Composable-only territory. The view model
keeps the Credential Manager call so the loading / error state stays
single-sourced.

When `UserRepository.currentUser` flips to non-null, the top-level
`AnimatedContent` cross-fades from the auth graph to `MainScaffold`.
Tapping **Sign out** in the profile drawer reverses the flow.

## Signed-in surface

```
MainScaffold
├── (no topBar slot — title bar is rendered inside each screen)
├── DestinationHost                         ← passes header() into the screen
│   ├── For You   → HomeScreen(header)
│   ├── Menu      → MenuScreen(header)  (FTU empty state ↔ catalog)
│   ├── Rewards   → RewardsScreen(header)
│   └── Mobile Code → MobileCodeScreen(header)
├── Bottom tab bar (UmainBottomTabBar)      ← floating pill, spring-snap selection
└── Profile drawer (ProfileDrawerContent)   ← swiped in from left / opened by bubble
```

- Tapping the **profile bubble** opens a `ModalNavigationDrawer` (the
  Compose-native equivalent of `androidx.drawerlayout`). The drawer
  surfaces user info, navigation entries and the **Sign out** action.
- The selected destination is stored in `rememberSaveable` so it survives
  configuration changes.
- Each screen renders `header()` as the first child of its own
  `Column.verticalScroll` (or `LazyColumn`), so the yellow title bar
  scrolls together with the page content. In landscape the user pulls
  the header off-screen to free the viewport for the menu / cards /
  buttons below.

## State ownership

| State                                 | Owner                            |
|--------------------------------------|----------------------------------|
| Authenticated user                   | `UserRepository` (`StateFlow`)   |
| Selected bottom-tab destination      | `MainScaffold` (`rememberSaveable`) |
| Menu location toggle (FTU)           | `MenuScreen` (`rememberSaveable`) |
| Selected menu category               | `MenuScreen` (`remember`)         |
| Loading / error from auth            | `AuthViewModel`                   |

All other data is read-only seed data from the `data/Fake*Repository` objects.
