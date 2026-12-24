# AstroApp

Kotlin ve Jetpack Compose tabanlı Android astroloji uygulaması. Doğum haritası analizi, misafir, standart ve Premium plan akışı ile Türkiye astrokartografi haritası içerir.

## Mimari ve Dizin Yapısı

- `app/src/main/java/com/example/astroapp/MainActivity.kt`
- `app/src/main/java/com/example/astroapp/ui/auth/AuthScreen.kt`
- `app/src/main/java/com/example/astroapp/ui/charts/NatalWheelChart.kt`
- `app/src/main/java/com/example/astroapp/ui/home/AstroHomeScreen.kt`
- `app/src/main/java/com/example/astroapp/ui/map/TurkeyAstroMap.kt`
- `app/src/main/assets/astro_knowledge.json`

## Ortam Gereksinimleri

- Android Studio (Jetpack Compose)
- Gradle Wrapper (`gradlew`)
- Gradle JDK: Eclipse Temurin 17 (`JAVA_HOME`)

## Derleme ve Test

```powershell
.\gradlew compileDebugKotlin
.\gradlew assembleDebug
```

## Git Durumu

- Ana dal: `main`
- Modülerleştirme dalı: `refactor/main-activity`
- Depo: `https://github.com/esranuruzal0-gif/AstroApp.git`
