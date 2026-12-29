# narhtaung-app

Nar Htaung (နားထောင်) — open-source (GPL-3.0) Android audio app (download ပြီး offline နားထောင်)။ Plan အပြည့်: [docs/plan.md](docs/plan.md)။

## Workspace default နဲ့ ကွဲတာ

- **Stack:** Kotlin + Jetpack Compose (Material 3)၊ Gradle Kotlin DSL။ Laravel/PHP/Pint/Pest မသက်ဆိုင်ဘူး။
- **Role suffix:** `-app` ဖြစ်ပေမယ့် Flutter မဟုတ်ဘူး — native Android။
- Package id `mm.za.narhtaung`၊ minSdk 26၊ targetSdk 36၊ compileSdk 37.2။

## Commands

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@17   # JDK 17 လိုတယ် (default java က 27)
./gradlew assembleDebug                          # → app/build/outputs/apk/debug/app-debug.apk
./gradlew installDebug                           # USB debugging ဖွင့်ထားတဲ့ ဖုန်းပေါ် install
./gradlew test                                   # JVM unit tests
```

- Android SDK: `/opt/homebrew/share/android-commandlinetools` (`local.properties` မှာ ညွှန်ထားတယ်၊ commit မလုပ်ဘူး)။
- `adb` က PATH ထဲ မရှိဘူး: `/opt/homebrew/share/android-commandlinetools/platform-tools/adb`။

## Conventions

- Dependency version အားလုံး `gradle/libs.versions.toml` မှာပဲ။
- UI က `extract/`, `download/` ကို တိုက်ရိုက်မခေါ်ဘူး — repository ကနေပဲ။
- User-facing စာသားအားလုံး `res/values/strings.xml` မှာ။
- အရောင်တွေ `ui/theme/Color.kt` မှာပဲ သတ်မှတ် — screen ထဲမှာ hex မရေးဘူး။
- UI ပြင်ရင် `docs/ui/` mockup ပုံတွေနဲ့ တိုက်ကြည့်။
- Session cookies / login data ကို log မထုတ်၊ commit မလုပ်။
