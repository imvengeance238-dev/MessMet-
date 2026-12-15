# MessMate AI — Developer handover ও version recovery

এই নথি repository-এর tag ও release metadata এবং পাওয়া update bundle পরীক্ষা করে তৈরি। এটি user data, server/database, গোপন key বা হারিয়ে যাওয়া সব পুরোনো attachment উদ্ধার হয়েছে—এমন দাবি নয়। বিস্তারিত inventory ও audit একই `docs/` ফোল্ডারে আছে।

## ১. প্রথমে কোন source ব্যবহার করবেন

- সর্বশেষ **stable product release**: `v2.0.42`, Android `versionCode 44`, commit `159d76a76f8c5453ac2ddf76247262fced2ecfc8`। এর source tag-এ সংরক্ষিত; `main`-এর বর্তমান HEAD **v2.0.29**, তাই শুধু default branch clone করে কাজ শুরু করলে নতুন পরিবর্তনগুলো পাওয়া যাবে না।
- `v2.0.40` tag commit `c8e56fcd0de0fb2f20ca2ca6a103e961a3e2fae1` এবং `v2.0.42` আলাদা history-তে বিকশিত; উভয়ের common ancestor `v2.0.39` (`91bb775e3231dbe072e5acab95fa651138571def`)। তাই v2.0.42-এ v2.0.40 tag-এর সব commit আছে ধরে নেবেন না। প্রয়োজনীয় feature দুটিতে তুলনা ও test করুন।
- `v2.0.26-rebuild.1`, `v2.0.27-rebuild.1` ও `v2.0.30-rebuild.1` pre-release; এগুলো সর্বশেষ stable product version নয়। `v2.0.4` নামে কোনো tag/release এই snapshot-এ পাওয়া যায়নি।
- Repository-তে native Kotlin app `app/`, এবং আলাদা Flutter source `flutter_app/` আছে। কোন version-এ কোনটি build হয়েছিল তা release notes ও workflow দেখে নিশ্চিত করুন; শুধু Android Gradle version দেখে Flutter APK চিহ্নিত করবেন না।

## ২. নতুন developer-এর দ্রুত শুরু

```bash
git clone https://github.com/imvengeance238-dev/MessMet-.git
cd MessMet-
git fetch --tags origin
git tag --list 'v2.0.*' --sort=version:refname
# সর্বশেষ stable source শুধু পরীক্ষা করতে (detached HEAD):
git switch --detach v2.0.42
# নতুন কাজ শুরুর আগে নিজের অনুমোদিত work branch তৈরি করুন:
# git switch -c <approved-branch-name>
```

Android Studio-তে project root খুলুন। v2.0.42-তে Android SDK compile/target 35, min 26, Java 17, AGP 8.7.3 এবং Kotlin 2.0.21; `gradle/libs.versions.toml`, `app/build.gradle.kts`, `gradle/wrapper/gradle-wrapper.properties` হলো প্রকৃত source of truth। SDK install ও network dependency পাওয়া গেলে:

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew assembleRelease
```

CI-তে `.github/workflows/android-build.yml` একই ধরনের পরীক্ষা, debug/release assembly ও `apksigner` verification করে। Production release workflow `.github/workflows/release-apk.yml`-এ JDK 21 এবং private signing ব্যবহার করে। পরীক্ষা চালানোর জন্য এই handover-এ নতুন করে সব পুরোনো version build করা হয়নি।

## ৩. যেকোনো পুরোনো version ও তার পরিবর্তিত file বের করুন

```bash
git show v2.0.25:RELEASE_NOTES.txt
git ls-tree -r --name-only v2.0.25
git show v2.0.25:app/build.gradle.kts
git diff --name-status v2.0.24 v2.0.25
git diff v2.0.24 v2.0.25 -- app/src/main/java/com/messmate/ai/ui
# সম্পূর্ণ source snapshot (বর্তমান checkout বদলাবে না):
git archive --format=zip --output=MessMate-v2.0.25-source.zip v2.0.25
```

`VERSION_INVENTORY.md`-এ 45টি tag-এর commit, Android version, সব tracked path ও Git blob ID এবং tag-এ থাকা release notes আছে। প্রতিটি GitHub Release-এর APK সেখানে link করা আছে। `BUNDLE_PATH_AUDIT.md` পাওয়া versioned bundle-গুলোর path এবং tagged source-এর তুলনা দেখায়। বহু source file raw bundle-এর মতো byte-identical নয়; build/runtime correction ও অন্য integration changes থাকতে পারে, তাই যাচাই ছাড়া raw bundle overwrite করবেন না।

## ৪. Original update files ও offline backup

ব্যক্তিগত handover ZIP-এ এই session-এ পাওয়া 68টি original `.txt` attachment, প্রতিটির SHA-256 inventory এবং Git history bundle আছে। এগুলো repository-তে raw অবস্থায় commit করা হয়নি: কিছুতে configuration/key-সদৃশ string আছে এবং পূর্ণ secret audit করা হয়নি। নিরাপদ/private মাধ্যমে developer-কে দিন; সর্বজনীন upload করবেন না। এগুলো সব অতীত attachment উদ্ধার হয়েছে এমন নিশ্চয়তা দেয় না।

Offline Git bundle থেকে clone:

```bash
git clone messmate-git-history.bundle recovered-messmate
cd recovered-messmate
git tag --list --sort=version:refname
git switch --detach v2.0.42
```

Git bundle-এ এই snapshot-এ fetch করা refs/tag ও তাদের history আছে; GitHub Releases-এর APK binary, Actions secrets, server/database contents বা Git-এ না থাকা files এতে নেই। APK-এর জন্য GitHub Releases থেকে আলাদা করে backup নিন। Private ZIP ও এই guide-এর আরেকটি offline copy নিরাপদ স্থানে রাখুন।

## ৫. Owner-কে যা আলাদাভাবে সুরক্ষিত রাখতে হবে

1. **Production signing keystore**, alias/password এবং প্রয়োজনে Google Play App Signing / upload key। GitHub Actions-এর `RELEASE_KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` production release-এর জন্য প্রয়োজন। Secret values GitHub থেকে সাধারণত পড়ে ফেরত পাওয়া যায় না; owner-এর secure backup দরকার। Git-এর `signing/debug.jks` public development key, production key-এর বিকল্প নয়। Published APK-এর certificate fingerprint ও Play signing settings মিলিয়ে রাখুন; ভুল key দিয়ে update install হবে না।
2. GitHub repository/admin ও Actions secrets access; Firebase/Google Cloud project, `google-services.json`-এর সঠিক project এবং FCM credentials-এর ownership/access।
3. Supabase project access, database backup/schema, auth users, storage files, edge functions, policies/RLS এবং server-side secrets। Repository source বা APK এগুলোর backup নয়। Firebase/Firestore ব্যবহৃত হলে তার data ও rules-ও আলাদাভাবে backup করুন।
4. AI provider/backend credentials, billing, OAuth redirect configuration ও domain/DNS-সহ প্রয়োজনীয় cloud access। `BuildConfig`-এ publishable client configuration থাকতে পারে; প্রকৃত server-side secrets কখনো repository-তে দেবেন না।
5. Historical GitHub Releases থেকে সব APK ও checksums নিরাপদে সংগ্রহ করুন। GitHub UI release page থেকে source ZIP নামানো যায়, কিন্তু Git history তাতে থাকে না।

## ৬. Developer-এর validation checklist

- Owner-এর সাথে confirm করুন কোন tag/rebuild ও কোন UI/feature হলো desired baseline; `v2.0.40` বনাম `v2.0.42` diff review করুন।
- Bundle audit-এর mismatched files ও বাদ পড়া unversioned attachment প্রয়োজনমতো manually review করুন। Tag-এ file থাকলেই সব requested behavior কাজ করে—এমন নিশ্চয়তা নেই।
- Unit tests, debug ও signed release build চালিয়ে প্রকৃত ডিভাইসে login, offline/sync, notification, AI, upgrade migration এবং signing compatibility test করুন।
- Backend backup restore test করুন; production secrets নিরাপদভাবে সরবরাহ করুন। কখনো public debug keystore দিয়ে production update publish করবেন না।
