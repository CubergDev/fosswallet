# "Ultimate" Android pass wallet — fork of FossWallet: feature & native/perf research

Date: 2026-12-08. Upstream analysed: `SeineEloquenz/fosswallet` @ `f41887e` (origin/main, v0.52.0, versionCode 122), clone at `/home/claude/seineeloquenz/fosswallet` (paths below are relative to it).

Legend: **[V]** = verified (read in code / measured / read on the cited page). **[I]** = inferred (my reasoning, not directly confirmed).

---

## 0. TL;DR

- FossWallet is a clean single-module Compose app (≈11.5k LOC main, 30+ test classes) that covers the **classic** PassKit (pre-iOS 18) spec well: 5 styles, all field formatting keys, 28 action URLs, localization incl. images, additionalInfoFields, voided, pull updates with registration. **[V]**
- It is **missing everything Apple added since iOS 18**: `semantics` (added and then reverted in Nov 2026), `preferredStyleSchemes` (poster event tickets / semantic boarding passes), `upcomingPassInformation`, iOS 27 `posterGeneric` + `footerFields` + `featuredActions`, `nfc`, `sharingProhibited`/`sharing`, `groupingIdentifier`, `footerBackgroundColor`/`useAutomaticColors`, `artwork`/`venueMap` images. **[V]**
- It **never uses relevance data** (relevantDates/locations/beacons) for notifications, lock-screen surfacing or widgets; no widgets, no Wear OS app (only Gadgetbridge via a Catima-compatible ContentProvider), no Live Updates. **[V]**
- Two correctness gaps worth fixing first: pass identity is `sha256(pass.json)` instead of `(passTypeIdentifier, serialNumber)` → re-imported/re-issued passes duplicate; and a `posterGeneric`-only pass would render **empty**. **[V]**
- Perf: R8 + resource shrinking on, but **no app-specific Baseline/Startup Profile** (the shipped `baseline.prof` contains 0 app classes), `-dontobfuscate`, a 6.0 MB single dex, a universal 14.3 MB APK with 4 ABIs of zxing-cpp + CameraX natives, and a legacy MaterialComponents/AppCompat theme pulled in only for the window theme and `ScanActivity`. **[V]**

---

## 1. Current FossWallet capabilities (code walk)

### 1.1 Module layout & stack **[V]**
- Single Gradle module `:app` (`settings.gradle.kts`), package `nz.eloque.foss_wallet`. AGP 9.5.1, Kotlin 2.4.21, compileSdk/targetSdk 37, minSdk 28, JVM 17 (`app/build.gradle.kts`, `gradle/libs.versions.toml`).
- Compose BOM 2026.09.00, Material3 `1.5.0-rc01`, Navigation 3 (`ui/Route.kt`, `ui/WalletApp.kt`), Hilt + KSP, **Room 3** (`androidx.room3`, schema v31, `persistence/WalletDb.kt`), WorkManager, Ktor(OkHttp engine), Coil 3 (+SVG), ZXing (encode) + zxing-cpp 3.1.1 (decode), CameraX 1.6.1, `BCBPParser` 0.2.1 (nielstron), dd-plist, json-sanitizer, aboutlibraries, skydoves color-picker, author's own `compose-kit`.
- Data: `model/Pass.kt` is a Room entity holding all parsed data (field lists serialized via `persistence/TypeConverters.kt`); `PassMetadata` (archived, autoArchive, updatedAt, registeredDeviceId, groupId), `PassGroup`, `Tag`/`PassTagCrossRef`, `Attachment` (arbitrary user files per pass), `PassLocalization` (pass.strings rows). Original `.pkpass` bytes are kept on disk (`model/OriginalPass.kt`) and re-parsed on parser version bumps (`persistence/BackfillWorker.kt`, `PassParser.VERSION`).

### 1.2 Import paths **[V]**
- Intent filters for every pkpass/pkpasses MIME variant + `application/octet-stream`, `ACTION_SEND`, `image/*`, `application/pdf`, and `fosswallet://pass/<id>` deep links (`AndroidManifest.xml`).
- `.pkpass`: `persistence/loader/PassLoader.kt` — unzips, picks the largest `@1x/@2x/@3x` image per name, reads `xx.lproj/pass.strings`, **does not verify `manifest.json` hashes or the PKCS#7 `signature`** (`// TODO check signature before returning`).
- `.pkpasses`: `persistence/loader/PassesLoader.kt`; multi-pass imports are auto-grouped (`PassStore.import`). Export to `.pkpasses` (`persistence/bundle/PassBundler.kt`, `share/PassSharing.kt`) — only passes that have an original file (user-created passes cannot be exported; upstream issue #405).
- `application/vnd.espass-espass` is declared in the SEND filter but there is no espass parser (it will fail as "unknown input"). **[V]**
- Image/PDF → barcode: `ui/screens/create/ScanActivity.kt` (CameraX live scan + photo capture + file picker with preview), `FileScanner.kt` (zxing-cpp, tryHarder/rotate/invert/denoise/downscale), `PreviewDocument.kt` uses `PdfRenderer`. The result becomes a user-created pass via the create form (`CreateView.kt`, 884 lines) — **no OCR / no text extraction** from the PDF/photo; only the barcode is kept.
- In-app WebView that spoofs an iPhone Safari UA and intercepts pkpass responses (`ui/screens/webview/WebviewView.kt`) — handy for "Add to Apple Wallet"-only sites.
- **BCBP (IATA boarding pass barcode)**: `ui/screens/scan/ScanView.kt` offers "save as boarding pass" when `IataBcbp.parse()` succeeds; `ScanViewModel.saveBcbpPass` builds a `boardingPass`/AIR pass with from/to IATA codes, seat, passenger, class, status, flight code, date, PNR, e-ticket, sequence, FF number. Limitations: **first leg only** (multi-leg BCBP not split), labels hard-coded English, date is start-of-day in the *device* zone (BCBP has no time), no airport names/time zones/terminal, generic app icon, expiry = date+2d.

### 1.3 Rendering **[V]**
- `ui/card/PassCard.kt` + `PassShapes.kt` draw Apple-like shapes per style (boarding cut-outs, event notch, coupon perforation), strip/thumbnail/background (blurred, API 31+), footer image for boarding passes, voided dimming, fixed density (ignores font scale — intentional for fidelity, but an a11y concern **[I]**).
- Fields: `ui/card/PassLabels.kt` — attributedValue HTML via `AnnotatedString.fromHtml` + sanitize, data detectors via system TextClassifier (`ui/card/DataDetection.kt`), textAlignment, event-ticket auxiliary rows, date/time styles incl. `isRelative`/`ignoresTimeZone` (`parsing/TimeParser.kt`, `model/field/PassDateTime.kt`), `currencyCode`, `numberStyle` (`model/field/NumberStyle.kt`).
- Barcodes: `model/BarCode.kt` — 14 formats incl. iOS 27's Code39/Codabar/EAN13/ITF (`PKBarcodeFormatI2of5`), encoded **without ECI** (fixes scanner rejections), unsupported formats fall back to QR with a warning dialog. Fullscreen swipe between barcodes, optional max brightness (`compose_kit.effect.UpdateBrightness`), barcode position setting.
- Pass view (`ui/screens/pass/PassView.kt`): additionalInfoFields, action links (`model/PassLink.kt`, 28 URL/phone/email keys), attachments, back fields, "last updated" stamp, show-when-locked (`ui/AllowOnLockscreen.kt`).

### 1.4 Updates **[V]**
- `api/PassbookApi.kt`: `GET {webServiceURL}/v1/passes/{type}/{serial}` with `Authorization: ApplePass …`, handles 200/204/304/401/403, follows redirects without the auth header (S3-style), and **registers** (`POST …/devices/{deviceId}/registrations/…`) with the per-pass random UUID as a fake `pushToken` when the issuer answers 204; unregisters on delete.
- Not implemented: `If-Modified-Since`/`Last-Modified` (so 304 never happens → full download every poll), `GET …/registrations/{type}?passesUpdatedSince=`, `POST /v1/log`. No push (no APNs on Android; see §2).
- `api/UpdateScheduler.kt`: one **periodic WorkManager job per pass**, user interval (default 60 min), opt-in (`SettingsStore.isSyncEnabled()` default false). No constraints (network/battery), not relevance-aware.
- `notifications/NotificationService.kt`: one channel `pass_updates` (IMPORTANCE_HIGH), posts `changeMessage` per changed field with a random id, no tap action/deep link, no grouping.

### 1.5 System integration **[V]**
- Quick Settings tile (`quick_settings/WalletTileService.kt`, opens app, unlock-and-run when locked).
- Pinned home-screen shortcuts per pass (`shortcut/ShortcutService.kt`).
- Calendar: `ACTION_EDIT` insert intent from first relevant date (`ui/components/CalendarButton.kt`); maps: `geo:` intent for the first location (`LocationButton.kt`).
- **Gadgetbridge**: `contentprovider/CatimaContentProvider.kt` exposes passes through the Catima ContentProvider schema (cards/groups/card_groups), protected by a custom *dangerous* permission, with `notifyChange` on DB changes. This is the only "watch" support.
- No App Widgets / Glance (a Glance widget PR existed — `pr/712` "PassCardGlance", Aug 2026 — not merged), no Wear OS module, no Live Updates, no geofencing/alarms, no NFC code.
- Localization: 25 app locales (`res/values-*`), per-app language via `generateLocaleConfig = true`; pass-level localization (`model/Localization.kt`, `parsing/LocalizationParser.kt`) incl. localized images/org name/logoText.
- Semantics history: semantics-based auto-archive (#804) and calendar entries (#805) were merged and then **reverted** with "Stop storing semantic tags" (commit `c6ebd95`, 2026-11-08). Reason not visible locally. **[V]** Worth asking upstream before re-adding, to stay mergeable.
- Open upstream feature requests that match this research (from https://github.com/SeineEloquenz/fosswallet/issues): #505 notifications for passes, #434 widget, #732 suppress NFC while barcode shown, #241/#599 better organisation, #405 export created passes, #604 export, #619 OLED dark, #746 barcode size, #820 date format. **[V]**

---

## 2. Has / Partial / Missing vs. the Apple pass spec (incl. iOS 18 → 27)

Spec sources: Apple `Pass` reference and articles (URLs in §8); key list cross-checked against `passkit-generator` 3.7.1 type definitions (npm tarball, `lib/types/schemas/*.d.ts`).

### 2.1 Top-level keys

| Key / feature | Status | Evidence / note |
|---|---|---|
| `description`, `formatVersion`, `organizationName`, `serialNumber` | HAS | `parsing/PassParser.kt` (rejects pass if missing) |
| `passTypeIdentifier` | PARTIAL | Stored for updates, but **pass id = `Hash.sha256(passJson.toString())`** (`PassParser.parse`) — Apple identity is type+serial; reissued pass (new content) ⇒ duplicate instead of replace |
| `teamIdentifier` | MISSING | not parsed (only needed for signature check / display) |
| `appLaunchURL`, `associatedStoreIdentifiers`, `auxiliaryStoreIdentifiers` | MISSING | iOS App Store IDs; could map to "open web/Play search" — low value |
| `userInfo` | MISSING | opaque, fine to ignore |
| `expirationDate` | HAS | auto-archive `persistence/pass/AutoArchiver.kt` |
| `voided` | HAS | dimmed + archived when it flips |
| `relevantDate` (deprecated) / `relevantDates[]` (`date` or `startDate`/`endDate`) | PARTIAL | parsed (`PassRelevantDate`), used for sort/calendar button only; **no time-based notification / surfacing** |
| `locations[]` (lat, lon, altitude, relevantText), `maxDistance` | PARTIAL | parsed; only first location → "open in maps"; no geofence/nearby surfacing |
| `beacons[]` | PARTIAL | parsed, unused |
| `barcode` / `barcodes[]` (format, message, messageEncoding, altText) | HAS | all Apple formats incl. iOS 27 additions + extra ZXing formats |
| `nfc` (`message`, `encryptionPublicKey`, `requiresAuthentication`) | MISSING | see §5 idea "NFC VAS (experimental)" |
| `semantics` (pass-level, ~110 tags) | MISSING | removed upstream Nov 2026 |
| `preferredStyleSchemes` (`posterEventTicket`, `eventTicket`, `semanticBoardingPass`, `boardingPass`) | MISSING | poster/semantic passes fall back to legacy fields — acceptable fallback but loses design and live features |
| Style `boardingPass` (+`transitType`), `coupon`, `eventTicket`, `generic`, `storeCard` | HAS | `model/PassType.kt`, `TransitType.kt` |
| Style `posterGeneric` (iOS/watchOS 27) | **MISSING – bug risk** | type detection falls to `Generic`, then `optJSONObject("generic")` → if issuer ships only `posterGeneric`, **no fields render** [V code path; Apple recommends shipping both] |
| `footerFields` (posterGeneric, iOS 27) | MISSING | |
| `featuredActions[]` (iOS 27; types `viewSchedule`, `watchTrailer`, `listenToMusic`, `call`, `place`, `addToBalance`, `order`, `shop`, `membershipBenefits`, `bookAppointment`, `bookCar`, `bookFlight`, `bookStay`, `viewOffersRewards`) | MISSING | easy: render as 2 cards; `place` uses an Apple Maps place id (not resolvable on Android → fall back to nothing) [I] |
| `upcomingPassInformation[]` (iOS 26: name, identifier, dateInformation, semantics, URLs, images{headerImage, venueMap}, isActive, back/additionalInfoFields) | MISSING | season tickets / multi-event passes |
| `additionalInfoFields` | HAS | v0.52 |
| `backgroundColor`, `foregroundColor`, `labelColor` | HAS | rgb/rgba/hex; logo-derived fallback `parsing/ColorDeriving.kt` |
| `footerBackgroundColor`, `useAutomaticColors`, `suppressHeaderDarkening`, `stripColor` | MISSING | poster-only visual keys |
| `suppressStripShine` | MISSING | cosmetic (no shine drawn anyway) |
| `logoText`, `eventLogoText` | HAS | |
| `groupingIdentifier` | MISSING | app has manual groups + auto group on `.pkpasses` import; should auto-group by this key (event/boarding only) |
| `sharingProhibited`, `sharing{method,url,text}` | MISSING | app lets you share/export everything (`share/PassSharing.kt`); should at least warn / honour `PKPassSharingMethodURL` |
| `webServiceURL`, `authenticationToken` | HAS (pull) | see §1.4; no conditional GET, no log endpoint |
| 28 action URLs (`transferURL` … `transitProviderWebsiteURL`, `contactVenue*`) | HAS | `model/PassLink.kt` |
| `businessChatIdentifier` | MISSING | Apple Messages for Business only |
| Personalization (`personalization.json`, `personalizationLogo`, `requiredPersonalizationFields`) | MISSING | needs Apple Pay/NFC reward sign-up flow; realistic: show "issuer requests: name/email…" form and POST? No standard endpoint → skip [I] |
| Signature/manifest verification | MISSING | TODO in `PassLoader.kt` |

### 2.2 Field-level keys (`PassFieldContent`)

| Key | Status |
|---|---|
| key, label, value, attributedValue (HTML anchors) | HAS |
| changeMessage (`%@`) | HAS (notification on update; localized) |
| dateStyle, timeStyle, isRelative, ignoresTimeZone | HAS |
| currencyCode, numberStyle | HAS |
| textAlignment, dataDetectorTypes | HAS |
| row (event auxiliary rows 0/1) | HAS |
| semantics (per field) | MISSING |

### 2.3 Images

| Image | Status |
|---|---|
| icon, logo, strip, thumbnail, footer, background (+ `@2x/@3x`, `xx.lproj/`) | HAS (`model/PassImages.kt`, `PassLoader.IMAGE_REGEX`) |
| `artwork` (poster event / poster generic), `venueMap` | MISSING — names per Spatie laravel-mobile-pass docs [I: not confirmed on an Apple page] |
| `personalizationLogo` | MISSING |
| Remote images in `upcomingPassInformation.images.*.URLs[{URL,SHA256,scale}]` | MISSING (must verify SHA256) |

### 2.4 `.pkpasses` bundle
HAS import (zip of `*.pkpass`, invalid members skipped) and export. Apple's bundle is a plain zip of pkpass files with MIME `application/vnd.apple.pkpasses` — matches. **[V]**

### 2.5 Web service protocol (Apple "Distributing and updating a pass")
| Endpoint | Status |
|---|---|
| Register device / Unregister | HAS (fake push token = per-pass UUID) |
| Get latest pass (`If-Modified-Since`) | PARTIAL (no conditional header → issuers can't 304) |
| Get serial numbers updated since (`passesUpdatedSince`) | MISSING (only useful after a push) |
| Log (`POST /v1/log`) | MISSING (could send parse errors — privacy-sensitive; make opt-in) |
| Push (APNs) | IMPOSSIBLE on Android. Proprietary Android push gateways exist (e.g. Passworks `POST https://wallet.passworks.io/v1/pushUpdate`, header `X-Pass-Client`) but need issuer integration — not realistic. Use smart polling instead. |

---

## 3. Competitor feature matrix

| Capability | Apple Wallet (iOS 26/27) | Google Wallet | Samsung Wallet | KDE Itinerary | PassWallet | Pass2U | WalletPasses | Catima | fWallet | PassAndroid | **FossWallet 0.52** |
|---|---|---|---|---|---|---|---|---|---|---|---|
| .pkpass import | native | yes (converts) | ? | yes | yes | yes | yes | no | yes | yes | yes |
| pkpass updates (webService) | push | ? (not documented) | ? | ? | yes | ? | claims push (GCM era, broken per SO) | – | ? | no | pull |
| Poster event tickets | yes (iOS 18+) | – | – | **yes (2026)** | ? | ? | ? | – | no | no | no |
| Semantic boarding pass / live flight | yes: Live Activity, share flight, Maps, Find My bags, gate/delay from live data | Live Update (Android 16+), boarding-time-change notifs, persistent QR notif, Google Flights link | flight details from messages/PDFs in Now Bar/Now Brief | realtime for trains/buses; journey view | ? | ? | ? | – | – | – | no |
| Relevance notifications (time/location) | lock-screen suggestions | "Nearby passes" notifications; Maps infers store locations (I/O 2026) | ? | delay notifications | location-based (claimed) | ? | ? | – | – | – | **no** (#505) |
| Photo/any-barcode → pass | – | "Everything else"/Photo pass with AI category detection | ? | – | – | yes (scan barcode → pass) | – | yes (core) | – | – | yes (no OCR) |
| Email/PDF extraction | Mail + Siri suggestions | Gmail auto-add, Auto-linked passes | messages/PDF | **yes, on-device, many extractors** | – | – | – | – | – | – | barcode only |
| Trip grouping / transfers | – | redesign prioritises time-sensitive items | – | **yes, trips + transfers + maps** | – | – | – | groups | – | – | manual groups/tags |
| Widgets | lock-screen Live Activity | – | – | – | ? | ? | – | list widget | – | – | **no** (#434) |
| Watch | Apple Watch | Wear OS | Galaxy Watch | – | – | Wear OS app | – | Wear OS + Gadgetbridge | – | – | Gadgetbridge only |
| NFC passes | VAS | Smart Tap | ? | – | name says "+NFC" | – | – | – | – | – | no |
| FOSS / no tracking | – | – | – | yes | – | – | – | yes | yes (EUPL) | yes | yes (GPL-3) |
| Maintained (latest) | – | – | – | 2026 | 2.01.33 (APKMirror) | ? | ? | 2.46.1, 2026-11-28 | 1.2.0, 2024-07-17 | 3.7.3, 2023-05-19 | 0.52.0 |

"?" = not established in sources I could read. Details & what to steal:

- **Apple Wallet** — semantic boarding pass: flight tracking keyed on `airlineCode`+`flightNumber`+`originalDepartureDate`; boarding time recomputed as (originalBoarding − originalDeparture) applied to live departure; badges from SSRs/fare class/status; airline-services page from URLs; Live Activity shareable via Messages; Maps + Find My integration. Poster event tickets with event guide (venue map, doors-open times, up to 4 quick actions), multi-day `relevantDates`, upcoming events (iOS 26). iOS 27: `posterGeneric`, `featuredActions`, new barcodes. **Steal:** boarding-time recomputation rule, badges, event guide page, upcoming-events list, "share live flight" (as a plain text/geo link).
- **Google Wallet** — Live Update for current flight on Android 16+ (status-bar chip with ETA + airline, progress bar on AOD/lock screen) since Apr 2026; persistent QR notification near boarding; nearby-pass notifications; Photo/"Everything else" passes with AI category detection (14 US categories, attached photo, "created by device owner" disclaimer); I/O 2026: time-prioritised home, searchable "View more" hub, auto-linked passes, loyalty enrolment prompts. pkpass import exists since 2024 but update/fidelity behaviour isn't documented. **Steal:** time-prioritised home ("Now" section), Live Update when boarding/at airport, persistent "boarding pass" notification, photo-pass with category templates.
- **Samsung Wallet** — shows flight details from messages and PDFs in Now Bar/Now Brief; One UI 8+ integrates Android 16 Live Updates into Now Bar (initially only a few allow-listed apps → a third-party app may not appear there [I]). **Steal:** extraction from PDFs/messages; Live Update compatibility testing on One UI.
- **KDE Itinerary** — the closest FOSS benchmark: on-device extraction from many input formats (PDF/email/pkpass/UIC barcodes), dozens of provider extractors, trips + transfers (incl. between multi-day events), journey map, indoor station maps (OSM), realtime for trains/buses, now renders poster event tickets and the 4 new barcodes. **Steal:** trip grouping + transfer planning, KItinerary's knowledge DB approach (airports/stations/tz offline), extractor architecture (could even reuse extractor JS scripts for data — LGPL-compatible with GPL-3 [I]).
- **PassWallet** (now published under Passcreator / fobi.ai per APKMirror listings) — popular closed-source pkpass viewer, "Passbook + NFC" branding. **Steal:** nothing specific verified.
- **Pass2U** — freemium; scan barcode/URL → pass; Wear OS companion app exists (APKMirror "Pass2U Wallet – Add store card (Wear OS)"). **Steal:** Wear OS barcode display.
- **WalletPasses** (walletpasses.io) — claimed Android push via its own gateway (GCM-era; reported non-working). Confirms push is not realistic without issuers.
- **Catima** — loyalty-card benchmark: import from Catima/FidMe/Loyalty Card Keychain/Voucher Vault, Wear OS sync, Gadgetbridge, list widget, backup/transfer. **Steal:** importers from those formats, list widget, Wear OS sync, full backup/restore (FossWallet has `allowBackup` with empty rules).
- **fWallet** (Flutter, EUPL) and **PassAndroid** (last release 2023) — mostly stagnant; nothing to steal beyond what FossWallet has.

---

## 4. "Native & optimized" Android checklist (late 2026) vs. FossWallet

| Item | State in FossWallet | Evidence | Recommendation |
|---|---|---|---|
| R8 shrinking | ON (`isMinifyEnabled`, `isShrinkResources`) | `app/build.gradle.kts` | keep; AGP ≥9 makes *optimized resource shrinking* default when resource shrinking is on (Android Dev Blog Sep 2025) |
| R8 full mode | default since AGP 8 (no override in `gradle.properties`) [V no override] | | keep |
| Obfuscation | **disabled** (`-dontobfuscate` in `proguard-rules.pro`) | | enabling renaming shrinks dex further (names are a large share of a 6 MB dex) [I]; keep mapping files for stack traces; F-Droid reproducibility unaffected |
| Baseline Profile | **only library profiles**: `assets/dexopt/baseline.prof` in the F-Droid APK decompresses to 48.8 KB with **0** `nz/eloque` entries; no `baseline-prof.txt` in `src/` | measured with `/tmp/scripts/dexpkgs.py` on `nz.eloque.foss_wallet_122.apk` | add `:baselineprofile` module (Macrobenchmark + BaselineProfileRule) covering cold start → wallet list → open pass → fullscreen barcode; also generate a **Startup Profile** for dex layout. F-Droid installs still benefit via ProfileInstaller (already present: `META-INF/androidx.profileinstaller_profileinstaller.version`) |
| APK size | universal APK **14.35 MB**: dex 6.0 MB (6,223 classes, 392 app), natives 6.7 MB across x86/x86_64/arm64/armv7 (zxing-cpp, CameraX `image_processing_util_jni`/`surface_util_jni`, `androidx.graphics.path`), resources.arsc 0.8 MB | measured | ABI splits / per-ABI F-Droid builds (≈ −5 MB per device) [I]; drop x86/x86_64 from releases; consider using zxing-cpp's writer to drop ZXing-Java [I: check zxing-cpp Android writer API]; drop AppCompat + MDC (only used by `ScanActivity : AppCompatActivity` and `Theme.MaterialComponents.DayNight.DarkActionBar`) |
| Splash / window theme | legacy MDC DarkActionBar theme with purple `statusBarColor`; no `core-splashscreen` | `res/values/themes.xml` | platform `Theme.Material.*.NoActionBar` or `Theme.SplashScreen` + `installSplashScreen()` to avoid wrong-colour first frame [I] |
| Edge-to-edge | `enableEdgeToEdge()` | `MainActivity.kt` | targetSdk 37 enforces it anyway; audit ScanActivity insets (open PR "Gesture Bar background fixed") |
| Predictive back | `enableOnBackInvokedCallback="true"`, Nav3 `predictivePopTransitionSpec` | manifest, `ui/WalletApp.kt` | add predictive-back preview for fullscreen barcode / sheets |
| Material 3 Expressive | M3 1.5.0-**rc01** (1.5.0 stable 2026-12-02 with expressive components), dynamic colour on 31+, no expressive theme/motion | `libs.versions.toml`, `ui/theme/Theme.kt` | move to stable 1.5.0, `MaterialExpressiveTheme`, floating toolbar for pass actions, button groups for filters, wavy progress for updates |
| Large screens | no WindowSizeClass/adaptive layout | grep | **Android 17 + targetSdk 37 ignores orientation/resizability opt-outs on ≥600 dp** → list-detail (`NavigableListDetailPaneScaffold`/Nav3 scenes) |
| Config changes | API 37: activities no longer recreated for keyboard/nav/touch/colour-mode changes | Android 17 blog | test ScanActivity/camera |
| Compose perf | `LazyColumn` with `key`, no `contentType`; whole-table `SELECT * FROM pass` flow re-emits all passes on any change; field lists deserialized per row | `WalletView.kt`, `PassDao.kt` | add `contentType`, project list rows to a slim DTO (id, colors, header/primary only), paginate/archive split, measure with Macrobenchmark + JankStats [I] |
| Background work | one periodic WorkManager job **per pass**, no constraints | `UpdateScheduler.kt` | single coordinator worker; `NetworkType.CONNECTED`; relevance-aware cadence (e.g. every 15 min in the 6 h before a relevantDate, daily otherwise); expedited one-shot on app open |
| Notifications | one HIGH channel, random ids | `NotificationService.kt` | channels per purpose (updates / upcoming / boarding), deep-link `PendingIntent`, group per pass |
| **Live Updates (Android 16+)** | none | | post a `ProgressStyle` promoted ongoing notification **only** when "at airport / boarding started / event about to start" (Google's policy says flights qualify then, not hours ahead); needs `POST_PROMOTED_NOTIFICATIONS`, `setRequestPromotedOngoing`, ongoing, contentTitle, no custom views, not colorized; chip text via `setShortCriticalText` (gate "B12" / "BRD 14:35"); check `canPostPromotedNotifications` |
| App Widgets (Glance) | none (unmerged PR) | | Glance: "Next pass" widget (barcode on tap), pinned-pass widget; `widgetCategory` keyguard for lock-screen hubs (tablets 15 QPR1, Pixel phones 16 QPR2) [I for exact opt-in] |
| QS tile | yes | `WalletTileService.kt` | make it open the *most relevant* pass directly |
| Wear OS | none (Gadgetbridge only) | | Wear OS 7: Wear Widgets (Glance + RemoteCompose) replace full tiles; Tiles still supported (Tiles 1.6/ProtoLayout 1.4 stable); Live Updates bridge phone→watch on supporting OEMs. Minimal companion: Data Layer sync of barcode + 3 fields, Wear Widget "next pass" |
| Wallet role / HCE | none | | `ROLE_WALLET` (Android 15+) is tied to **payment-category** HCE services — not appropriate for a pass app. For #732 ("suppress NFC while barcode shown"): `NfcAdapter.enableReaderMode()` in the barcode screen disables card emulation while foreground [I: from NfcAdapter docs], or `CardEmulation.setPreferredService` with an own CATEGORY_OTHER service |
| Credential Manager | n/a | | Digital-credentials *holder* registry exists (mdoc IDs); out of scope for passes |
| Backup | `allowBackup=true`, empty rules | `res/xml/*` | explicit rules (include DB + files, exclude caches); plus user-facing encrypted export (zip of originals + JSON metadata/tags/groups/attachments) |
| Network security | trusts **user CAs** | `network_security_config.xml` | ok for corporate issuers; Android 17 enables Certificate Transparency by default for targetSdk 37 — test self-hosted issuers [I] |
| Privacy | no trackers, WebView spoofs iOS UA | | keep; make flight-data lookups opt-in and per-provider |

---

## 5. Unique ideas (realistic, with legal/API limits)

### 5.1 Offline flight enrichment for BCBP and boarding passes (high value, low risk)
- Bundle an airport DB: **airportsdata** (MIT, 28,417 airports, 7,958 IATA, IANA `tz`, lat/lon, city; latest 2026-11-26) → convert to a ~0.5–1 MB SQLite/FlatBuffer asset [I size]. Gives airport names, city, **correct departure time zone** (fixes BCBP floating date), map pin, distance/great-circle duration estimate.
- Airline names/logos: OpenFlights airlines (ODbL — share-alike for the DB, fine in a GPL app if attributed [I]) or Wikidata (CC0).
- BCBP: split **multi-leg** BCBP into one pass per leg, grouped; decode Julian date with year inference (nearest future date), localize labels, compute "check-in sequence", SSR-like flags. Use BCBP conditional fields (e.g. document verification, selectee indicator) as badges [I: depends on BCBPParser exposure].
- Synthesize Apple-style **semantics** internally (airlineCode, flightNumber, departure/destination codes/time zones/names) so imported real pkpass semantics and BCBP-derived passes share one model.

### 5.2 Live flight status (opt-in, user-supplied keys)
No free, redistributable, global gate/delay source exists. Options:
- **FlightAware AeroAPI Personal**: no monthly minimum, ≈$5/mo free usage ($10 for ADS-B feeders), 10 result sets/min; personal licence → **user brings own key** (don't ship a shared key) [V pricing per Geekflare 2026 summary; licence terms per FlightAware Personal licence PDF, not read in full].
- **AeroDataBox** (RapidAPI/API.Market): 600 free units/mo, paid from ~$5/mo; schedules/status + alert webhooks. User key.
- **Aviationstack**: 100 req/mo free.
- **OpenSky Network**: free (400 credits/day anon, 4,000 registered) but **positions only** — good for "plane is airborne/landed" + map, no gates.
- **Airport open data**: e.g. Hong Kong (Airport Authority HK on DATA.GOV.HK) — JSON with **terminal, check-in aisle, gate, status** for departures and baggage belt/stand for arrivals; officially "historical, up to previous day", free for commercial and non-commercial re-use under DATA.GOV.HK terms. The live endpoint the airport website uses is not an official licensed API [I] → treat as best-effort plug-in. Other airports with official APIs (e.g. Schiphol) need individual keys [I].
- Architecture: `FlightStatusProvider` plugin interface, per-provider opt-in, rate-limit-aware scheduler that polls only in the window T−24h…T+arrival; diff into a local "live" overlay (don't mutate the signed pass); fire **gate-change / delay** notifications; compute boarding time like Apple (offset preserved).

### 5.3 Relevance engine (fixes #505; nobody FOSS does it well)
- Time: `relevantDates`, semantics event/boarding dates, expiration → exact alarms are not needed; use `WorkManager` + one inexact alarm window [I]; notify "Your pass for X starts in 2 h" with direct barcode action.
- Location: `locations` + `maxDistance` via **geofencing without Play Services** is hard; options: platform `LocationManager.addProximityAlert` (deprecated-ish, battery heavy) or only check on app open/widget refresh. Be honest: true background geofencing in a de-Googled app is limited [I].
- Surfaces: "Now" section at top of wallet, Glance widget, QS tile target, Live Update at boarding, lock-screen (show-when-locked already exists).

### 5.4 Trip timeline (KDE-Itinerary-lite)
- Auto-group by `groupingIdentifier`, PNR (BCBP/semantics `confirmationNumber`), and date proximity; show a timeline with **transfer/layover times** computed from tz-correct times + airport min-connection heuristics; warn on tight connections [I heuristics]. Include hotel/event passes in the same trip.

### 5.5 Import from anything
- PDF/photo: already decodes barcodes; add **on-device OCR** to prefill fields (ML Kit is proprietary/GMS — for FOSS use Tesseract (heavy, ~10–20 MB per language) or Android's built-in TextClassifier only for detected text [I]); detect BCBP/UIC/VDV/Aztec rail tickets and route to typed builders.
- Email: Android has no mail API; options are share-sheet `.eml`/text, or IMAP/JMAP pull (privacy-heavy). Realistic: accept shared `.eml`/HTML, extract pkpass attachments + schema.org `FlightReservation`/`EventReservation` JSON-LD (what Gmail/KItinerary use) [I].
- Importers: Catima CSV/zip, Google Wallet takeout? (no pass export exists [I]), espass (declared but unsupported).

### 5.6 Export / interop
- **Export created passes as unsigned `.pkpass`** (#405) — FossWallet/other Android wallets accept unsigned; Apple Wallet won't (needs Apple signing cert).
- **"Add to Google Wallet" via user's own issuer account**: Google Wallet API demo mode lets the issuer's *test users* (admins/devs are test users by default) save passes, marked "[TEST ONLY]" until publishing access is approved (needs business profile + brand review). So a personal bridge works only with that banner and a service-account key — which must not live in the app; requires a tiny user-hosted signer (e.g. Cloudflare Worker) [I architecture]. Niche; low priority.
- Calendar: write events with proper tz, update them on pass change (needs `WRITE_CALENDAR` — or keep intent-based) [I].

### 5.7 NFC passes (experimental, research only)
- Apple VAS is reverse-engineered (kormax/apple-vas): SELECT `OSE.VAS.01`, GET DATA; device returns an ECDH-ephemeral-key + AES-GCM-encrypted payload (with timestamp) decryptable by the reader's private key. A pkpass with `nfc` carries the reader's `encryptionPublicKey` and the `message`, so **in principle** an Android HCE service (CATEGORY_OTHER AID) could answer VAS terminals, and Android 15 polling-loop filters could detect the ECP/VASUP-A frame. Risks: undocumented protocol, terminals may require ECP/device checks, Apple trademark in the response tag, issuers' terms; only passes issued with Apple NFC entitlement contain `nfc`. Mark as **lab feature behind a flag** [I feasibility].
- Google Smart Tap requires Google-certified flows — not reproducible.

### 5.8 Integrity & safety
- Verify pkpass signature + manifest SHA-1s (Apple WWDR chain) and show "Signed by <teamIdentifier>/<organization>" vs "unsigned/modified" badge — helps against phishing passes [I lib: BouncyCastle `bcpkix` adds size; or minimal CMS parser].
- Honour `sharingProhibited` (warn before share), strip auth token when exporting? (Apple keeps it in pass.json — exporting leaks update credentials [I]) → offer "export without update credentials".

---

## 6. Ranked feature ideas (user value ÷ effort)

| # | Feature | Value | Effort | Notes |
|---|---|---|---|---|
| 1 | Correct pass identity (type+serial) + replace-on-reimport; render `posterGeneric`/`footerFields`; parse `groupingIdentifier`, `sharingProhibited` | High | S | bug-class fixes, spec compliance |
| 2 | Relevance notifications + "Now" section (time-based first) | High | S–M | #505; uses existing relevantDates |
| 3 | Glance widgets ("next pass" + pinned pass) + smarter QS tile | High | M | #434 |
| 4 | Offline airport/airline DB + BCBP multi-leg, tz-correct, localized | High | M | airportsdata (MIT) |
| 5 | Semantics model (pass + field) driving calendar, auto-archive, boarding-pass UI, badges | High | M | coordinate with upstream revert |
| 6 | Smart update scheduler (single worker, conditional GET, relevance-aware cadence) | Med–High | S | battery + issuer load |
| 7 | Live Update at airport/boarding/event start (Android 16+) with gate/boarding chip | High (for flyers) | M | policy-compliant timing |
| 8 | Poster event ticket + upcoming events + event guide rendering | Med | M | KDE already does poster |
| 9 | Trip timeline with transfer times | Med–High | L | |
| 10 | Opt-in live flight status plug-ins (AeroAPI/AeroDataBox user keys, airport open data) with gate-change alerts | High (flyers) | L | legal: user keys only |
| – | Also: export created passes (#405), full backup/restore, NFC suppression on barcode screen (#732), featuredActions, signature badge, Wear OS companion, OCR prefill, Catima importers | | | |

## 7. Top native/perf improvements (ranked)
1. App-specific **Baseline + Startup Profile** module (currently 0 app methods in shipped profile).
2. **ABI splits** + drop x86 builds; remove AppCompat/MDC theme dependency; enable obfuscation (remove `-dontobfuscate`, keep mapping).
3. Wallet list data path: slim projection + `contentType` + stable models; measure with Macrobenchmark/JankStats.
4. Single relevance-aware update worker with network constraint and conditional GET.
5. Adaptive list-detail for ≥600 dp (mandatory behaviour under targetSdk 37/Android 17).
6. M3 1.5.0 stable + Expressive theme/motion; Splash API.
7. Notification channels + Live Updates + Glance + Wear Widgets.

---

## 8. Sources

Code (local, verified): `/home/claude/seineeloquenz/fosswallet` @ `f41887e`; F-Droid APK https://f-droid.org/repo/nz.eloque.foss_wallet_122.apk (measured; script `/tmp/scripts/dexpkgs.py`); passkit-generator 3.7.1 https://registry.npmjs.org/passkit-generator/-/passkit-generator-3.7.1.tgz.

Apple:
- Pass reference: https://developer.apple.com/documentation/walletpasses/pass
- Defining the metadata (featured actions list, semantic layouts): https://developer.apple.com/documentation/walletpasses/defining-the-metadata-of-your-wallet-pass
- Poster Generic (iOS 27): https://developer.apple.com/documentation/walletpasses/creating-a-poster-generic-pass
- Poster event pass: https://developer.apple.com/documentation/walletpasses/creating-an-event-pass-using-semantic-tags
- Semantic boarding pass: https://developer.apple.com/tutorials/data/documentation/walletpasses/creating-an-airline-boarding-pass-using-semantic-tags.md
- WWDC25 "What's new in Wallet": https://developer.apple.com/videos/play/wwdc2025/202/
- WWDC26 session 209: https://developer.apple.com/videos/play/wwdc2026/209/
- Image names (artwork, venueMap) — third-party: https://spatie.be/docs/laravel-mobile-pass/v1/basic-usage/adding-images

Google / Android:
- Google Wallet flight Live Updates: https://9to5google.com/2026/04/21/google-wallet-live-updates-flight/
- Google Wallet I/O 2026: https://androidauthority.com/google-wallet-updates-google-io-2026-3670076/
- Google Wallet pkpass import: https://9to5google.com/2024/04/04/google-wallet-apple-wallet-pass-files-how/
- "Everything else": https://9to5google.com/2024/08/03/google-wallet-digital-pass-everything-else-rollout/ , https://support.google.com/wallet/answer/14188766?hl=en
- Google Wallet demo mode: https://developers.googleblog.com/enable-fast-pass-development-with-google-wallet-demo-mode/
- Live Updates: https://developer.android.com/develop/ui/views/notifications/live-update
- Android 17: https://android-developers.googleblog.com/2026/06/Android-17.html
- HCE / observe mode / wallet role: https://developer.android.com/develop/connectivity/nfc/hce
- NfcAdapter (reader mode): https://developer.android.com/reference/android/nfc/NfcAdapter
- Wear OS 7: https://android-developers.googleblog.com/2026/05/whats-new-wear-os-7.html
- Lock-screen widgets on phones: https://www.androidauthority.com/lock-screen-widgets-on-phones-android-16-qpr2-3589668/ , https://android-developers.googleblog.com/2025/03/widgets-on-lock-screen-faq.html
- Optimized resource shrinking: https://android-developers.googleblog.com/2025/09/improve-app-performance-with-optimized-resource-shrinking.html
- Baseline profiles: https://developer.android.com/topic/performance/baselineprofiles/overview
- Material 3 1.5.0 stable: https://www.androidheadlines.com/2026/12/compose-material-3-expressive-stable-material-2-deprecated.html
- Digital credential holder: https://developer.android.com/identity/digital-credentials/credential-holder

Samsung: https://www.sammobile.com/news/google-wallet-live-flight-tracking-samung-now-bar/

Competitors:
- KDE Itinerary: https://apps.kde.org/itinerary , https://planet.kde.org/volker-krause-2026-08-01-june-july-in-kde-itinerary/
- Catima: https://f-droid.org/en/packages/me.hackerchick.catima/
- fWallet: https://f-droid.org/en/packages/business.braid.f_wallet
- PassAndroid: https://f-droid.org/en/packages/org.ligi.passandroid/
- PassWallet: https://www.apkmirror.com/apk/fobi-ai-inc/passwallet-passbook-nfc , https://slashdot.org/software/p/PassWallet
- Pass2U: https://alternativeto.net/software/pass2u-wallet/about , https://www.apkmirror.com/apk/micromacro-mobile-incorporated/pass2u-wallet-digitize-cards-wear-os/
- WalletPasses push: https://kiwix.lema.org/stackoverflow.com_en_all_2023-11/questions/65111200/walletpasses-push-updates
- Passworks Android push API: https://www.github.com/passworks/android-wallet-api
- FossWallet issues: https://github.com/SeineEloquenz/fosswallet/issues

Data / APIs:
- airportsdata (MIT): https://pypi.org/project/airportsdata/
- Flight API comparison 2026: https://geekflare.com/guides/flight-data-api/
- FlightAware AeroAPI: https://flightaware.com/commercial/aeroapi/ (Personal licence PDF: https://www.flightaware.com/commercial/aeroapi/AeroAPI_Personal_License_Jul2026_v2.pdf — not read)
- airport open data: https://data.gov.hk/en-data/dataset/aahk-team1-flight-info , spec https://www.hongkongairport.com/iwov-resources/misc/opendata/Flight_Information_DataSpec_en.pdf
- Apple VAS reverse-engineering: https://github.com/kormax/apple-vas
- NFC passes overview: https://www.passcreator.com/en/blog/what-you-need-to-know-about-nfc-passes-in-apple-and-google-wallet
