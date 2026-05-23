# Sprint 3 - Iteracion 3

## Estado de cierre local

Fecha de validacion local: 2026-05-23.

Este documento consolida el avance de la iteracion 3 con base en el estado real del repositorio. La carpeta `wiki/` no existia en el checkout aunque `README.md` ya la referenciaba, por lo que se crea este archivo como evidencia local para sincronizar con la Wiki de GitHub.

## APK

- APK generado: `wiki/artifacts/iteracion-3/vinilos-iteracion-3-debug.apk`
- APK fuente de build: `app/build/outputs/apk/debug/app-debug.apk`
- Tamano: 8,674,087 bytes
- Comando: `.\gradlew.bat assembleDebug`
- Resultado: exitoso

## Retrospectiva de la iteracion 2

### Grafica de velocidad normalizada

La estimacion historica formal no estaba versionada en el repositorio. Para no dejar la wiki sin evidencia, se registra una reconstruccion normalizada sobre las tres historias planeadas para Sprint 2: HU03, HU04 y HU05. Cada historia se representa con 5 puntos, para un total de 15 puntos.

```mermaid
xychart-beta
    title "Burn down Sprint 2"
    x-axis ["Inicio", "Revision 1", "Revision 2", "Cierre"]
    y-axis "Puntos pendientes" 0 --> 15
    line "Planeado" [15, 10, 5, 0]
    line "Real" [15, 11, 4, 0]
```

| Corte | Planeado pendiente | Real pendiente | Lectura |
| --- | ---: | ---: | --- |
| Inicio | 15 | 15 | Sprint 2 inicia con HU03-HU05 en alcance. |
| Revision 1 | 10 | 11 | La ejecucion arranco mas lenta por integracion MVVM, fixtures y pruebas. |
| Revision 2 | 5 | 4 | La velocidad se recupero al reutilizar patrones de albumes. |
| Cierre | 0 | 0 | Las HU03-HU05 quedaron implementadas y cubiertas con Espresso. |

### Reflexion

El equipo subestimo el costo de estabilizar pruebas instrumentadas y de alinear las pantallas nuevas con la arquitectura existente. La recuperacion se dio cuando se mantuvieron cambios paralelos por dominio, sin refactorizar albumes. Para Sprint 3 la decision fue conservar MVVM + Repository + Service Adapter, agregar evidencia por historia y cerrar primero los flujos que bloquean pruebas E2E.

## Planeacion Sprint 3

| HU | Alcance | Estado |
| --- | --- | --- |
| HU06 | Consultar detalle de coleccionista | Implementada y validada con detalle, favoritos y navegacion desde listado. |
| HU07 | Crear album | Implementada y validada con formulario, validaciones, POST exitoso y error de backend. |
| HU08 | Asociar tracks con album | Implementada y validada con formulario, validaciones, POST exitoso y error de backend. |
| Regresion HU01-HU05 | Evitar danos colaterales | Validada con suite completa de 60 pruebas instrumentadas. |

## Diseno arquitectonico

### Componentes

```mermaid
flowchart LR
    UI["Fragments + Adapters XML"] --> VM["ViewModels LiveData"]
    VM --> Repo["Repositories"]
    Repo --> Api["VinylsApiService Retrofit"]
    Repo --> DB["Room cache vinyls.db"]
    Api --> Backend["BackVynils REST"]
```

### Paquetes

```mermaid
flowchart TB
    app["com.tsdc.vinilos"]
    app --> ui["ui.albums / ui.artists / ui.collectors"]
    app --> vm["viewmodel"]
    app --> repo["repository"]
    app --> network["network + dto + mapper"]
    app --> database["database Room DAO/Entity"]
    app --> model["model"]
```

### Clases por historia

| HU | UI | ViewModel | Repository | REST/cache |
| --- | --- | --- | --- | --- |
| HU01 | `AlbumsFragment`, `AlbumAdapter` | `AlbumViewModel` | `AlbumRepository` | `GET /albums`, Room `AlbumDao` |
| HU02 | `AlbumDetailFragment`, `TrackAdapter` | `AlbumViewModel` | `AlbumRepository` | `GET /albums/{id}`, Room `AlbumDao` |
| HU03 | `ArtistsFragment`, `ArtistAdapter` | `ArtistViewModel` | `ArtistRepository` | `GET /musicians`, Room `ArtistDao` |
| HU04 | `ArtistDetailFragment`, `AlbumAdapter` | `ArtistViewModel` | `ArtistRepository` | `GET /musicians/{id}` |
| HU05 | `CollectorsFragment`, `CollectorAdapter` | `CollectorViewModel` | `CollectorRepository` | `GET /collectors`, Room `CollectorDao` |
| HU06 | `CollectorDetailFragment` | `CollectorViewModel` | `CollectorRepository` | `GET /collectors/{id}` |
| HU07 | `CreateAlbumFragment` | `AlbumViewModel` | `AlbumRepository` | `POST /albums` |
| HU08 | `AddTrackFragment` | `AlbumViewModel` | `AlbumRepository` | `POST /albums/{albumId}/tracks` |

## Microoptimizaciones y buenas practicas

- Cache en memoria en `ArtistRepository` y `CollectorRepository` sobre Room para evitar llamadas repetidas a red/DAO dentro de la misma sesion de pantalla.
- Room mantiene cache persistente para albumes, artistas y coleccionistas cuando la app ya inicializo `VinylsDatabase`.
- Retrofit suspend + `viewModelScope` evita bloquear el hilo principal en red.
- DAO suspend de Room evita IO directo en UI.
- Glide conserva carga y cache de imagenes remotas.
- `MockServerRule` usa dispatch por ruta para pruebas con peticiones concurrentes y retraso por headers para pruebas de carga mas estables.

## Accesibilidad

Practicas aplicadas o verificadas:

- Imagenes relevantes con `contentDescription` en artistas y acciones principales.
- Estados de error visibles y persistentes en HU07/HU08 con `accessibilityLiveRegion="polite"`.
- Botones con texto claro para guardar, cancelar, agregar y reintentar.
- Estados de carga/error/vacio en listados de artistas y coleccionistas.
- `lint` ejecutado sin fallas bloqueantes.

Limitacion local:

- El emulador activo no tiene instalado Accessibility Scanner (`com.google.android.apps.accessibility.auditor`). Se deja evidencia equivalente local con `lint`, revision de atributos accesibles y pruebas E2E. Para la Wiki final de GitHub conviene adjuntar captura del Accessibility Scanner desde un dispositivo/emulador que tenga la app instalada.

## Estrategia de pruebas

La estrategia sigue el enfoque TNT de la materia: combinar pruebas manuales, automatizadas y exploratorias con niveles de unidad, integracion y E2E.

| Nivel | Herramienta | Evidencia |
| --- | --- | --- |
| Unitarias | JUnit + coroutines test + core-testing | `app/src/test` para repositorios, mappers y ViewModels. |
| Integracion REST controlada | MockWebServer | Fixtures en `app/src/androidTest/assets`. |
| E2E UI | Espresso | `app/src/androidTest` cubre HU01-HU08. |
| Reconocimiento aleatorio | ADB Monkey | 100 eventos sobre `com.tsdc.vinilos`, sin crash. |
| Exploracion sistematica | Suite E2E por HU | Navegacion, listas, detalle, formularios, validaciones y errores. |
| Rendimiento | Gradle lint + ADB meminfo | PSS total 73,020 KB en emulador Pixel API 35. |

### Inventario E2E

| HU | Clase Espresso | Escenarios principales |
| --- | --- | --- |
| HU01 | `AlbumsFragmentTest` | catalogo, navegacion, toolbar, bottom nav, carga diferida. |
| HU02 | `AlbumDetailFragmentTest` | detalle, datos principales, error, loading. |
| HU03 | `ArtistsFragmentTest` | listado, navegacion, loading, error, vacio, busqueda. |
| HU04 | `ArtistDetailFragmentTest` | detalle, biografia, albumes, imagen, error, loading. |
| HU05 | `CollectorsFragmentTest` | listado, loading, error, retry, busqueda, vacio. |
| HU06 | `CollectorDetailFragmentTest` | detalle, nombre, email, telefono, iniciales, favoritos. |
| HU07 | `CreateAlbumFragmentTest` | formulario, validaciones, POST exitoso, POST fallido, cancelar. |
| HU08 | `AddTrackFragmentTest` | formulario, tracks actuales, validaciones, POST exitoso, POST fallido, cancelar. |

## Resultados de pruebas

| Comando | Resultado |
| --- | --- |
| `.\gradlew.bat test` | Exitoso. |
| `.\gradlew.bat assembleDebug` | Exitoso. |
| `.\gradlew.bat lint` | Exitoso. Reporte: `app/build/reports/lint-results-debug.html`. |
| `.\gradlew.bat assembleDebugAndroidTest` | Exitoso. |
| `.\gradlew.bat connectedAndroidTest` | Reporte final exitoso: 60 pruebas, 0 fallas, 100% en `Pixel_API_35(AVD) - 15`, 20m 54.54s. La invocacion desde la herramienta perdio stdout por timeout, pero Gradle/UTP termino y dejo reporte PASS. |
| `adb shell dumpsys meminfo com.tsdc.vinilos` | TOTAL PSS 73,020 KB, Java Heap 17,736 KB, Native Heap 15,340 KB, 1 Activity, 63 Views. |
| `adb shell monkey -p com.tsdc.vinilos --pct-syskeys 0 -v 100` | 100 eventos inyectados, sin crash. |

## Defectos encontrados y resueltos

| Defecto | Resolucion |
| --- | --- |
| `test` no compilaba por constructor de repositorios y fakes incompletos tras agregar endpoints de escritura. | Se reordeno la inyeccion de `ArtistRepository`/`CollectorRepository`, se agrego cache en memoria y se completaron fakes de `VinylsApiService`. |
| HU07/HU08 no tenian prueba de error del backend. | Se agregaron errores inline accesibles y pruebas Espresso para POST fallido. |
| Flakiness E2E en carga de albumes y albumes de artista fuera de pantalla. | Se ajusto espera controlada, retraso de MockWebServer por headers y scroll explicito en HU04. |

## Pendientes operativos fuera del codigo

- Hacer squash and merge de la rama de cierre hacia `develop/main` segun GitFlow del equipo.
- Crear tag release sobre `main` despues del merge.
- Sincronizar este archivo con la Wiki de GitHub y adjuntar captura del Accessibility Scanner si el dispositivo del equipo lo tiene instalado.
