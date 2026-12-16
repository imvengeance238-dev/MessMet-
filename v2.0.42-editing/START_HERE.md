# MessMate AI v2.0.42 — গুছানো Editing Pack

এই প্যাকটি exact Git tag **`v2.0.42`**, commit **`159d76a76f8c5453ac2ddf76247262fced2ecfc8`** থেকে তৈরি। এতে `versionCode = 44` ও `versionName = "2.0.42"`-এর **সব 87টি tracked file** আছে। মূল branch-এর কোনো tracked source file পরিবর্তন করা হয়নি।

## কোথায় কী আছে

```text
v2.0.42-editing/
├── START_HERE.md                         ← এই বাংলা নির্দেশিকা
├── MessMate-v2.0.42/                     ← exact, buildable 87-file source; এখানে সরাসরি edit করুন
├── bundles/                              ← 11টি grouped text bundle (85টি text file, প্রতিটি একবার)
├── FILE_INDEX.md                         ← প্রতিটি ফাইলের কাজ ও bundle location
├── FILE_INDEX.csv                        ← Excel/Sheets-friendly inventory + SHA-256
├── SYMBOL_INDEX.md                       ← composable/function/class-এর file ও line number
├── SOURCE_INFO.json                      ← machine-readable version, commit ও bundle map
├── SHA256SUMS.txt                        ← 87টি original source file-এর checksum
└── dist/
    ├── MessMate-v2.0.42-source-only.zip  ← clean source import/build-এর জন্য
    ├── MessMate-v2.0.42-editing-pack.zip ← source + bundles + সব index/guide
    └── SHA256SUMS.txt                    ← দুই ZIP-এর checksum
```

## সবচেয়ে সহজ কাজের নিয়ম

1. **সরাসরি কোড এডিট করতে:** শুধু `MessMate-v2.0.42/` folder ব্যবহার করুন। এর মধ্যে guide/bundle/checksum রাখা হয়নি, তাই এটি clean Android/Flutter repository source।
2. **ফাইল খুঁজতে:** আগে `FILE_INDEX.md` দেখুন; নির্দিষ্ট screen/function চিনতে `SYMBOL_INDEX.md` ব্যবহার করুন।
3. **AI-কে ছোট অংশ দিয়ে কাজ করাতে:** `bundles/` থেকে প্রয়োজনীয় `.txt` দিন। প্রতিটি code block-এর exact repository path লেখা আছে।
4. **একাধিক সম্পর্কিত ফাইল লাগলে:** screen-এর পাশাপাশি নিচের cross-file তালিকা থেকে ViewModel/repository/model-ও দিন।
5. **Build করতে:** JDK 17 ও Android SDK 35 সহ source folder-এ `./gradlew testDebugUnitTest assembleDebug assembleRelease` চালান। Windows-এ `gradlew.bat` ব্যবহার করুন।

## কোন কাজে কোন ফাইল

| যা বদলাতে চান | প্রধান ফাইল | প্রয়োজনে সঙ্গে রাখুন |
|---|---|---|
| Version / release identity | `app/build.gradle.kts`, `RELEASE_NOTES.txt` | `.github/workflows/release-apk.yml` |
| Home Hero, cutoff pill, bazar duty | `ui/screens/DashboardScreen.kt` | `FeatureViewModels.kt`, `MessagingAndLogsRepository.kt`, `GlassComponents.kt` |
| Meal attendance, guest meal, meal-off | `ui/screens/AttendanceScreen.kt` | `FeatureViewModels.kt`, `OperationsRepository.kt`, `DomainModels.kt` |
| Bazar / market / other expense | `ui/screens/MarketAndExpensesScreens.kt` | `FeatureViewModels.kt`, `OperationsRepository.kt` |
| Payment, bill, month close/reopen | `ui/screens/PaymentsAndBillsScreens.kt` | `AccountingEngine.kt`, `FeatureViewModels.kt`, `OperationsRepository.kt` |
| Member list/details/role | `ui/screens/MembersScreens.kt` | `FeatureViewModels.kt`, `RoleManager.kt`, `MessRepository.kt` |
| Private messages / Notification Center / Reports / Settings | `ui/screens/ReportsMessagesAiSettingsScreens.kt` | `FeatureViewModels.kt`, `MessagingAndLogsRepository.kt`, `MainViewModel.kt` |
| Bangla AI chat, tools, AI history | `ReportsMessagesAiSettingsScreens.kt`, `BanglaAiClient.kt` | `FeatureViewModels.kt`, `Daos.kt`, `Entities.kt`, `AppModules.kt` |
| Liquid Glass card, capsule, modal, buttons | `ui/components/GlassComponents.kt` | `Theme.kt`, যে screen থেকে component call হচ্ছে |
| Tabs, routes, top/bottom navigation | `ui/navigation/MessMateNavHost.kt` | Screen signatures, `MainViewModel.kt`, `MainActivity.kt` |
| Bangla/English common text ও colors | `ui/theme/AppStrings.kt`, `Theme.kt`, `res/values/*` | অনেক label সরাসরি screen-এও আছে—symbol/text search করুন |
| Local Room data / migration | `data/local/entity/Entities.kt`, `dao/Daos.kt`, `MessMateDatabase.kt` | `AppModules.kt`-এ migration; repository ও ViewModel |
| Offline/background/realtime sync | `data/sync/*`, `MessRealtimeSyncManager.kt` | `SyncManager.kt`, `AndroidManifest.xml`, `NotificationHelper.kt` |
| In-app update | `data/update/AppUpdateManager.kt`, `AppUpdateWorker.kt` | `MainViewModel.kt`, `app/build.gradle.kts`, release workflow |
| Optional Flutter version | `flutter_app/**` | Kotlin release-এর notes-এ `(Kotlin Release)` থাকলে এটি build হয় না |

## গুরুত্বপূর্ণ cross-file সতর্কতা

- **`MessMateNavHost.kt` central wiring:** কোনো screen-এর required parameter বদলালে NavHost-এর call-ও বদলাতে হবে। নতুন optional parameter দিলে পুরোনো caller ভাঙে না।
- **Dashboard coupling:** `DashboardScreen.kt` ↔ `DashboardUiState` (`FeatureViewModels.kt`) এবং `LiquidGlassCard`-এর `elasticTouch` parameter (`GlassComponents.kt`) একসঙ্গে compatible রাখুন।
- **AI coupling:** `BanglaAiClient.kt`-এর DTO ↔ `BanglaAiUiState` / `AiChatBubble` (`FeatureViewModels.kt`) ↔ AI composable (`ReportsMessagesAiSettingsScreens.kt`) মিলিয়ে edit করুন। AI history schema বদলালে `AiChatDao`/`AiChat*Entity` ও Room migration দেখুন।
- **Room schema বদলালে:** `Entities.kt` ও `Daos.kt`-এর সঙ্গে `MessMateDatabase.kt`-এর version এবং `AppModules.kt`-এর migration দিন; নইলে data loss/crash হতে পারে।
- **Path ঠিক রাখুন:** package `com.messmate.ai` ও `=== FILE: ... ===`-এর path না বদলানোই নিরাপদ।
- **Code HTML-escape করবেন না:** Kotlin generic-এর `<` / `>` এবং XML-এর quotation যেন `&lt;`, `&gt;`, `&quot;` হয়ে না যায়।
- **Duplicate import এড়িয়ে চলুন:** বিশেষ করে একাধিক AI-generated edit merge করার সময়।
- **Kotlin release marker রাখুন:** `RELEASE_NOTES.txt`-এর প্রথম লাইনে `(Kotlin Release)` না থাকলে release workflow Flutter branch নিতে পারে।
- **নতুন release দিলে:** আগের release-এর চেয়ে বড় unused `versionCode` ও সামঞ্জস্যপূর্ণ `versionName` দিন এবং release notes heading-ও মিলিয়ে দিন।
- **Binary text-edit করবেন না:** `gradle/wrapper/gradle-wrapper.jar` ও `signing/debug.jks`। `debug.jks` শুধু permanent development/fallback signing-এর; private production keystore বা password Git-এ দেবেন না।

## Text bundle format

সব bundle UTF-8 + LF এবং প্রতিটি text file হুবহু একবার রাখা হয়েছে:

```text
=== FILE: app/src/main/java/com/messmate/ai/...kt ===
<exact file content>
=== END FILE: app/src/main/java/com/messmate/ai/...kt ===
```

AI/agent-কে দিলে লিখুন: **“এই bundle-এর exact paths-এ প্রয়োজনীয় পরিবর্তন করো; file header/trailer code-এর মধ্যে রেখো না এবং অন্য ফাইল বদলিও না।”** UI/state সম্পর্কিত কাজ হলে উপরের cross-file তালিকা থেকে দ্বিতীয় bundle-ও সঙ্গে দিন।

## Bundle সূচি

| Bundle | Files | Bytes | বিষয় |
|---|---:|---:|---|
| `bundles/01_VERSION_MANIFEST_AND_APP_ENTRY.txt` | 5 | 14,176 | Version, manifest ও Android app entry |
| `bundles/02_AUTH_ONBOARDING_AND_PROFILE.txt` | 4 | 70,129 | Login, onboarding ও profile |
| `bundles/03_DASHBOARD_AND_ATTENDANCE.txt` | 2 | 80,201 | Home dashboard ও meal attendance |
| `bundles/04_MARKET_BILLS_AND_MEMBERS.txt` | 3 | 82,456 | Market, expenses, payments, bills ও members |
| `bundles/05_MESSAGES_AI_REPORTS_AND_SETTINGS.txt` | 2 | 179,126 | Messages, Bangla AI, reports, notifications ও settings |
| `bundles/06_GLASS_UI_NAVIGATION_AND_RESOURCES.txt` | 12 | 166,056 | Liquid Glass UI, navigation, theme ও Android resources |
| `bundles/07_VIEWMODELS_AND_DOMAIN.txt` | 7 | 128,249 | ViewModels, UI state, domain models ও accounting/role logic |
| `bundles/08_REPOSITORIES_SYNC_UPDATES_AND_UTIL.txt` | 15 | 149,195 | Repositories, Supabase, sync, notifications, updates ও utilities |
| `bundles/09_ROOM_DATABASE_DI_AND_TESTS.txt` | 9 | 52,741 | Room database, DataStore, Hilt DI ও unit tests |
| `bundles/10_BUILD_CI_AND_PROJECT_CONFIG.txt` | 17 | 53,240 | Gradle, CI/release workflows, project rules ও configuration |
| `bundles/11_FLUTTER_OPTIONAL.txt` | 9 | 155,477 | Optional Flutter implementation—Kotlin release build-এ ব্যবহৃত হয় না |

## Verified source ও release

- Source: `v2.0.42` / `159d76a76f8c5453ac2ddf76247262fced2ecfc8` (`44` / `2.0.42`)
- Passed Android CI: https://github.com/imvengeance238-dev/MessMet-/actions/runs/49237391934
- Signed release workflow: https://github.com/imvengeance238-dev/MessMet-/actions/runs/49238202396
- Latest GitHub Release: https://github.com/imvengeance238-dev/MessMet-/releases/tag/v2.0.42
- এই pack-এর **87/87 source file Git blob ID-এর সঙ্গে মিলানো**, **85/85 bundled text file byte-for-byte round-trip check**, এবং দুই ZIP-এর CRC/contents verify করা হয়েছে।
