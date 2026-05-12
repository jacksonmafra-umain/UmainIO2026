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
Login ──► [Sign in] ──► CredentialManager.getCredential
                            │
                            ├──► BiometricPrompt (if enrolled)
                            │       └──► UserRepository.signIn(...)
                            │
                            └──► AuthResult.NoCredentialAvailable
                                    └──► tells user to register

Login ──► [Create account] ──► Register screen
Register ──► [Create account] ──► CredentialManager.createCredential
                                    └──► UserRepository.signIn(...)
```

When `UserRepository.currentUser` flips to non-null, the top-level
`AnimatedContent` cross-fades from the auth graph to `MainScaffold`.
Tapping **Sign out** in the profile drawer reverses the flow.

## Signed-in surface

```
MainScaffold
├── Title bar (UmainTitleBar)              ← gold band + floating profile bubble
├── Body (selected destination)
│   ├── For You   → HomeScreen
│   ├── Menu      → MenuScreen (FTU empty state ↔ catalog)
│   ├── Rewards   → RewardsScreen
│   └── Mobile Code → MobileCodeScreen
├── Bottom tab bar (UmainBottomTabBar)     ← floating pill, spring-snap selection
└── Profile drawer (ProfileDrawerContent)  ← swiped in from left / opened by bubble
```

- Tapping the **profile bubble** opens a `ModalNavigationDrawer` (the
  Compose-native equivalent of `androidx.drawerlayout`). The drawer
  surfaces user info, navigation entries and the **Sign out** action.
- The selected destination is stored in `rememberSaveable` so it survives
  configuration changes.

## State ownership

| State                                 | Owner                            |
|--------------------------------------|----------------------------------|
| Authenticated user                   | `UserRepository` (`StateFlow`)   |
| Selected bottom-tab destination      | `MainScaffold` (`rememberSaveable`) |
| Menu location toggle (FTU)           | `MenuScreen` (`rememberSaveable`) |
| Selected menu category               | `MenuScreen` (`remember`)         |
| Loading / error from auth            | `AuthViewModel`                   |

All other data is read-only seed data from the `data/Fake*Repository` objects.
