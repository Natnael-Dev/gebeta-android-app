# Gebeta Android: parity and test report

Reference: React prototype `Natnael-Dev/Gebeta`, branch `main` (commit 7deb56c), read-only.
Android app: `app.gebeta.delivery`, Java and XML, minSdk 24, compileSdk 37.

## 1. Status in one line

All 39 React screen IDs have an Android Fragment and layout, and the app builds.
**Visual and functional parity is NOT established.** Only the screens in section 3 were run on the Pixel 6 (API 34) emulator, and several differences remain open (section 4).

## 2. What was run, and the result

| Check | Command or method | Result |
|---|---|---|
| Domain and state unit tests | `./gradlew testDebugUnitTest` | 24 run, 0 skipped, 0 failures, 0 errors (JUnit XML) |
| Debug build | `./gradlew assembleDebug` | BUILD SUCCESSFUL |
| Install and launch | `adb install -r`, `am start` | Installed; launches to Splash, then Welcome |
| Crash check | `adb logcat` for `FATAL EXCEPTION: main` | 0 after the final build. An earlier crash in the Explore section-header layout was fixed and re-verified |
| Login validation | UI Automator: empty form, invalid email, empty password, short password | Each case shows the expected error (section 3) |
| Sign-in happy path | Valid email and 8+ character password | Lands on Home |
| Tabs | Explore tab opened | Renders with real images and the tab bar |
| Restaurant, dish, cart | Gursha House, Doro Wot added, View bag | "Added to bag" toast shown. Cart totals: subtotal 780, service fee 39, VAT 117, total 936, matching the React pricing rules |

Test status for the UI: manual scripted runs on the emulator only. The project has **no automated UI tests**.

## 3. Screen-by-screen evidence

| React screen (id) | Android class | Built | Run on emulator | Notes |
|---|---|---|---|---|
| splash | SplashScreen | yes | yes (auto-advances to welcome) | |
| welcome | WelcomeScreen | yes | yes (screenshot) | Buttons are tomato; React accent differs (section 4) |
| login | LoginScreen (AuthFormBase) | yes | yes (validation and sign-in) | Link and button colours differ (section 4) |
| home | HomeScreen | yes | yes (screenshot) | Tab bar and marquee differ (section 4) |
| explore | ExploreScreen | yes | yes (screenshot) | Not compared pixel by pixel |
| restaurant | RestaurantScreen | yes | yes (screenshot) | |
| food | FoodScreen | yes | yes (Add to bag) | |
| cart | CartScreen | yes | yes (screenshot, totals checked) | |
| addresses, delivery, payments, saved-payments, checkout, confirmation | matching classes | yes | **no** | Built, not run |
| promo, instructions, add-card sheets | PromoSheet, InstructionsSheet, AddCardSheet | yes | **no** | Built, not run |
| onboarding, location, signup, forgot, otp, reset-password | matching classes | yes | **no** | Built, not run |
| favorites, orders, history, order-detail, tracking, completed, review, report, chat | matching classes | yes | **no** | Built, not run |
| profile, edit-profile, contact, saved-addresses, address-search, address-map, address-edit, notifications, settings, language, help, faq | matching classes | yes | **no** | Built, not run. address-map is a confirmation screen, not a map (D-18) |
| filters sheet | FiltersSheet | yes | **no** | Built, not run |

Login validation results (Android, run 2026-12-01):

| Case | Input | Android error shown |
|---|---|---|
| 1 | Both fields empty | Email: "Enter a valid email address." Password: "Use at least 8 characters." |
| 2 | Email "notanemail" | Email error shown |
| 3 | Valid email, empty password | Password: "Use at least 8 characters." |
| 4 | Valid email, password "abc" | Password: "Use at least 8 characters." |
| 5 | Valid email, password "password123" | Sign-in succeeds; Home is shown |

## 4. Known differences (open, not fixed)

Visual, Login and Home (compared against React screenshots at 390x844, see `docs/screenshots/react_*.jpg`):
- **Primary and link buttons:** React uses an ink (near-black) Sign in button and text links for "Forgot password?" and "Create account". Android renders them as tomato pills. Cause: Material's default button tint from the theme's colorPrimary. Not fixed; it needs a theme-level button style.
- **Google button:** React uses a white outlined button with the Google "G". Android uses a tomato fill and no logo.
- **Password toggle:** React uses an eye icon. Android uses the text "Show password".
- **Back button:** React uses a small paper circle with a chevron. Android uses a tomato circle with an arrow glyph.
- **Home tab bar:** React uses a floating glass pill with icons, a yellow active marker, and a separate round bag button. Android uses a flat bar with text labels.
- **Home marquee:** React uses a light strip. Android uses a black bar.
- **Cuisine labels:** React uses small mono caps. Android uses bold text.
- **Icons:** Android uses Unicode glyphs, not the React SVG icon set.
- **Brand logos:** the five payment brand SVGs are not converted; text labels are used.
- **Fonts:** Space Grotesk, Syne, and IBM Plex Mono are bundled as TTF (latin subset). Arabic uses the system font.
- **Animations:** not ported (splash orbs, blur-in text, rolling numbers, fly-to-bag, marquee pausing, check-draw).
- **Map:** address-map is a confirmation screen, not a map (decision D-18: no map in v1).
- **Haptics and view transitions:** not ported.
- **Location:** uses LocationManager getLastKnownLocation, not a fresh fix.
- **Dark mode:** the app uses the Gebeta palette in dark mode too. React has no dark mode.

Behavioural, from the agents' own reports (not verified on the device unless listed in section 2):
- The store and the navigator keep two separate screen-state systems. Some store-driven transitions may not change the visible screen. Not yet tested.
- The checkout "edit" flow pops screens one at a time, so intermediate screens may flash.
- The cross-restaurant "new bag" dialog and the clear-bag dialog are rendered by the screens themselves, not from a central dialog host.
- Some messages use local Snackbars or Toasts instead of the store's toast host.
- Chat image attachments store a content URI rather than a compressed data URL, so an image may not reload after a restart.
- The seeded profile "Natnael Tezazu" is kept, as the user decided (this supersedes D-14).
- VAT is charged on the subtotal only, as in the React prototype.
