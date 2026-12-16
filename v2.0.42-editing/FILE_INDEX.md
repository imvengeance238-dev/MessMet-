# v2.0.42 File Index

Exact tag: `v2.0.42` · Commit: `159d76a76f8c5453ac2ddf76247262fced2ecfc8` · **87 files (85 text + 2 binary)**

`MessMate-v2.0.42/` মূল buildable source। প্রতিটি text file ঠিক একটি bundle-এ আছে।

## 01_VERSION_MANIFEST_AND_APP_ENTRY.txt

Version, manifest ও Android app entry

| Path | Lines | Bytes | কোন কাজে এডিট করবেন |
|---|---:|---:|---|
| `app/build.gradle.kts` | 167 | 5656 | Android applicationId, SDK, versionCode/versionName, signing, dependencies ও build settings |
| `app/src/main/AndroidManifest.xml` | 76 | 3083 | Permissions, MainActivity, services, receivers, FileProvider ও app metadata |
| `app/src/main/java/com/messmate/ai/MainActivity.kt` | 102 | 3931 | App entry Activity, Compose content, refresh rate ও system-bar setup |
| `app/src/main/java/com/messmate/ai/MessMateApplication.kt` | 19 | 518 | Hilt Application class ও background WorkManager initialization |
| `RELEASE_NOTES.txt` | 5 | 466 | Release title, highlights এবং Kotlin Release workflow selector |

## 02_AUTH_ONBOARDING_AND_PROFILE.txt

Login, onboarding ও profile

| Path | Lines | Bytes | কোন কাজে এডিট করবেন |
|---|---:|---:|---|
| `app/src/main/java/com/messmate/ai/data/auth/AuthRepository.kt` | 372 | 17128 | Google/Credential sign-in, sign-out ও auth profile সংক্রান্ত কাজ |
| `app/src/main/java/com/messmate/ai/ui/screens/AuthAndOnboardingScreens.kt` | 857 | 43112 | Splash, sign-in, create/join mess ও onboarding tour |
| `app/src/main/java/com/messmate/ai/ui/screens/ProfileScreen.kt` | 176 | 7400 | User profile ও avatar editing UI |
| `app/src/main/java/com/messmate/ai/util/ImageHelper.kt` | 52 | 1856 | Profile image decode/resize/compress helper |

## 03_DASHBOARD_AND_ATTENDANCE.txt

Home dashboard ও meal attendance

| Path | Lines | Bytes | কোন কাজে এডিট করবেন |
|---|---:|---:|---|
| `app/src/main/java/com/messmate/ai/ui/screens/DashboardScreen.kt` | 891 | 52357 | Unified Home Hero, meal summary, cutoff pill, bazar duty ও quick actions |
| `app/src/main/java/com/messmate/ai/ui/screens/AttendanceScreen.kt` | 482 | 27521 | Meal attendance, cutoff, copy yesterday, guest meal ও meal-off requests |

## 04_MARKET_BILLS_AND_MEMBERS.txt

Market, expenses, payments, bills ও members

| Path | Lines | Bytes | কোন কাজে এডিট করবেন |
|---|---:|---:|---|
| `app/src/main/java/com/messmate/ai/ui/screens/MarketAndExpensesScreens.kt` | 552 | 31998 | Bazar/market purchase ও other-expense screens/dialogs |
| `app/src/main/java/com/messmate/ai/ui/screens/PaymentsAndBillsScreens.kt` | 565 | 32720 | Payments, monthly bills, closing validation ও reopen month UI |
| `app/src/main/java/com/messmate/ai/ui/screens/MembersScreens.kt` | 318 | 17224 | Member directory, search/filter, details, edit ও role actions |

## 05_MESSAGES_AI_REPORTS_AND_SETTINGS.txt

Messages, Bangla AI, reports, notifications ও settings

| Path | Lines | Bytes | কোন কাজে এডিট করবেন |
|---|---:|---:|---|
| `app/src/main/java/com/messmate/ai/ui/screens/ReportsMessagesAiSettingsScreens.kt` | 3274 | 173168 | Reports, private messages, Notification Center, Bangla AI ও Settings UI |
| `app/src/main/java/com/messmate/ai/data/remote/BanglaAiClient.kt` | 161 | 5603 | Bangla AI worker API, request/response DTO ও tool-call parsing |

## 06_GLASS_UI_NAVIGATION_AND_RESOURCES.txt

Liquid Glass UI, navigation, theme ও Android resources

| Path | Lines | Bytes | কোন কাজে এডিট করবেন |
|---|---:|---:|---|
| `app/src/main/res/drawable/ic_launcher_background.xml` | 21 | 804 | Adaptive launcher icon background vector |
| `app/src/main/res/drawable/ic_launcher_foreground.xml` | 20 | 775 | Adaptive launcher icon foreground vector |
| `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` | 5 | 273 | Launcher icon resource linking foreground/background |
| `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml` | 5 | 273 | Round launcher icon resource |
| `app/src/main/res/values/colors.xml` | 3 | 82 | Android resource colors ও launcher background color |
| `app/src/main/res/values/strings.xml` | 6 | 337 | App name ও Android resource strings/OAuth client configuration |
| `app/src/main/res/values/themes.xml` | 10 | 592 | Android window/splash theme resources |
| `app/src/main/res/xml/file_paths.xml` | 6 | 253 | FileProvider-এর shareable files/cache paths |
| `app/src/main/java/com/messmate/ai/ui/components/GlassComponents.kt` | 1642 | 74967 | LiquidGlassCard, capsule, modal, buttons, refresh, touch ও shared UI |
| `app/src/main/java/com/messmate/ai/ui/navigation/MessMateNavHost.kt` | 1340 | 71932 | Routes, tabs, top/bottom bar, shared ViewModels ও screen wiring |
| `app/src/main/java/com/messmate/ai/ui/theme/AppStrings.kt` | 241 | 9538 | Bangla/English shared UI strings |
| `app/src/main/java/com/messmate/ai/ui/theme/Theme.kt` | 132 | 4637 | Material theme, glass palette, light/dark colors ও reduced-motion locals |

## 07_VIEWMODELS_AND_DOMAIN.txt

ViewModels, UI state, domain models ও accounting/role logic

| Path | Lines | Bytes | কোন কাজে এডিট করবেন |
|---|---:|---:|---|
| `app/src/main/java/com/messmate/ai/ui/viewmodel/FeatureViewModels.kt` | 1289 | 64384 | Dashboard, attendance, market, bills, members, reports ও AI ViewModels/state |
| `app/src/main/java/com/messmate/ai/ui/viewmodel/MainViewModel.kt` | 437 | 17472 | Session, active mess, settings, sync status, update state ও global actions |
| `app/src/main/java/com/messmate/ai/domain/model/DomainModels.kt` | 306 | 10597 | Mess, Member, Attendance, Bill, AppSettings ও cutoff helper models |
| `app/src/main/java/com/messmate/ai/domain/model/Enums.kt` | 85 | 1339 | Role, status, meal period, payment, theme ও language enums |
| `app/src/main/java/com/messmate/ai/domain/engine/AccountingEngine.kt` | 383 | 16629 | Meal rate, weighted meals, bill, expense split ও month-close calculation |
| `app/src/main/java/com/messmate/ai/domain/engine/OfflineBanglaCommandParser.kt` | 340 | 13808 | Internet ছাড়া Bangla command parsing |
| `app/src/main/java/com/messmate/ai/domain/engine/RoleManager.kt` | 88 | 2870 | Admin transfer, permission rules ও handover reminder logic |

## 08_REPOSITORIES_SYNC_UPDATES_AND_UTIL.txt

Repositories, Supabase, sync, notifications, updates ও utilities

| Path | Lines | Bytes | কোন কাজে এডিট করবেন |
|---|---:|---:|---|
| `app/src/main/java/com/messmate/ai/data/remote/MessRealtimeSyncManager.kt` | 419 | 20328 | Realtime/polling sync, foreground service ও notification deduplication |
| `app/src/main/java/com/messmate/ai/data/remote/SupabaseDataSource.kt` | 170 | 6556 | Supabase REST/RPC/Realtime ও storage-এর low-level access |
| `app/src/main/java/com/messmate/ai/data/repository/MessRepository.kt` | 402 | 17924 | Mess, membership, profile ও role-related repository operations |
| `app/src/main/java/com/messmate/ai/data/repository/MessagingAndLogsRepository.kt` | 239 | 10272 | Private messages, read state, audit logs ও bazar reminder notification |
| `app/src/main/java/com/messmate/ai/data/repository/OperationsRepository.kt` | 812 | 37910 | Attendance, guest meal, market, payment, expense ও month-close operations |
| `app/src/main/java/com/messmate/ai/data/sync/MessLiveNotificationService.kt` | 92 | 3631 | চলমান realtime live-notification foreground service |
| `app/src/main/java/com/messmate/ai/data/sync/MessMateFirebaseMessagingService.kt` | 54 | 2402 | Firebase push message receive ও notification routing |
| `app/src/main/java/com/messmate/ai/data/sync/NotificationReplyReceiver.kt` | 85 | 3913 | Notification action/reply handling |
| `app/src/main/java/com/messmate/ai/data/sync/SyncManager.kt` | 183 | 6512 | Offline pending queue, Supabase upsert/delete ও conflict sync |
| `app/src/main/java/com/messmate/ai/data/sync/SyncWorker.kt` | 78 | 3234 | Scheduled background sync worker |
| `app/src/main/java/com/messmate/ai/data/update/AppUpdateManager.kt` | 356 | 16244 | GitHub Latest release check, APK download ও update install flow |
| `app/src/main/java/com/messmate/ai/data/update/AppUpdateWorker.kt` | 30 | 1113 | Background app-update check worker |
| `app/src/main/java/com/messmate/ai/util/CsvExporter.kt` | 124 | 4473 | Reports-এর CSV generation ও share/export |
| `app/src/main/java/com/messmate/ai/util/NetworkUtils.kt` | 91 | 3311 | Connectivity check ও offline notice/message helper |
| `app/src/main/java/com/messmate/ai/util/NotificationHelper.kt` | 219 | 8860 | System notification channels, dedup store ও notification display |

## 09_ROOM_DATABASE_DI_AND_TESTS.txt

Room database, DataStore, Hilt DI ও unit tests

| Path | Lines | Bytes | কোন কাজে এডিট করবেন |
|---|---:|---:|---|
| `app/src/main/java/com/messmate/ai/data/local/Converters.kt` | 42 | 1165 | Room-এর custom type converters |
| `app/src/main/java/com/messmate/ai/data/local/MessMateDatabase.kt` | 49 | 1624 | Room database version, entities ও DAO registration |
| `app/src/main/java/com/messmate/ai/data/local/SettingsDataStore.kt` | 135 | 6192 | Theme, language, meal cutoff, notifications ও অন্যান্য saved settings |
| `app/src/main/java/com/messmate/ai/data/local/dao/Daos.kt` | 307 | 12304 | Room query/DAO—members, meals, bills, messages, notifications ও AI history |
| `app/src/main/java/com/messmate/ai/data/local/entity/Entities.kt` | 491 | 15006 | Room table entities এবং entity ↔ domain mapping |
| `app/src/test/java/com/messmate/ai/AccountingEngineTest.kt` | 153 | 7144 | AccountingEngineTest—unit test ও regression verification |
| `app/src/test/java/com/messmate/ai/OfflineBanglaCommandParserTest.kt` | 59 | 2642 | OfflineBanglaCommandParserTest—unit test ও regression verification |
| `app/src/test/java/com/messmate/ai/RoleManagerTest.kt` | 38 | 1836 | RoleManagerTest—unit test ও regression verification |
| `app/src/main/java/com/messmate/ai/di/AppModules.kt` | 79 | 3450 | Hilt providers, Room migration, database/DAO ও Supabase injection |

## 10_BUILD_CI_AND_PROJECT_CONFIG.txt

Gradle, CI/release workflows, project rules ও configuration

| Path | Lines | Bytes | কোন কাজে এডিট করবেন |
|---|---:|---:|---|
| `.gitattributes` | 7 | 198 | Git line-ending ও file attributes |
| `.github/workflows/android-build.yml` | 150 | 5922 | Push/PR-তে tests, APK builds, artifacts ও apksigner verification |
| `.github/workflows/flutter-build.yml` | 96 | 3685 | Optional Flutter CI build workflow |
| `.github/workflows/release-apk.yml` | 379 | 17037 | Signed Kotlin/Flutter APK build ও GitHub Release publish workflow |
| `.gitignore` | 23 | 375 | Git-এ ignore হওয়ার generated/local files |
| `README.md` | 25 | 1474 | Project overview ও build requirements |
| `app/google-services.json` | 29 | 672 | বিদ্যমান Google/Firebase project configuration—অপ্রয়োজনে পরিবর্তন করবেন না |
| `app/proguard-rules.pro` | 4 | 164 | Release minification/R8 keep rules |
| `build.gradle.kts` | 9 | 368 | Root Android/Kotlin/Hilt/KSP plugin declarations |
| `firestore.rules` | 70 | 2061 | Firestore security rules—বর্তমান backend rules reference |
| `gradle.properties` | 4 | 136 | Gradle JVM ও AndroidX build properties |
| `gradle/libs.versions.toml` | 89 | 5526 | সব dependency ও plugin-এর central version catalog |
| `gradle/wrapper/gradle-wrapper.properties` | 8 | 337 | Gradle 8.9 wrapper distribution settings |
| `gradlew` | 252 | 8784 | Linux/macOS Gradle wrapper script |
| `gradlew.bat` | 94 | 2894 | Windows Gradle wrapper script |
| `settings.gradle.kts` | 24 | 535 | Gradle repositories, plugin management ও included modules |
| `signing/README.md` | 29 | 1780 | Permanent debug fingerprints ও private release signing setup নির্দেশিকা |

## 11_FLUTTER_OPTIONAL.txt

Optional Flutter implementation—Kotlin release build-এ ব্যবহৃত হয় না

| Path | Lines | Bytes | কোন কাজে এডিট করবেন |
|---|---:|---:|---|
| `flutter_app/lib/main.dart` | 104 | 3073 | Optional Flutter app entry point |
| `flutter_app/lib/screens/auth_screen.dart` | 222 | 11796 | Flutter authentication screen |
| `flutter_app/lib/screens/bills_messages_ai_tabs.dart` | 813 | 36430 | Flutter bills, messages ও AI tabs |
| `flutter_app/lib/screens/dashboard_tab.dart` | 348 | 16208 | Flutter dashboard tab |
| `flutter_app/lib/screens/home_shell.dart` | 385 | 15118 | Flutter navigation/home shell |
| `flutter_app/lib/screens/meals_market_tabs.dart` | 402 | 18039 | Flutter meals ও market tabs |
| `flutter_app/lib/state/mess_controller.dart` | 991 | 37250 | Flutter state, backend actions ও calculations controller |
| `flutter_app/lib/theme/liquid_glass_theme.dart` | 483 | 16079 | Flutter Liquid Glass theme/components |
| `flutter_app/pubspec.yaml` | 25 | 462 | Flutter package metadata, SDK ও dependencies |

## Binary files (source ও ZIP-এ exact আছে; text bundle-এ নেই)

| Path | Bytes | নিয়ম |
|---|---:|---|
| `gradle/wrapper/gradle-wrapper.jar` | 43504 | Binary Gradle wrapper runtime—text হিসেবে edit করবেন না |
| `signing/debug.jks` | 2204 | Binary permanent development keystore—production release key নয় |
