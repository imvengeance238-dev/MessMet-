# Supplied versioned bundle path audit

Named paths checked against corresponding published tag. Flutter app paths are rooted in flutter_app/, except repository-level workflow and release notes. Content comparisons remove wrappers, unescape HTML, and ignore trailing whitespace; differences can be deliberate integration fixes. This is a path and content audit, not proof of functional equivalence. Unversioned bundles and bundles with unrecognized markers are not audited here.

| Bundle | Tag | Paths detected | Present in tag | Identical after normalization | Missing paths |
|---|---|---:|---:|---:|---|
| Messmate Android Fix V2 0 10.txt | `v2.0.10` | 2 | 2 | 2 | None |
| Messmate Android Release V2 0 9.txt | `v2.0.9` | 1 | 1 | 1 | None |
| Messmate Android V2 0 11.txt | `v2.0.11` | 6 | 6 | 4 | None |
| Messmate Android V2 0 12.txt | `v2.0.12` | 5 | 5 | 5 | None |
| Messmate Android V2 0 13.txt | `v2.0.13` | 3 | 3 | 2 | None |
| Messmate Android V2 0 14.txt | `v2.0.14` | 7 | 7 | 6 | None |
| Messmate Android V2 0 15.txt | `v2.0.15` | 5 | 5 | 5 | None |
| Messmate Android V2 0 16.txt | `v2.0.16` | 12 | 12 | 10 | None |
| Messmate Android V2 0 17.txt | `v2.0.17` | 19 | 19 | 17 | None |
| Messmate Android V2 0 18 (2).txt | `v2.0.18` | 11 | 11 | 8 | None |
| Messmate Android V2 0 18.txt | `v2.0.18` | 9 | 9 | 2 | None |
| Messmate Android V2 0 19.txt | `v2.0.19` | 6 | 6 | 4 | None |
| Messmate Android V2 0 20.txt | `v2.0.20` | 3 | 3 | 2 | None |
| Messmate Android V2 0 21.txt | `v2.0.21` | 4 | 4 | 3 | None |
| Messmate Android V2 0 22.txt | `v2.0.22` | 7 | 7 | 6 | None |
| Messmate Android V2 0 23.txt | `v2.0.23` | 10 | 10 | 7 | None |
| Messmate Android V2 0 24.txt | `v2.0.24` | 10 | 10 | 6 | None |
| Messmate Android V2 0 25 (1).txt | `v2.0.25` | 11 | 11 | 7 | None |
| Messmate Android V2 0 25.txt | `v2.0.25` | 13 | 13 | 7 | None |
| Messmate Android V2 0 26.txt | `v2.0.26` | 10 | 10 | 6 | None |
| Messmate Android V2 0 27.txt | `v2.0.27` | 10 | 10 | 5 | None |
| Messmate Android V2 0 29.txt | `v2.0.29` | 10 | 10 | 6 | None |
| Messmate Android V2 0 40.txt | `v2.0.40` | 6 | 6 | 1 | None |
| Messmate Flutter V2 0 27.txt | `v2.0.27` | 11 | 11 | 7 | None |
| Messmate Flutter V2 0 28.txt | `v2.0.28` | 9 | 9 | 5 | None |

## Not automatically parsed

 None.

## Differences and missing paths

### Messmate Android V2 0 11.txt → v2.0.11

- Different after normalization: `app/src/main/java/com/messmate/ai/data/auth/AuthRepository.kt`, `app/src/main/java/com/messmate/ai/data/update/AppUpdateManager.kt`
- Missing paths: None

### Messmate Android V2 0 13.txt → v2.0.13

- Different after normalization: `app/src/main/java/com/messmate/ai/data/auth/AuthRepository.kt`
- Missing paths: None

### Messmate Android V2 0 14.txt → v2.0.14

- Different after normalization: `app/src/main/java/com/messmate/ai/data/update/AppUpdateManager.kt`
- Missing paths: None

### Messmate Android V2 0 16.txt → v2.0.16

- Different after normalization: `app/src/main/java/com/messmate/ai/data/auth/AuthRepository.kt`, `app/src/main/java/com/messmate/ai/ui/navigation/MessMateNavHost.kt`
- Missing paths: None

### Messmate Android V2 0 17.txt → v2.0.17

- Different after normalization: `app/src/main/java/com/messmate/ai/ui/screens/PaymentsAndBillsScreens.kt`, `app/src/main/java/com/messmate/ai/ui/navigation/MessMateNavHost.kt`
- Missing paths: None

### Messmate Android V2 0 18 (2).txt → v2.0.18

- Different after normalization: `app/src/main/java/com/messmate/ai/ui/viewmodel/FeatureViewModels.kt`, `app/src/main/java/com/messmate/ai/ui/screens/PaymentsAndBillsScreens.kt`, `app/src/main/java/com/messmate/ai/ui/components/GlassComponents.kt`
- Missing paths: None

### Messmate Android V2 0 18.txt → v2.0.18

- Different after normalization: `RELEASE_NOTES.txt`, `app/src/main/java/com/messmate/ai/data/repository/OperationsRepository.kt`, `app/src/main/java/com/messmate/ai/ui/viewmodel/FeatureViewModels.kt`, `app/src/main/java/com/messmate/ai/ui/screens/DashboardScreen.kt`, `app/src/main/java/com/messmate/ai/ui/screens/PaymentsAndBillsScreens.kt`, `app/src/main/java/com/messmate/ai/ui/components/GlassComponents.kt`, `app/src/main/java/com/messmate/ai/ui/navigation/MessMateNavHost.kt`
- Missing paths: None

### Messmate Android V2 0 19.txt → v2.0.19

- Different after normalization: `app/src/main/java/com/messmate/ai/ui/viewmodel/FeatureViewModels.kt`, `app/src/main/java/com/messmate/ai/ui/screens/ReportsMessagesAiSettingsScreens.kt`
- Missing paths: None

### Messmate Android V2 0 20.txt → v2.0.20

- Different after normalization: `app/src/main/java/com/messmate/ai/ui/screens/ReportsMessagesAiSettingsScreens.kt`
- Missing paths: None

### Messmate Android V2 0 21.txt → v2.0.21

- Different after normalization: `app/src/main/java/com/messmate/ai/ui/viewmodel/FeatureViewModels.kt`
- Missing paths: None

### Messmate Android V2 0 22.txt → v2.0.22

- Different after normalization: `app/src/main/java/com/messmate/ai/ui/viewmodel/FeatureViewModels.kt`
- Missing paths: None

### Messmate Android V2 0 23.txt → v2.0.23

- Different after normalization: `app/src/main/java/com/messmate/ai/util/NotificationHelper.kt`, `app/src/main/java/com/messmate/ai/ui/viewmodel/FeatureViewModels.kt`, `app/src/main/java/com/messmate/ai/ui/components/GlassComponents.kt`
- Missing paths: None

### Messmate Android V2 0 24.txt → v2.0.24

- Different after normalization: `app/src/main/java/com/messmate/ai/util/NotificationHelper.kt`, `app/src/main/java/com/messmate/ai/ui/viewmodel/FeatureViewModels.kt`, `app/src/main/java/com/messmate/ai/ui/components/GlassComponents.kt`, `app/src/main/java/com/messmate/ai/ui/navigation/MessMateNavHost.kt`
- Missing paths: None

### Messmate Android V2 0 25 (1).txt → v2.0.25

- Different after normalization: `app/src/main/java/com/messmate/ai/util/NotificationHelper.kt`, `app/src/main/java/com/messmate/ai/ui/viewmodel/FeatureViewModels.kt`, `app/src/main/java/com/messmate/ai/ui/components/GlassComponents.kt`, `app/src/main/java/com/messmate/ai/ui/navigation/MessMateNavHost.kt`
- Missing paths: None

### Messmate Android V2 0 25.txt → v2.0.25

- Different after normalization: `app/src/main/java/com/messmate/ai/domain/model/DomainModels.kt`, `app/src/main/java/com/messmate/ai/util/NotificationHelper.kt`, `app/src/main/java/com/messmate/ai/ui/viewmodel/FeatureViewModels.kt`, `app/src/main/java/com/messmate/ai/ui/components/GlassComponents.kt`, `app/src/main/java/com/messmate/ai/ui/navigation/MessMateNavHost.kt`, `RELEASE_NOTES.txt`
- Missing paths: None

### Messmate Android V2 0 26.txt → v2.0.26

- Different after normalization: `app/src/main/java/com/messmate/ai/util/NotificationHelper.kt`, `app/src/main/java/com/messmate/ai/ui/viewmodel/FeatureViewModels.kt`, `app/src/main/java/com/messmate/ai/ui/components/GlassComponents.kt`, `app/src/main/java/com/messmate/ai/ui/navigation/MessMateNavHost.kt`
- Missing paths: None

### Messmate Android V2 0 27.txt → v2.0.27

- Different after normalization: `app/src/main/java/com/messmate/ai/util/NotificationHelper.kt`, `app/src/main/java/com/messmate/ai/ui/viewmodel/FeatureViewModels.kt`, `app/src/main/java/com/messmate/ai/ui/components/GlassComponents.kt`, `app/src/main/java/com/messmate/ai/ui/navigation/MessMateNavHost.kt`, `RELEASE_NOTES.txt`
- Missing paths: None

### Messmate Android V2 0 29.txt → v2.0.29

- Different after normalization: `app/src/main/java/com/messmate/ai/util/NotificationHelper.kt`, `app/src/main/java/com/messmate/ai/ui/viewmodel/FeatureViewModels.kt`, `app/src/main/java/com/messmate/ai/ui/components/GlassComponents.kt`, `app/src/main/java/com/messmate/ai/ui/navigation/MessMateNavHost.kt`
- Missing paths: None

### Messmate Android V2 0 40.txt → v2.0.40

- Different after normalization: `app/src/main/java/com/messmate/ai/ui/components/GlassComponents.kt`, `app/src/main/java/com/messmate/ai/ui/screens/DashboardScreen.kt`, `app/src/main/java/com/messmate/ai/ui/screens/ReportsMessagesAiSettingsScreens.kt`, `app/src/main/java/com/messmate/ai/ui/navigation/MessMateNavHost.kt`, `RELEASE_NOTES.txt`
- Missing paths: None

### Messmate Flutter V2 0 27.txt → v2.0.27

- Different after normalization: `flutter_app/lib/theme/liquid_glass_theme.dart`, `flutter_app/lib/state/mess_controller.dart`, `flutter_app/lib/screens/bills_messages_ai_tabs.dart`, `.github/workflows/release-apk.yml`
- Missing paths: None

### Messmate Flutter V2 0 28.txt → v2.0.28

- Different after normalization: `flutter_app/lib/main.dart`, `flutter_app/lib/theme/liquid_glass_theme.dart`, `flutter_app/lib/state/mess_controller.dart`, `flutter_app/lib/screens/bills_messages_ai_tabs.dart`
- Missing paths: None
