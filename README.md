# Vinilos Mobiles

Aplicacion movil nativa Android para la plataforma Vinilos, desarrollada en Kotlin como proyecto integrador del curso **Ingenieria de Software para Aplicaciones Moviles** (MISW-4203 — Uniandes, 2026-10).

**Wiki del proyecto:** https://github.com/GRUPO-ANDROID-JGDS-MISW-4203/vinilos-mobiles/wiki

---

## Equipo

- Juan Carlos Lopez
- Giovanny Canasto
- Santiago Guerrero
- David Cabarcas

---

## Requisitos previos

| Herramienta | Version |
|---|---|
| JDK | **17** |
| Android Studio | Hedgehog o superior (AGP 8.2.2) |
| compileSdk / targetSdk | **34** |
| minSdk | **21** |
| Emulador recomendado | Pixel 10 — API 37 |

> **Windows:** antes de ejecutar tareas Gradle desde la terminal, establece el JAVA_HOME:
> ```powershell
> $env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
> ```

---

## Como ejecutar localmente

```bash
# 1. Clonar el repositorio
git clone https://github.com/GRUPO-ANDROID-JGDS-MISW-4203/vinilos-mobiles.git
cd vinilos-mobiles

# 2. Abrir en Android Studio y sincronizar Gradle

# 3. Ejecutar en emulador o dispositivo (minSdk 21)
./gradlew installDebug
```

El backend esta desplegado en `https://backvynils-ps6d.onrender.com/` — no requiere configuracion local.

---

## Comandos utiles

```bash
# Compilar APK debug
./gradlew assembleDebug

# Compilar APK release
./gradlew assembleRelease

# Pruebas unitarias (no requiere emulador)
./gradlew testDebugUnitTest

# Pruebas E2E instrumentadas (requiere emulador conectado)
./gradlew connectedDebugAndroidTest

# Lint
./gradlew lintDebug

# Reporte de cobertura JaCoCo
./gradlew jacocoTestReport
```

---

## Historias de usuario

| HU | Historia |
|---|---|
| HU01 | Consultar catalogo de albumes |
| HU02 | Consultar detalle de album |
| HU03 | Consultar listado de artistas |
| HU04 | Consultar detalle de artista |
| HU05 | Consultar listado de coleccionistas |
| HU06 | Consultar detalle de coleccionista |
| HU07 | Crear un album |
| HU08 | Asociar tracks con un album |

---

## Stack

- Kotlin 1.9.22 · MVVM + Repository · Navigation Component · ViewBinding · LiveData
- Retrofit + OkHttp · Room (cache local) · Glide
- JUnit 4 · Espresso · MockWebServer · JaCoCo · SonarQube
