# Platform & OEM features for a FossWallet fork (Android 12 → 18, Wear OS, OEM skins)

Researched 2026-12-09. Target app: fork of SeineEloquenz/fosswallet (Kotlin + Compose, minSdk 28).
Upstream snapshot inspected: commit `f41887e` (2026-12-02), `compileSdk 37 / targetSdk 37`, versionName 0.52.0.

Legend: **[V]** verified on a primary source (developer.android.com, source.android.com, Android Developers Blog, developer.samsung.com, dev.mi.com, samsung.com).
**[S]** secondary source (press / third-party docs). **[I]** my inference, not confirmed by a doc.
Effort: S (≤1 day), M (a few days), L (1–3 weeks), XL (a new module/product).

---

## 0. What upstream FossWallet already uses (grep of the read-only clone) [V]

| Platform feature | Upstream status | Where |
|---|---|---|
| targetSdk 37 (Android 17) / compileSdk 37 | Yes | `app/build.gradle.kts` |
| Edge-to-edge (`enableEdgeToEdge`) | Yes | `MainActivity.kt` |
| Predictive back (`android:enableOnBackInvokedCallback="true"`, Compose `BackHandler`) | Yes | manifest |
| Per-app language (`androidResources.generateLocaleConfig = true`) | Yes | build.gradle |
| Themed icon (`<monochrome>` in adaptive icon) | Yes | `res/mipmap-anydpi/icon*.xml` |
| Dynamic color (Material You) | Yes (`dynamicColor` on S+) | `ui/theme/Theme.kt` |
| Quick Settings tile (`TileService`, `unlockAndRun`, `startActivityAndCollapse(PendingIntent)` on 34+) | Yes | `quick_settings/WalletTileService.kt` |
| `requestAddTileService` (API 33 “add tile” prompt) | **No** | – |
| Pinned home-screen shortcuts per pass (`ShortcutManagerCompat`) | Yes | `shortcut/ShortcutService.kt` |
| Dynamic (long-press) shortcuts | **No** | – |
| Show-on-lock-screen pass view (`setShowWhenLocked`) | Yes | `ui/AllowOnLockscreen.kt` |
| Max brightness when showing a barcode (`screenBrightness`) | Yes (setting) | `PassViewModel`/`PassView` |
| Notifications | Only “pass updated” (IMPORTANCE_HIGH channel, random IDs) | `notifications/NotificationService.kt` |
| Relevant-date reminders / ongoing / Live Updates / `ProgressStyle` / `MetricStyle` | **No** | – |
| Background pass updates | `WorkManager` periodic (`UpdateScheduler`) | `api/UpdateScheduler.kt` |
| Exact alarms | **No** (good – avoids the permission) | – |
| App widgets / Glance | **No** | – |
| Wear OS module | **No** | – |
| NFC / HCE / Quick Access Wallet | **No** | – |
| Credential Manager / Digital Credentials | **No** | – |
| Photo picker | No – uses SAF `OpenMultipleDocuments` (fine) | `WalletScreen.kt` |
| Share with explicit `FLAG_GRANT_READ_URI_PERMISSION` (Android 18 requirement) | Yes | `share/PassSharing.kt` |
| Network security config (user CAs trusted) | Yes | `res/xml/network_security_config.xml` |
| Catima-compatible exported ContentProvider | Yes (custom dangerous permission) | `contentprovider/CatimaContentProvider.kt` |
| Native libs (16 KB page relevance) | zxing-cpp, CameraX | build.gradle |

**Big gaps vs. an “ultimate” wallet:** time/relevance-driven notifications (incl. Live Updates / Now Bar), widgets (home + lock-screen hub), Wear OS, Quick Access Wallet integration.

---

## A. AOSP Android 12 → 18, version by version

### Android 12 (API 31)
| Feature | API / notes | Wallet value | Effort | Risk | Upstream |
|---|---|---|---|---|---|
| Material You dynamic color | `DynamicColors` / Compose `dynamicLightColorScheme` | Low-med | S | none | ✅ |
| SplashScreen API | `androidx.core:core-splashscreen` | Low | S | none | ? |
| Widget refresh (rounded corners, dynamic color, stateful checkboxes, `targetCellWidth`) | AppWidget | Med (if widgets) | – | – | ❌ |
| **Exact alarms need `SCHEDULE_EXACT_ALARM`** [V] | “Alarms & reminders” special access; compat flag `REQUIRE_EXACT_ALARM_PERMISSION` | — breaking | | Med | n/a |
| FGS can’t start from background [V] | use WorkManager expedited / exact alarm | — breaking | | | n/a |
| Notification trampolines blocked [V] | notification tap must use `PendingIntent.getActivity` directly | — breaking | | | n/a |
| `PendingIntent` mutability required, `android:exported` required [V] | | — | | | ✅ |
| Custom notification `RemoteViews` forced into standard template (48 dp collapsed) [V] | | relevant: don’t use custom views (also disqualifies Live Updates) | | | n/a |
Source: https://developer.android.com/about/versions/12/behavior-changes-12

### Android 13 (API 33)
| Feature | API | Value | Effort | Upstream |
|---|---|---|---|---|
| Runtime `POST_NOTIFICATIONS` [V-known] | must request before any reminder/Live Update | prerequisite | S | ✅ declared |
| Themed icons [V] | `<monochrome>` in `<adaptive-icon>` | Low | S | ✅ |
| Per-app language [V] | `android:localeConfig`, `LocaleManager.setApplicationLocales` (AppCompat 1.6 backport) | Med | S | ✅ (auto-generated) |
| Photo picker [V] | `ActivityResultContracts.PickVisualMedia` (no permission) | Low-med (importing barcode screenshots) | S | ❌ (uses SAF) |
| **QS tile placement prompt** [V] | `StatusBarManager.requestAddTileService(ComponentName, label, Icon, Executor, Consumer<Int>)` | **Med** – one-tap “Add wallet tile” in onboarding | S | ❌ |
| Clipboard preview / sensitive flag | `ClipDescription.EXTRA_IS_SENSITIVE` [I – not on the features page] | Low (copying pass codes) | S | ❌ |
Source: https://developer.android.com/about/versions/13/features

### Android 14 (API 34)
| Item | Detail | Impact |
|---|---|---|
| **`SCHEDULE_EXACT_ALARM` denied by default** for new installs targeting 33+ [V]; `USE_EXACT_ALARM` only for alarm/calendar apps (Play policy) [V] | Use `setWindow()` (≥10 min), `setAndAllowWhileIdle()`, WorkManager; check `canScheduleExactAlarms()` / `ACTION_REQUEST_SCHEDULE_EXACT_ALARM` | Boarding reminders: use inexact alarms + `setWhen()` countdown chips rather than exact alarms |
| FGS types mandatory [V] | | Don’t use an FGS for pass reminders at all |
| `TileService#startActivityAndCollapse(Intent)` throws [V] | | ✅ upstream already handles |
| Full-screen intent limited to calls/alarms [V] | `canUseFullScreenIntent` | Don’t use FSI for boarding |
| Runtime receivers need `RECEIVER_EXPORTED/NOT_EXPORTED`; implicit intents only to exported comps; zip path traversal throws [V] | pkpass is a zip → entries with `..` now throw | Good (security) |
| **Quick Access Wallet non-payment cards** [V] | `WalletCard.CARD_TYPE_NON_PAYMENT`, `getCardLocations`, `getNonPaymentCardSecondaryImage` (API 34) | see QAW deep dive |
| Partial photo access `READ_MEDIA_VISUAL_USER_SELECTED` [V] | | n/a (use picker) |
Sources: https://developer.android.com/about/versions/14/behavior-changes-14 , https://developer.android.com/about/versions/14/changes/schedule-exact-alarms , https://developer.android.com/reference/android/service/quickaccesswallet/WalletCard

### Android 15 (API 35)
| Feature | API | Value | Effort | Upstream |
|---|---|---|---|---|
| **Wallet role** replaces “default payment app” [V] | `RoleManager.ROLE_WALLET` (added API 35 [V]); Settings › Apps › Default apps. Qualifies if app has an APDU service with a static PAYMENT-category AID **or implements `QuickAccessWalletService`** [V source.android.com roles] | Med-High on Pixel/AOSP (see QAW) | M | ❌ |
| NFC observe mode / polling-loop filters [V] | `NfcAdapter.setObserveModeEnabled`, `HostApduService.processPollingFrames`, `CardEmulation.registerPollingLoopPatternFilterForService` | Low (only useful with readers you control) | L | ❌ |
| **Generated widget previews** [V] | `AppWidgetManager.setWidgetPreview(...)`; Glance: `GlanceAppWidget.providePreview`, `previewSizeMode`, `GlanceAppWidgetManager.setWidgetPreviews` (≈2 calls/h rate limit; compileSdk ≥35) | Med (widget picker shows *your* next pass) | S once widgets exist | ❌ |
| App-window screen sharing; `WindowManager.addScreenRecordingCallback` [V] | could auto-hide barcodes while recorded | Low | S | ❌ |
| Private space [V] | app in private space can’t post notifications when locked | test only | – | – |
| PdfRenderer upgrades (password, search, forms; `PdfRendererPreV` back to API 30) [V] | PDF tickets import/view | Med (PDF tickets) | M | partial (imports PDF) |
| Credential Manager in autofill/biometric flows [V] | not wallet-relevant | Low | | |
| **Edge-to-edge enforced** for targetSdk 35 [V] | | breaking | | ✅ handled |
| BOOT_COMPLETED can’t start some FGS types; dataSync FGS timeout [V] | | avoid FGS | | ✅ |
| **16 KB page size** – Play requires it since 1 Nov 2025 for apps targeting 15+ [V] | Native libs (zxing-cpp, CameraX) must be 16 KB-aligned; test on 16 KB emulator | breaking if a native lib is old | S (verify) | ⚠ verify |
Sources: https://developer.android.com/about/versions/15/features , https://developer.android.com/about/versions/15/behavior-changes-15 , https://source.android.com/docs/core/permissions/android-roles , https://developer.android.com/sdk/api_diff/35/changes/android.app.role.RoleManager , https://developer.android.com/develop/ui/compose/glance/generated-previews , https://android-developers.googleblog.com/2025/05/prepare-play-apps-for-devices-with-16kb-page-size.html

### Android 16 (API 36) and 16 QPR1 (API 36.1) / QPR2
| Feature | API | Value | Effort | Upstream |
|---|---|---|---|---|
| **Live Updates (promoted ongoing notifications)** [V] | `Notification.Builder#setRequestPromotedOngoing(true)` (**added API 36.1** [V api_diff]) or extra `EXTRA_REQUEST_PROMOTED_ONGOING` (`"android.requestPromotedOngoing"`); manifest `android.permission.POST_PROMOTED_NOTIFICATIONS` (normal perm); `setOngoing(true)`; `setContentTitle` required. Styles: Standard, BigText, Call, **ProgressStyle**, **MetricStyle** (17). **Disqualified** if custom `RemoteViews`, group summary, `setColorized(true)`, or channel `IMPORTANCE_MIN`. Check with `Notification.FLAG_PROMOTED_ONGOING`, `hasPromotableCharacteristics()`, `NotificationManager.canPostPromotedNotifications()`; settings intent `Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS`. Compat: `NotificationCompat.Builder.setRequestPromotedOngoing` + `NotificationCompat.ProgressStyle` (androidx.core **1.17.0**), `NotificationManagerCompat.canPostPromotedNotifications` (1.17.0). **No allowlist**; users control per-app; OEMs may add criteria. | **High** | M | ❌ |
| Status-bar chip [V] | `setShortCriticalText("G23")` or `setWhen()`; ≤96 dp; text <7 chars shown whole; `setWhen` ≥2 min in future shows countdown (“5min”); `setUsesChronometer`/`setChronometerCountdown` | **High** (gate / boarding countdown) | S (part of above) | ❌ |
| Usage policy for boarding passes [V] | Doc explicitly: “a boarding pass should be a standard notification many hours ahead and become a Live Update only when the user has arrived or boarding has begun.” Disallowed: upcoming calendar events, “quick access to app features” (use widget/QS tile), ambient info. Don’t repost after user dismisses (`setDeleteIntent`). | — design constraint | | |
| `ProgressStyle` [V] | `Notification.ProgressStyle().setProgress().setProgressSegments(Segment…).setProgressPoints(Point…).setProgressTrackerIcon()` | Med (e.g. “check-in → boarding → departure” timeline) | S | ❌ |
| **Lock-screen widgets (“hub mode”)** [V] | AOSP for phones+tablets from the release after 16 QPR1 (i.e. 16 QPR2); all widgets eligible by default; opt out with `widgetCategory="not_keyguard"` (in `xml-36`); launching an activity requires unlock **or** `android:showWhenLocked="true"` | Med-High (pass widget on charging/lock hub) | comes with widgets | ❌ |
| Predictive back on by default for targetSdk 36 [V] | | | | ✅ |
| Edge-to-edge opt-out removed (36) [V] | | | | ✅ |
| Orientation/resizability ignored on sw≥600dp (36; opt-out property) [V] | DeX/tablets/foldables | breaking-ish | | check |
| `KeyStoreManager.grantKeyAccess` key sharing, Ranging, CDM presence [V] | not needed | Low | | |
| Local-network permission (opt-in phase in 16) [V] | | see 17 | | |
| **AppFunctions** [V] | `androidx.appfunctions`: `AppFunctionService`, `@AppFunctionServiceEntryPoint`, `@AppFunctionDeclaration`, `@AppFunctionSerializable`; API 36+; callers need privileged `EXECUTE_APP_FUNCTIONS` (system assistants only); **experimental**, Gemini use requires applying to the Connected Apps Platform developer preview and submitting an app bundle | Low-Med (“Gemini, show my boarding pass”) | M | ❌ |
| Constrained satellite networks (16 QPR2) [V-mention] | no API names on 17 features page | Low | | |
Sources: https://developer.android.com/develop/ui/views/notifications/live-update , https://developer.android.com/develop/ui/views/notifications/progress-centric , https://developer.android.com/sdk/api_diff/36.1/changes/android.app.Notification.Builder , https://developer.android.com/jetpack/androidx/releases/core , https://developer.android.com/about/versions/16/features , https://developer.android.com/about/versions/16/behavior-changes-16 , https://android-developers.googleblog.com/2025/03/widgets-on-lock-screen-faq.html , https://9to5google.com/2025/08/20/android-qpr2-lock-screen-widgets/ [S] , https://developer.android.com/ai/appfunctions

### Android 17 (API 37) — stable 16 Jun 2026; upstream already targets it
| Feature | API | Value | Effort | Upstream |
|---|---|---|---|---|
| **`MetricStyle` notification** [V] | `Notification.MetricStyle`, `Notification.Metric` (+ `FixedDate/FixedFloat/FixedInt/FixedText/FixedTime/TimeDifference`), `setCriticalMetric(int)`; ≤3 metrics (label+value+optional unit), ≤3 actions; as Live Update the metric value replaces the title. Compat: `NotificationCompat.MetricStyle` (androidx.core **1.19.0**). Not supported on Wear (shows without metrics). | **High** – perfect for Gate / Seat / Boards-in | S on top of Live Updates | ❌ |
| Semantic colors in Live Updates [V] | `Notification.createSemanticStyleAnnotation(SEMANTIC_STYLE_INFO/SAFE/CAUTION/DANGER)` (e.g. “Gate changed” in orange) | Med | S | ❌ |
| Handoff [V] | `Activity.setHandoffEnabled(boolean, HandoffActivityParams)`, `onHandoffActivityDataRequested` | Low (phone→tablet) | S | ❌ |
| `setExactAndAllowWhileIdle` with `OnAlarmListener` [V] | still an exact alarm | Low | | |
| Contacts picker `ACTION_PICK_CONTACTS` [V] | n/a | – | | |
| **Behavior (targetSdk 37) – may break you:** [V] | | | | |
| • Widget bitmap budget | `updateAppWidget` throws `IllegalArgumentException` if bitmaps exceed `6 × width × height` bytes (Glance `ImageProvider(bitmap)` included). Barcodes: render ALPHA_8/RGB_565 or serve via `content://` URI (not counted) | breaks naive barcode widgets | | ❌ (no widgets yet) |
| • `ACCESS_LOCAL_NETWORK` runtime perm (NEARBY_DEVICES group) | pass `webServiceURL` on a LAN / self-hosted server needs it | Med for self-hosters | S | ❌ |
| • Certificate Transparency on by default; ECH on | test pass-update servers with private CAs | Low | | |
| • Large-screen orientation/resizability opt-out gone (sw≥600dp) | DeX / tablets | Low | | |
| • BAL hardening for `IntentSender`; static-final reflection blocked; lock-free MessageQueue | library issues only | Low | | |
| • `setContentCaptureEnabled(false)` no-op → use `FLAG_SECURE` | only if you want to hide passes from screenshots/AI | Low | | |
| • All apps: memory limiter (`REASON_MEMORY_LIMITER`), OTP SMS withholding, keystore 50k key cap | | Low | | |
Sources: https://developer.android.com/about/versions/17/features , https://developer.android.com/develop/ui/views/notifications/metric-style , https://developer.android.com/about/versions/17/behavior-changes-17 , https://developer.android.com/about/versions/17/behavior-changes-all , https://android-developers.googleblog.com/2026/06/Android-17.html

### Android 18 (API 38) — Beta 1 released 3–4 Dec 2026, Platform Stability targeted Feb 2027 [V]
| Item | Detail | Impact for this app |
|---|---|---|
| **No implicit URI grants for `ACTION_SEND`/`SEND_MULTIPLE`/`IMAGE_CAPTURE`** when targeting 38 (not enforced in Beta 1) | add `FLAG_GRANT_READ_URI_PERMISSION` | ✅ upstream `PassSharing.kt` already sets it; also check any future camera-capture intents; detect with `StrictMode.VmPolicy.Builder#detectImplicitUriPermissionGrant()` |
| Monitor sync on value-based classes disallowed (target 38); ART sealed-class verification (`VerifyError` for runtime mocks of sealed types) | upstream has ~15 `sealed` types; risk only for instrumented tests with mocking | Low |
| Per-process soft memory limits for UI-less service processes | WorkManager fine | Low |
| Lock-free `MessageQueue` for all apps; `PackageManager.addPermission` deprecated | | Low |
| Embedded photo picker navigation/camera button APIs; HEIC→JPEG in picker | `EmbeddedPhotoPickerFeatureInfo.Builder…` | Low |
| Lock-screen **app shortcuts** (user can put any app in the lock-screen corner) [S androidheadlines] | free entry point – pairs with `showWhenLocked` pass view | Med (zero code) |
| Notification badge counts [S] | | Low |
Sources: https://developer.android.com/about/versions/18/blog-beta1 , https://developer.android.com/about/versions/18/release-notes , https://androidheadlines.com/2026/12/android-18-beta-1-is-out-and-it-adds-a-pretty-handy-lock-screen-feature.html [S]

---

## A.1 Deep dive — Live Updates for passes (the #1 feature)

Recipe (Kotlin, androidx.core ≥ 1.19 for MetricStyle, ≥ 1.17 for the rest; upstream uses core-ktx 1.19.1 ✅):

1. Manifest: `<uses-permission android:name="android.permission.POST_PROMOTED_NOTIFICATIONS"/>` (normal permission, no prompt) + existing `POST_NOTIFICATIONS`.
2. New channel e.g. `pass_live` at `IMPORTANCE_DEFAULT`/`HIGH` (never MIN). Keep the existing “pass updated” channel separate.
3. Scheduling (no exact alarms): at import/update, compute triggers from `relevantDates` / BCBP flight date / `expirationDate`; enqueue a `OneTimeWorkRequest` (or `AlarmManager.setWindow`) for (a) “day-of” standard notification and (b) the promotion moment (boarding time − N min, or when the user taps “I’m at the airport/venue”). Upstream’s `PassRelevantDate` model and `bcbpParser` dependency make this straightforward.
4. Build:
   ```kotlin
   NotificationCompat.Builder(ctx, "pass_live")
     .setSmallIcon(R.drawable.ic_plane)              // shown in chip
     .setContentTitle("HKG → ALA  KC 924")
     .setOngoing(true)
     .setRequestPromotedOngoing(true)
     .setShortCriticalText("G23")                      // chip text (<7 chars shows whole)
     .setWhen(boardingEpochMs).setShowWhen(true)       // chip countdown when ≥2 min away
     .setStyle(NotificationCompat.MetricStyle()…)      // API 37+: Gate / Seat / Boards; else BigText/ProgressStyle
     .setContentIntent(openPassFullscreenOnLockScreen) // pass view already supports showWhenLocked
     .addAction(R.drawable.ic_qr, "Show code", …)
     .setDeleteIntent(userDismissed)                   // don't repost after dismiss
   ```
5. Fallback chain: API 37 → MetricStyle; API 36.1 → ProgressStyle or BigText promoted; API 28–36.0 → ordinary ongoing/heads-up notification (still useful on One UI/HyperOS which may not promote it).
6. Update via `NotificationManagerCompat.notify(sameId, …)` when the pass server pushes gate changes (upstream already polls via `UpdateWorker`).
7. End: cancel after departure / event end / `expirationDate`.

Where it shows up: status-bar chip, lock screen/AOD top, Pixel shade; Samsung Now Bar (One UI 8+, see C); OnePlus Live Alerts (user toggle per app); Wear OS 7 watches via bridging (OEM-dependent).

## A.2 Deep dive — Quick Access Wallet + Wallet role (Pixel/AOSP)

- `QuickAccessWalletService` (API 30) feeds `WalletCard`s to the System UI wallet (power menu on 11; **QS shade + lock-screen shortcut on 12+**) [V]. API 34 added `CARD_TYPE_NON_PAYMENT`, card locations and a secondary image for non-payment cards (tickets, transit) [V].
- Manifest: service with `android:permission="android.permission.BIND_QUICK_ACCESS_WALLET_SERVICE"`, action `android.service.quickaccesswallet.QuickAccessWalletService`, meta-data `android.quickaccesswallet` → XML with `settingsActivity`, `targetActivity`, `shortcutShortLabel` (≤20 chars), `shortcutLongLabel`; implement `onWalletCardsRequested`, `onWalletCardSelected`, `onWalletDismissed` [V].
- **Gate:** pre-15 the reference says the system binds only if the app is the **default NFC payment app** with an HCE/off-host APDU service [V]. On Android 15+, AOSP’s role doc says an app qualifies for the **WALLET role** by implementing `QuickAccessWalletService` alone [V]. *Inferred trade-off*: the WALLET role is the single “default wallet” — if the user picks FossWallet, payment-AID taps no longer go to Google Wallet/bank apps unless they’re in the foreground [V: Android 15 features: taps go to the role holder unless another app registered for the AID is foreground]. So this is a **power-user opt-in**, great for people who don’t pay by phone, bad for those who do.
- One UI: Samsung uses its own Samsung Wallet swipe-up and does not appear to ship the AOSP QAW panel [I] → **no effect on a One UI 9 phone**; Pixel/AOSP-ish ROMs only.
- Value Med (High for Pixel users who don’t use tap-to-pay), effort M, risk Med (role conflict, store-review questions).

## A.3 Widgets (home, lock-screen hub, generated previews)

- Use Jetpack Glance (Compose-like) for “Next pass” (auto-selects by relevant date) and “Pinned pass barcode” widgets. Generated previews on 35+ [V]. Eligible for the lock-screen hub on 16 QPR2+ by default [V]; tapping requires unlock unless the target activity is `showWhenLocked` [V] — upstream’s pass view can be made so.
- Android 17 bitmap budget (`6×w×h` bytes) [V]: render QR/Aztec/PDF417 to `ALPHA_8`/`RGB_565` at the widget’s pixel size, or expose via a `content://` URI from `PassProvider` (URI images don’t count but are decoded at full res by the host).
- Security: barcodes on the lock screen are visible to anyone holding the phone → make “show code on lock screen” an explicit opt-in [I].
- Value High, effort M, risk Low-Med.

## A.4 Digital Credentials / Credential Manager Holder API

- Holder apps register credentials with `RegistryManager.create(ctx).registerCredentials(OpenId4VpRegistry(...))`; present via activity filtering `androidx.credentials.registry.provider.action.GET_CREDENTIAL`; formats **mdoc (ISO 18013-5) and SD-JWT VC** over OpenID4VP; artifacts `androidx.credentials.registry:registry-provider(-play-services)`, `registry-digitalcredentials-{mdoc,openid,sdjwtvc}` **1.0.0-alpha05**; API 23+ [V]. No approval step is documented [V: not addressed]; the `-play-services` artifact implies Play-services transport [I].
- pkpass tickets/loyalty cards are **not** verifiable credentials → **no fit for the core use case**. Only relevant if the fork later stores EU-DI / mDL credentials (needs issuer cooperation). Value Low (now), effort XL, risk High (crypto, GMS dependency).
Source: https://developer.android.com/identity/digital-credentials/credential-holder , https://developer.android.com/identity/digital-credentials/credential-holder/present-credentials

## A.5 NFC / HCE realities [V + I]
- HCE (`HostApduService`) lets you answer any reader that selects your AID. Real-world loyalty/ticket NFC uses **Apple VAS** or **Google Smart Tap**, both proprietary, keyed per merchant and restricted to Apple/Google Wallet [I]; Android gives a third-party app no route into those. Observe mode / polling-loop filters (15) and API 36 `CardEmulation.registerNfcEventCallback` [V] don’t change that.
- Practical uses: (1) qualify for QAW/Wallet role (A.2), (2) custom readers you control (hackerspace/club doors), (3) *reading* NFC tags/URLs to import passes (`NfcAdapter` reader mode). Value Low, effort L.

## A.6 Other AOSP items (brief)
- `requestAddTileService` (33) — onboarding prompt for existing QS tile. **High value/S effort.**
- Dynamic shortcuts (`ShortcutManagerCompat.pushDynamicShortcut`) for the next 1–4 relevant passes on long-press of the icon; launcher-agnostic. Med/S.
- `CalendarContract` insert intent (no permission) “Add event/flight to calendar” from pass. Med/S.
- PDF ticket rendering via `PdfRenderer` / Jetpack PDF. Med/M.
- Location relevance (pkpass `locations`/`beacons`): needs fine+background location (Play policy friction) or GMS geofencing; **not recommended** [I].
- Health/Health Connect: not relevant. Satellite/constrained networks: low.

---

## B. Wear OS (incl. Galaxy Watch)

| Surface | API | Fit for a pass/barcode | Notes |
|---|---|---|---|
| **Wear OS 7 Live Updates** [V] | same Live Updates API; phone-posted Live Updates are **bridged** on supporting OEMs; local Live Updates replace Ongoing Activities for watch apps | **High & ~free** once phone Live Updates exist | `MetricStyle` not supported on Wear (metrics dropped); use `setWhen` for countdowns |
| Tiles (ProtoLayout 1.4 / Tiles 1.6 stable; `Material3TileService`) [V] | barcode as `ImageResource` (QR/Aztec fine; PDF417 wide codes poor on round screens [I]) | High for “Next pass” | Wear OS 6 added M3 Expressive tiles [V] |
| **Wear Widgets** (Wear OS 7; `glance-wear` + RemoteCompose; 2×1 / 2×2 cards) [V] | successor to Tiles | High (future-proof) | Google “encourages adopting Wear Widgets” |
| Complications (`ComplicationDataSourceService`, SMALL_IMAGE/SHORT_TEXT) | “G23 · 14:05” on watch face | Med | [I] standard API |
| Ongoing Activities (`androidx.wear.ongoing`) | | superseded by Live Updates on Wear 7 [V] | |
| Data sync phone↔watch | **Data Layer API is part of Google Play services**; package name + signing key must match [V] | **Blocker for a pure-FOSS/F-Droid build** | Options: `gms` flavor; or standalone watch app importing passes itself [I] |
| Galaxy Watch | One UI 8 Watch = Wear OS 6 [S]; One UI 9 Watch = **Wear OS 7** rolling to Watch 8/8 Classic from Nov 2026 [S] | Same Wear APIs; Tizen/Accessory SDK irrelevant | |
Sources: https://developer.android.com/training/wearables/notifications/live-updates , https://android-developers.googleblog.com/2026/05/whats-new-wear-os-7.html , https://android-developers.googleblog.com/2025/05/whats-new-in-wear-os-6.html , https://developer.android.com/training/wearables/data/overview , https://www.ghacks.net/2026/11/10/samsung-rolls-out-one-ui-9-watch-with-wear-os-7-to-the-galaxy-watch-8-and-galaxy-watch-8-classic/ [S]

Recommendation: ship phone Live Updates first (gets bridged to Wear 7 for free where the OEM allows), then a `wear` module with one Tile/Widget + Data Layer in a `gms` flavor. Value High for watch owners, effort L, risk Med (GMS dependency, barcode scannability on small screens).

---

## C. OEM skins

### C.1 Samsung One UI (the target phone is on **One UI 9 / Android 17** since Oct 2026 [S])

| Feature | Public? | How to integrate | Fallback | Value / Effort |
|---|---|---|---|---|
| **Now Bar & Live Notifications** | One UI 7: **private/allowlisted** – Samsung extras `android.ongoingActivityNoti.*` + meta-data `com.samsung.android.support.ongoing_activity`, “only whitelisted apps are honored” [S – dev.to, low-confidence]. One UI 8+: **adopts Android 16 Live Updates API** – any app using `setRequestPromotedOngoing` can appear in status bar & Now Bar [S AndroidAuthority; Google I/O confirmation]; some builds gated behind dev option “Live notifications for all apps” [S OneSignal docs]; One UI 8.5 adds a per-app Live notification setting [S community]; One UI 9 expanded third-party support [S sammobile headline, page not retrievable] | Implement standard Live Updates (A.1). **Do not** use the One UI 7 private extras. Test on a One UI 9 phone: Settings › Lock screen & AOD › Now Bar (Live notifications), app’s notification settings, and Developer options. | Ordinary ongoing/heads-up notification | **High / M** (same code as AOSP) |
| Lock-screen/AOD widgets | One UI 7+: 1–2 widgets on lock screen/AOD [V samsung.com support]; third-party widget eligibility **unclear** [S: “One UI 8 could bring third-party lock-screen widgets”] | Build normal Glance widget; test on device | Home-screen widget | Med / (comes with widgets) |
| Samsung Wallet “Add to Samsung Wallet” | Partner program requires a **Samsung Developer Business Account** + company review + CSR/encryption setup; partners can manage only **their own registered card templates** [V] | Not feasible for a holder/aggregator app re-issuing other companies’ passes [I] | Keep pkpass in-app | **Low / XL** – skip |
| Edge panels | **Galaxy Edge SDK ended 5 Dec 2023**; One UI 7 stopped downloadable 3rd-party panels [V/S] | none | App shortcuts / QS tile | Skip |
| Good Lock | no third-party API [I] | – | – | Skip |
| Galaxy AI (Now Nudge, Now Brief) | no public Galaxy AI SDK found for third-party apps [I]; Now Nudge surfaces reservation info from messages itself [V news.samsung.com] | Android **AppFunctions** is the cross-OEM path (experimental) | – | Low |
| DeX / large screens | DeX = Android desktop windowing; with targetSdk 37 orientation/resizability opt-outs are ignored on sw≥600dp [V] | Make pass UI adaptive (two-pane list/detail) | – | Low-Med / M |
| QS tile, lock-screen shortcuts, side-key double-press | stock One UI lets users pick any app [I] | Existing `WalletTileService` + `requestAddTileService`; `showWhenLocked` pass view | – | Med / S |
| Quick Access Wallet panel | Samsung doesn’t appear to use AOSP QAW [I] | – | – | n/a on Samsung |
| Galaxy Watch | see B | | | |
Sources: https://www.androidauthority.com/one-ui-8-live-updates-support-3573794 [S], https://9to5google.com/2025/07/09/samsung-one-ui-8-now-bar-third-party-apps/ [S], https://documentation.onesignal.com/docs/en/android-live-notifications [S], https://dev.to/forge-stackobea/how-to-implement-dynamic-island-for-ios-and-live-notifications-now-bar-on-android-155b [S, low confidence], https://r2.community.samsung.com/t5/Galaxy-S/Android-16-s-Live-Updates-feature/td-p/20774921 [S], https://www.sammobile.com/news/now-bar-one-ui-9-support-three-more-types-third-party-apps/ [S, title only], https://9to5google.com/2026/10/12/one-ui-9-update-available-galaxy-s24-z-fold-6-flip-6/ [S], https://www.samsung.com/ae/support/mobile-devices/how-to-add-widgets-on-the-lock-screen-and-aod-in-one-ui-7-or-later/ , https://developer.samsung.com/wallet/GetStarted/OnboardingAndCredentials.html , https://developer.samsung.com/galaxy-edge/overview.html , https://www.androidauthority.com/edge-panels-samsung-one-ui-7-3504558 [S], https://news.samsung.com/global/samsung-begins-official-rollout-of-one-ui-9-bringing-the-latest-galaxy-experiences-to-more

### C.2 Xiaomi HyperOS — Focus notifications / Super Island
- **Allowlisted.** Official dev guide: put a JSON `param_v2` template in extras `miui.focus.param`, images in `miui.focus.pics` (`miui.focus.pic_*`), actions in `miui.focus.actions`; optional `miui.focus.rvBar`/`rvBarNight` RemoteViews. Detect: `Settings.System "notification_focus_protocol"` (1/2/3 = OS1/2/3), `persist.sys.feature.island` (OS3 islands), `hasFocusPermission()` via `content://miui.statusbar.notification.public` `canShowFocus` [V dev.mi.com].
- Permission: apply by email to Xiaomi push team with company entity, channel, scenario, screenshots; granted until 31 Dec each year, must reapply [V dev.mi.com FAQ]. Individual/FOSS eligibility not addressed [V].
- Whether HyperOS 3 maps AOSP Live Updates to Super Island automatically: **not documented** [I – test].
- Fallback: standard notification (`filterWhenNoPermission`). Value Med, effort M + bureaucracy, risk Med.
Sources: https://dev.mi.com/xiaomihyperos/documentation/detail?pId=2131 , https://dev.mi.com/xiaomihyperos/documentation/detail?pId=2146 , https://help.aliyun.com/en/document_detail/3037956.html [S]

### C.3 OPPO / OnePlus (ColorOS / OxygenOS 16)
- **OxygenOS 16 Live Alerts accept any third-party app using Android 16 Live Updates**, but off by default per app – user toggles “Show Live Updates on Live Alerts” [S AndroidAuthority]. → **Public, zero extra code.**
- OPPO **Fluid Cloud** proprietary path: requires contacting OPPO for confirmation + client_id/secret; ColorOS 15+; scenarios TAXI/DELIVERY/PICKUP/MATCH/NAVIGATION/TASK; local updates via `ContentProviderClient` [S Alibaba EMAS doc]. → **Allowlisted**; skip.
Sources: https://www.androidauthority.com/oxygenos-16-features-3607625/ [S], https://help.aliyun.com/en/document_detail/2997310.html [S]

### C.4 vivo (OriginOS “Atomic Island”), Huawei (HMS “Live View”), Honor (Magic Capsule)
- vivo: email application for permission; scenarios include **flight, train, movie**; local creation via native notification API with extras [S].
- Huawei (HarmonyOS 4.x Android-based, HMS): **Live View** permission applied per scenario in AppGallery Connect; scenarios include **FLIGHT** and **TRAIN**; local creation supported; rate limit 10 updates/5 min [S]. HarmonyOS NEXT isn’t Android → out of scope.
- Honor Magic Capsule: no public third-party developer doc found [I – private].
- All allowlisted/business-gated → low priority; standard notification fallback.
Sources: https://help.aliyun.com/zh/document_detail/3030718.html [S], https://help.aliyun.com/zh/document_detail/2983768.html [S]

### C.5 Google Pixel
- Live Updates chips/lock screen: native AOSP [V]. Lock-screen widget hub (16 QPR2) [V/S]. Quick Access Wallet + Wallet role (A.2) [V]. Lock-screen app shortcuts (18 beta) [S].
- **At a Glance**: no third-party API (Google Wallet/Calendar/Gmail data only) [I]. Nov 2026 Pixel Drop: AI “custom widgets” and custom icon styles – no developer hook [V blog.google]; themed `<monochrome>` icon already handled.
Source: https://blog.google/products-and-platforms/devices/pixel/november-2026-pixel-drop/

---

## D. Master scoring table (value for a wallet / effort / risk / status)

| # | Feature | Availability | Public? | Value | Effort | Risk | Upstream |
|---|---|---|---|---|---|---|---|
| 1 | Relevant-date reminders (standard notif via WorkManager/inexact alarm) | API 28+ | Public | High | S-M | Low | ❌ |
| 2 | **Live Updates** (promoted ongoing, chip with `setShortCriticalText`/`setWhen`) | 36.1+; Samsung Now Bar (One UI 8+), OnePlus Live Alerts, Wear 7 bridge | Public, no allowlist (OEM criteria possible) | High | M | Low-Med (policy: only when boarding/at venue) | ❌ |
| 3 | `MetricStyle` Gate/Seat/Time + semantic colors | 37+ | Public | High | S (on #2) | Low | ❌ |
| 4 | Glance home widget “next pass / pinned barcode” + generated previews | 28+ (previews 35+) | Public | High | M | Med (17 bitmap cap) | ❌ |
| 5 | Lock-screen widget hub eligibility (+ `showWhenLocked` target) | 16 QPR2+ Pixel/AOSP; One UI unclear | Public | Med-High | S (on #4) | Med (privacy) | ❌ |
| 6 | `requestAddTileService` prompt for existing QS tile | 33+ | Public | Med | S | Low | ❌ (tile ✅) |
| 7 | Dynamic shortcuts for upcoming passes | 25+ | Public | Med | S | Low | ❌ (pinned ✅) |
| 8 | Wear OS Tile / Wear Widget + Data Layer | Wear 5–7 incl. Galaxy Watch | Public but **GMS-dependent** | High (watch users) | L | Med | ❌ |
| 9 | Quick Access Wallet + Wallet role | 30+ (non-payment cards 34+, role 35+) Pixel/AOSP | Public, but role displaces payment wallet | Med | M | Med | ❌ |
| 10 | ProgressStyle timeline (check-in→boarding→departure) | 36+ | Public | Med | S | Low | ❌ |
| 11 | Calendar insert intent | all | Public | Med | S | Low | ❌ |
| 12 | `ACCESS_LOCAL_NETWORK` handling for LAN pass servers | 37+ target | Public | Med (self-hosters) | S | Low | ❌ |
| 13 | Adaptive two-pane layout (DeX/tablet/foldable) | all; enforced 37 on sw≥600dp | Public | Low-Med | M | Low | ? |
| 14 | AppFunctions (“show my boarding pass” via Gemini) | 36+ | Experimental, Gemini EAP | Low-Med | M | High (churn) | ❌ |
| 15 | Xiaomi Focus/Super Island | HyperOS 2/3 | **Allowlisted** (email, yearly) | Med on Xiaomi | M | Med | ❌ |
| 16 | OPPO Fluid Cloud / vivo Atomic Island / Huawei Live View | ColorOS 15+ / OriginOS / HMOS 4 | **Allowlisted/business** | Low | M-L | Med | ❌ |
| 17 | Samsung Now Bar private extras (One UI 7) | One UI 7 | **Allowlisted** | Low (One UI 8+ uses AOSP) | M | High | ❌ |
| 18 | Add to Samsung Wallet | – | Business issuer program | Low | XL | High | ❌ |
| 19 | Digital Credentials Holder (mdoc/SD-JWT) | 23+ via Play services | Public alpha | Low (not pkpass) | XL | High | ❌ |
| 20 | HCE / NFC passes | – | Public API, but VAS/Smart Tap closed | Low | L | High | ❌ |
| 21 | Edge panels / Good Lock / Galaxy AI SDK / At a Glance | – | Ended / none / none / none | – | – | – | – |

---

## E. Breaking changes to watch (ordered by likelihood of biting this app)

1. **Android 17 widget bitmap budget** (target 37 → already active upstream): any future barcode widget must stay under `6×w×h` bytes or use URI images. [V]
2. **Android 17 `ACCESS_LOCAL_NETWORK`** (target 37 → active): pass-update calls to LAN/private-IP `webServiceURL`s fail without it; also CT-by-default + ECH may affect private servers. [V]
3. **Android 18 implicit URI grants** (target 38; enforcement after Beta 1): sharing already sets the flag ✅; re-check any new `ACTION_SEND_MULTIPLE` / capture intents. [V]
4. **Exact alarms** (12/14): don’t make reminders depend on `SCHEDULE_EXACT_ALARM`; use `setWhen` countdown chips so the notification itself counts down. [V]
5. **16 KB pages**: verify zxing-cpp 3.1.1 and CameraX 1.6.1 `.so` alignment (`zipalign -c -P 16` / APK Analyzer) and test on a 16 KB emulator. [V requirement / I that current versions comply]
6. **Live Update policy**: Google lists “upcoming calendar events” and “quick access to app features” as disallowed; promote only when boarding/entry is imminent, honour dismissal. OEMs may add criteria. [V]
7. **Android 18 ART**: sealed-type verification & value-class monitor ban — instrumented tests mocking sealed types, old reflection-based libs. [V/I]
8. **Wear Data Layer = Play services**: plan flavors if the fork stays on F-Droid. [V]
9. **Large screens** (16/17): orientation locks ignored on sw≥600dp, incl. DeX/external displays [V/I].
