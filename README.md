# Vinilos Mobiles

Aplicacion movil nativa Android para la plataforma Vinilos, desarrollada en Kotlin como proyecto integrador del curso **Ingenieria de Software para Aplicaciones Moviles** (MISW-4203 — Uniandes, 2026-10).

---

## Equipo

| Integrante | GitHub |
|---|---|
| Juan Carlos Lopez | @jclopezt |
| Giovanny Canasto | @gcanasto |
| Santiago Guerrero | @sguerreroj |
| David Cabarcas | @dcabarcasb |

---

## Recursos del proyecto

| Recurso | URL |
|---|---|
| Repositorio | https://github.com/GRUPO-ANDROID-JGDS-MISW-4203/vinilos-mobiles |
| Wiki | https://github.com/GRUPO-ANDROID-JGDS-MISW-4203/vinilos-mobiles/wiki |
| Board | https://github.com/GRUPO-ANDROID-JGDS-MISW-4203/vinilos-mobiles/projects |
| Backend | https://backvynils-ps6d.onrender.com/ |

---

## Stack tecnologico

| Capa | Tecnologia |
|---|---|
| Lenguaje | Kotlin 1.9.22 |
| Arquitectura | MVVM + Repository pattern + Offline-First |
| Navegacion | Navigation Component (Safe Args) |
| UI | ViewBinding + RecyclerView + ListAdapter + DiffUtil |
| Red | Retrofit 2 + OkHttp (singleton lazy) |
| Cache local | Room (SQLite) — entidades Album, Artist, Collector |
| Imagenes | Glide |
| Tests unitarios | JUnit 4 + Kotlin Coroutines Test |
| Tests E2E | Espresso + MockWebServer |
| Accesibilidad | TalkBack + ATF (Accessibility Test Framework) |
| Cobertura | JaCoCo 0.8.11 |
| Calidad | SonarQube (Quality Gate PASSED — 86.8 % cobertura en codigo nuevo) |

---

## Requisitos previos

| Herramienta | Version requerida |
|---|---|
| JDK | **17** (requerido para Gradle 8.9) |
| Android Studio | Hedgehog o superior (compatible con AGP 8.2.2) |
| Android SDK | compileSdk **34** · targetSdk **34** · minSdk **21** |
| Emulador recomendado | Pixel 10 — API 37 (para pruebas E2E y accesibilidad) |
| Gradle Wrapper | 8.9 (incluido en el repo) |

> **Windows:** antes de ejecutar cualquier tarea Gradle desde la terminal, establece el JAVA_HOME:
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
#    (File → Open → seleccionar carpeta vinilos-mobiles)

# 3. Crear y arrancar un emulador Pixel 10 (API 37) desde el AVD Manager

# 4. Ejecutar la app
./gradlew installDebug
```

El backend esta desplegado en `https://backvynils-ps6d.onrender.com/` — no requiere configuracion local.

---

## Comandos de build y pruebas

### Compilar

```bash
# APK debug
./gradlew assembleDebug

# APK release
./gradlew assembleRelease
```

### Pruebas unitarias (JVM — no requiere emulador)

```bash
./gradlew testDebugUnitTest
```

Resultado esperado: **72 tests, 0 failures, 0 errors**

### Pruebas E2E instrumentadas (requiere emulador conectado)

```bash
./gradlew connectedDebugAndroidTest
```

Resultado esperado: **58 tests, 0 failures, 0 errors**

### Solo pruebas de accesibilidad (ATF)

```bash
./gradlew connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=\
  com.tsdc.vinilos.ui.accessibility.AccessibilityValidationTest
```

Resultado esperado: **6 tests, 0 failures** (ATF + Espresso)

### Lint

```bash
./gradlew lintDebug
```

Resultado esperado: **0 errores de Accessibility**

### Reporte de cobertura JaCoCo

```bash
./gradlew jacocoTestReport
```

El reporte HTML queda en:
`app/build/reports/jacoco/jacocoTestReport/html/index.html`

---

## Historial de pruebas por sprint

| Sprint | Tests unitarios | Tests E2E | Quality Gate |
|---|---:|---:|---|
| Sprint 1 | 20 | 10 (HU01–HU02) | — |
| Sprint 2 | 46 | 36 (HU01–HU06) | — |
| Sprint 3 | **72** | **58** (HU01–HU08) | ✅ PASSED (86.8 %) |

### Cobertura por capa (SonarQube Sprint 3)

| Capa medida | Cobertura |
|---|---:|
| Repository (Album, Artist, Collector) | ~90 % |
| ViewModel (Album, Artist, Collector, CreateAlbum, AddTrack) | ~85 % |
| **Total new code** | **86.8 %** |

> Capas excluidas de la medicion: UI (Fragments, Adapters, Activities), Network, Database (entidades Room), Model.

---

## Historias de usuario — MVP completo

| HU | Historia | Sprint | Estado |
|---|---|---|---|
| HU01 | Consultar catalogo de albumes | 1 | ✅ |
| HU02 | Consultar detalle de album | 1 | ✅ |
| HU03 | Consultar listado de artistas | 2 | ✅ |
| HU04 | Consultar detalle de artista | 2 | ✅ |
| HU05 | Consultar listado de coleccionistas | 2 | ✅ |
| HU06 | Consultar detalle de coleccionista | 3 | ✅ |
| HU07 | Crear un album | 3 | ✅ |
| HU08 | Asociar tracks con un album | 3 | ✅ |

---

## Accesibilidad

La app implementa soporte TalkBack completo segun la guia oficial de Android Accessibility:

- `contentDescription` dinamico en tarjetas de albums, portadas y FABs
- `labelFor` en Spinners del formulario de creacion
- `importantForAccessibility="no"` en imagenes decorativas
- `accessibilityLiveRegion="polite"` en mensajes de error

Validacion:
- **Android Lint:** 0 errores en categoria Accessibility
- **ATF (AccessibilityChecks):** 6/6 pantallas PASSED
- **TalkBack manual:** verificado en emulador Pixel 10 (API 37)

---

## Release

| Release | Tag | Commit | Contenido |
|---|---|---|---|
| Sprint 1 | `release` | — | HU01, HU02 |
| Sprint 2 | `release2` | — | HU03–HU05, SonarQube Sprint 2 |
| Sprint 3 | `v3.0.0` | `main` | HU06–HU08, TalkBack, 72 tests, SonarQube 86.8 % |

APK de release Sprint 3: disponible en `app/release/app-release.apk`

---

## Estrategia de ramas

- `main` — codigo estable y entregable (solo merge via PR)
- `FEAT_*` — ramas de funcionalidad por historia de usuario
- `FIX_*` — ramas de correccion

Documentacion completa en la [Wiki del proyecto](https://github.com/GRUPO-ANDROID-JGDS-MISW-4203/vinilos-mobiles/wiki).
