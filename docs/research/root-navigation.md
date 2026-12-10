# Root navigation and the splash (research, 2026-12-09)

How the app decides between the splash, the sign-in and a signed-in account, in reference apps, against Kotogram.

## Kotogram today

- `App` shows `SplashScreen` while the language pack loads; `RootNavigation` reads `Accounts.active` in a composable `when`.
  - The splash shows in three places with three conditions: no language, no primary and no sign-in, and a sign-in whose
    TDLib state isn't a login step yet (`produceState` waiting for `isLoginStep`).
  - A new sign-in covers the primary account: both are composed, the account with `visible = false`, and a
    `NavigationBackHandler` launches `cancelNewAuth()` on a `rememberCoroutineScope`.
- Android keeps the system splash with `setKeepOnScreenCondition { isStarting(appGraph) }`, a fourth copy of those
  conditions that reads the graph's state directly (`IsStarting.kt`). iOS, the desktop and the web have no hold.

## References

| App | Where the decision lives | Splash | Signed-in part |
|---|---|---|---|
| Telegram iOS (`AppDelegate.swift:1365-1600`, `ApplicationContext.swift`) | `AppDelegate` maps `activeAccountContexts` to two signals: `AuthorizedApplicationContext?` (primary) and `UnauthorizedApplicationContext?` (sign-in) | the launch screen stays until a context's `isReady`: the tab controller and its selected tab (the chat list with data, `ApplicationContext.swift:265`); the sign-in's when its first screen is ready | the sign-in is presented over the root (`present(…, on: .root)`); after it completes it waits up to 4 s for its account's context, then dismisses |
| Bitwarden Android (`RootNavViewModel.kt`, `RootNavScreen.kt`, `MainActivity.kt:111`), Navigation 3 | `RootNavViewModel`: one `RootNavState` from the auth flows, initially `Splash` | `setKeepOnScreenCondition { shouldShowSplashScreen }`, cleared when the state leaves `Splash` | `RootNavScreen` maps the state to a root route (`toRoute()`) and `replaceAll`s the root back stack; `VaultUnlockedRoute(activeUserId, backStack)` carries the nested stack |
| Element X Android (`RootFlowNode.kt:176-330`, `RootNavStateFlowFactory.kt`, `LoggedInAppScopeFlowNode.kt`), Metro + Appyx | `RootNavStateFlowFactory` combines the session store into `RootNavState`; `RootFlowNode` observes it | `installSplashScreen()` without a hold; the root starts at a `SplashScreen` target | `setRoot(LoggedInFlow(sessionId))` or `NotLoggedInFlow`; the logged-in node creates and owns the session's graph (`sessionGraphFactory.create(client)`) |
| Now in Android (`MainActivityViewModel.kt`) | `MainActivityViewModel.uiState`: `Loading` or `Success` | `setKeepOnScreenCondition { uiState.value.shouldKeepSplashScreen() }` | no sign-in |
| KotlinConf (`App.kt`, `navigation/NavHost.kt`) | `App` collects `isOnboardingComplete` as `Boolean?` | `installSplashScreen()` without a hold; `App` draws nothing while the value is `null`, on every platform | the start route is chosen once, onboarding shares the back stack; no sign-in |
| nav3-recipes `conditional` | a `Navigator` redirects keys marked `requiresLogin` to `Login(redirectTo)` | — | for apps whose screens are mostly open without a sign-in |

## What they agree on

- One state holder outside the composables computes the root state from the repositories (Bitwarden, Element X, NiA, iOS's
  signals). Composables only render it.
- The splash is a value of that state (`Splash`, `Loading`), and Android's hold reads the same value.
- The root is replaced when the state changes (`replaceAll`, `setRoot`, `mainWindow.viewController =`); the signed-in
  part is a nested flow keyed by the account, which owns the account's graph (Element X) or its back stack (Bitwarden).
- A sign-in that adds an account is shown over the current one (iOS presents it on the root; Element X pushes onto its
  root stack), so back returns to the account.

## Kotogram after (2026-12-09, the developer's picks)

- **One state:** `RootNavStateHolder` (`@SingleIn(AppScope)`, a class rather than a ViewModel, as the state is the
  app's on every platform) folds the language and `Accounts.active` into `RootNavState`: `Splash`, or `Ready` with
  the localization and the root routes. A sign-in counts from its first login step (as iOS shows a context once it is
  ready); the splash holds as long as before (language loading, or nothing to show yet).
- **Routes:** `RootRoute.Authorized(account)` and `RootRoute.Unauthorized(graph)`, after iOS's two contexts. A sign-in
  that adds an account is `[Authorized, Unauthorized]`, so back over it cancels the sign-in through `NavDisplay`'s
  `onBack` (`cancelNewAuth`, launched in the app's scope).
- **Root:** a Navigation 3 `NavDisplay` over those routes, as Bitwarden's `RootNavScreen`, with a crossfade. Each root
  entry has its own `ViewModelStore` (`rememberViewModelStoreNavEntryDecorator`) and its account's Metro factory; the
  account's own navigation is nested inside, as before.
- **Splash:** Android holds the system splash while the state is `Splash`; the other platforms draw `SplashScreen`
  for it. `isStarting`, the covered flag and the composables' own conditions are gone.
