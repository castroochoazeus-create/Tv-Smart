# Guía de relevo entre agentes de IA (Handoff)

Usa este archivo cada vez que cambies de agente o inicies una sesión nueva de desarrollo en **Tv Smart**.

## 1. Lectura obligatoria antes de modificar código

1. Lee [AGENTS.md](AGENTS.md) completo y aplica todas sus directrices.
2. Lee [PROJECT_ONBOARDING.md](PROJECT_ONBOARDING.md) y sigue su secuencia de lectura del proyecto desde el inicio.
3. Revisa la sección **Estado actual** de este archivo para no repetir ni romper trabajo existente.

## 2. Reglas de continuidad

* **Sin Git activo:** esta carpeta actualmente no es un repositorio Git. No asumas que existe `git diff` o `git checkout` para revertir cambios; haz ediciones pequeñas, precisas y verifica antes de guardar.
* **Conserva cambios existentes:** no sobrescribas pantallas, utilidades, textos o configuraciones que no estén en la petición actual.
* **Reproducción Media3:** usa siempre `PlayerFactory` y `PlayerRecovery` con Jetpack Media3 (ExoPlayer). No agregues otros motores de reproducción sin necesidad técnica concreta.
* **Un solo decodificador de video activo:** los TV box suelen congelarse con dos `SurfaceView` o dos `ExoPlayer` activos a la vez. Mantén el patrón `stop()` en `onPause()` de `MainActivity`, liberación de vista previa antes de abrir `PlaybackActivity` y `PlayerView.switchTargetView(...)` para pantalla completa en vivo.
* **Controles TV / D-pad:** verifica navegación con flechas, `OK/CENTER`, `BACK` y estados de foco visibles.
* **Privacidad en logs:** nunca escribas URLs completas, credenciales, contraseñas ni tokens del proveedor en logs ni en este documento.
* **Validación honesta:** ejecuta el build Gradle correspondiente y reporta explícitamente cualquier prueba en dispositivo físico/emulador que no se haya realizado.

## 3. Protocolo al entregar el trabajo a otro agente

Antes de cerrar una sesión larga o cambiar de agente, actualiza la sección **Estado actual** con:

* **Objetivo completado:** resumen breve y exacto de lo cambiado.
* **Archivos tocados:** lista de archivos creados/modificados y el motivo puntual.
* **Decisiones técnicas clave:** comportamiento acordado con el usuario que no deba revertirse.
* **Pendientes / riesgos:** tareas abiertas, dudas o advertencias conocidas.
* **Última validación:** comando Gradle ejecutado, resultado real y si se probó o no en dispositivo.

## 4. Plantilla para iniciar el nuevo agente

```text
Antes de proponer o editar código:
1. Lee AGENTS.md completo.
2. Lee PROJECT_ONBOARDING.md y recorre el proyecto desde el inicio.
3. Lee AGENT_HANDOFF.md y respeta el estado actual y las decisiones tomadas.
4. No modifiques funciones fuera del alcance pedido.

Nueva tarea: <describe aquí la petición concreta>
```

---

## 5. Estado actual

* **Arquitectura:** Android TV en Kotlin con Views/XML, Leanback, Glide `4.16.0`, Media3 ExoPlayer `1.3.1`, Retrofit/OkHttp/Gson, corrutinas y `SQLiteOpenHelper` (`tvsmart.db` v2). `minSdk = 23`, `targetSdk = 35`, `compileSdk = 37`, Java 11, AGP `9.5.0`.
* **Cambios recientes aplicados:**
  * Fondos dinámicos con la carátula/fondo del elemento navegado en:
    * `MainActivity` (catálogo de Películas/Series/Kids/Anime y vista Destacados) usando `iv_explore_backdrop` + `explore_backdrop_scrim` (`res/drawable/bg_backdrop_scrim.xml`).
    * Diálogo **EXPLORAR** (`IptvDialogHelper.showRealtimeSearch` / `dialog_search_realtime.xml`) usando `iv_search_backdrop` + `search_backdrop_scrim`.
    * `DetailsActivity` (`activity_details.xml`) usando `iv_details_screen_bg` + `details_screen_scrim`; muestra la carátula del título actual y cambia dinámicamente al enfocar tarjetas de *Quizás te guste*.
  * Callbacks opcionales de foco (`onItemFocused` / `onChannelFocused`) añadidos en `CatalogPosterAdapter`, `FeaturedBannerAdapter`, `RecommendationAdapter` y `ChannelAdapter` (compatibles con llamadas previas).
  * Reproductores en pantalla completa limpios al iniciar:
    * `activity_main.xml` (`fullscreen_osd`) y `activity_playback.xml` (`playback_osd`) inician con `android:visibility="gone"`.
    * `MainActivity.toggleFullscreen(true)` y `PlaybackActivity.onCreate()` llaman a `hideOsd()` en lugar de `showOsd()`. Los controles siguen disponibles bajo demanda con `OK/MENU` o toque en pantalla y se ocultan automáticamente.
  * Pantalla completa de TV en vivo (`MainActivity.kt`, `activity_main.xml` y `layout_live_channels_panel.xml`):
    * `OK` abre una barra lateral flotante con la lista de canales de la cola en reproducción; el D-pad navega por la lista, `OK` cambia de canal y `Atrás`/`◄` la cierran.
    * La barra se oculta automáticamente tras 6 segundos sin actividad ni cambio de foco del control.
    * Dentro de la barra de canales, `◄` abre a la izquierda la barra flotante de categorías de TV en vivo (`LiveCategoryAdapter`) y desplaza la lista de canales a su derecha; `OK` sobre una categoría recarga la lista de canales y `►`/`Atrás` vuelven a la lista de canales. Se conserva la última categoría enfocada y la categoría activa (`last_live_category_id`).
    * Se restauraron `PlaybackActivity.kt` y `activity_playback.xml` a su versión funcional anterior (VOD) tras una edición defectuosa.
  * Documentación creada: `AGENT_HANDOFF.md`, `PROJECT_ONBOARDING.md`, `README.md` y `LICENSE.md`.
  * Actualizaciones automáticas desde GitHub (OTA + CI/CD):
    * `app/build.gradle.kts` y `gradle.properties`: `buildConfig = true`, campos `GITHUB_OWNER` y `GITHUB_REPO` (`Tv-Smart` por defecto, autodetectados en GitHub Actions y configurables en `gradle.properties`), configuración opcional de firma `release` mediante variables de entorno y dependencia `junit` para pruebas unitarias.
    * `update/GitHubUpdateManager.kt`, `res/xml/file_paths.xml` y `AndroidManifest.xml` (`REQUEST_INSTALL_PACKAGES` + `FileProvider`): consulta GitHub Releases (`/repos/{owner}/{repo}/releases/latest`), compara versiones semánticas, descarga el `.apk` con progreso en `cacheDir/updates/` y lanza el instalador (pidiendo permiso de orígenes desconocidos en Android 8+ si falta).
    * `IptvDialogHelper.showAppUpdateDialog(...)`: diálogo TV navegable con D-pad, notas de versión, barra de progreso y opción de omitir versión.
    * `MainActivity.kt` y `SettingsActivity.kt` / `activity_settings.xml`: comprobación automática al iniciar (cada 6 h, configurable) y botones manuales en **Ajustes → Acerca de**. Se retiraron las interfaces huérfanas `ChannelNavigator, MediaLoader` de la declaración de `MainActivity` porque no existían en el proyecto e impedían compilar.
    * Workflows `.github/workflows/android-ci.yml` y `.github/workflows/release.yml`, además de `.gitignore` ampliado (`.gradle-user/`, `*.apk`, `*.jks`, `*.keystore`, `app/release/`).
  * Corrección de imagen y calidad HD / H.265 en canales en vivo:
    * Nuevo selector opaco `res/drawable/bg_player_card_selector.xml` (`#FF000000` interior, borde de foco blanco/dorado) en `player_card_container` (`activity_main.xml`) para eliminar el fondo blanco translúcido (`#33FFFFFF`) de `bg_channel_item_selector` detrás del `SurfaceView`.
    * `app:shutter_background_color="@color/black"` y `setShutterBackgroundColor(Color.BLACK)` en `activity_main.xml`, `activity_playback.xml`, `activity_details.xml`, `MainActivity.kt` y `PlaybackActivity.kt`.
    * `MainActivity.applyAspect()` y `activity_main.xml` usan el modo de ajuste (`RESIZE_MODE_FIT` por defecto) sin estirar en vista previa.
    * `PlayerFactory.kt`: `DefaultTrackSelector` con `setViewportSizeToPhysicalDisplaySize`, `DefaultBandwidthMeter` con estimación inicial de `15 Mbps` para arrancar streams adaptativos en HD/FHD, `MediaCodecSelector` que ahora sí respeta `PlaybackSettings.isHwDecode` (priorizando HW o SW con fallback), y preferencia automática de códec **H.265 (HEVC)** con respaldo **H.264** solo cuando el hardware lo soporta (o si se permite decodificación SW).
    * `PlaybackSettings.kt`, `activity_settings.xml`, `strings.xml` y `SettingsActivity.kt`: ajuste **Priorizar Códec H.265 (HEVC)** (`row_prefer_hevc` / `sw_prefer_hevc`, activo por defecto) y etiqueta `Auto (Máxima HD / H.265)`.
    * `TrackUtils.kt`: etiqueta de códec (`H.265`, `H.264`, `AV1`, `VP9`, `MPEG-2`) en insignia OSD y selector de pistas de video ordenado de mayor a menor calidad.
* **Pendientes / notas:**
  * Las clases de plantilla Leanback (`MainFragment.kt`, `VideoDetailsFragment.kt`, `PlaybackVideoFragment.kt`, `CardPresenter.kt`, `DetailsDescriptionPresenter.kt`, `Movie.kt`, `MovieList.kt`, `BrowseErrorActivity.kt`, `ErrorFragment.kt`) siguen en el proyecto; no tocarlas salvo petición expresa.
  * `gradle/libs.versions.toml` declara dependencias de Room, pero `app/build.gradle.kts` no las usa y la persistencia real está en `db/AppDatabase.kt` con `SQLiteOpenHelper`.
  * Repositorio configurado en `gradle.properties` y `app/build.gradle.kts`: `castroochoazeus-create/Tv-Smart`. Para firma estable entre releases OTA, configurar `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` y `KEY_PASSWORD` en GitHub Secrets.
* **Validación:** `:app:testDebugUnitTest` (8 pruebas en `GitHubUpdateManagerTest` y `PlayerFactoryTest`, 8 aprobadas, 0 omitidas, 0 fallidas) y `:app:assembleDebug` ejecutados tras los últimos cambios con resultado exitoso. Pendiente validación visual de color/calidad HD/H.265 en dispositivo Android TV / emulador (la calidad final depende también de la fuente que entregue el proveedor IPTV).
