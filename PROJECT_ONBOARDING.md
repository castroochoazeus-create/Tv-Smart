# Lectura obligatoria del proyecto Tv Smart desde el inicio

Todo agente de IA nuevo debe recorrer este proyecto **de principio a fin en este orden** antes de proponer cambios, diagnosticar fallos o editar archivos. Complementa a [AGENTS.md](AGENTS.md) y [AGENT_HANDOFF.md](AGENT_HANDOFF.md).

## 1. Regla de inicio

* No supongas arquitectura, librerías ni flujos sin leer los archivos reales.
* Confirma cada dependencia y cada clase que vayas a reutilizar antes de crear código nuevo.
* No edites código mientras sigues en la fase de lectura; primero mapea el flujo completo afectado.

## 2. Orden de lectura del proyecto completo

### A. Configuración y manifiesto
1. [AGENTS.md](AGENTS.md) — reglas obligatorias de desarrollo, IPTV y alcance.
2. [AGENT_HANDOFF.md](AGENT_HANDOFF.md) — estado actual, decisiones y protocolo de relevo.
3. `settings.gradle.kts` y `gradle/libs.versions.toml` — repositorios y catálogo de versiones.
4. `app/build.gradle.kts` — SDKs (`minSdk 23`, `targetSdk 35`, `compileSdk 37`), Java 11 y dependencias activas.
5. `app/src/main/AndroidManifest.xml` — permisos (`INTERNET`, `ACCESS_NETWORK_STATE`, `WAKE_LOCK`), actividades en landscape y launcher Leanback.

### B. Punto de entrada y pantallas principales (`com.example.tvsmart`)
1. `TvSmartApplication.kt` — inicializa `ConnectionDiagnostics` y el manejador global de excepciones.
2. `SplashActivity.kt` — arranque y verificación inicial de credenciales Xtream guardadas.
3. `MainActivity.kt` y `res/layout/activity_main.xml` — pantalla principal con:
   * barra superior (búsqueda/explorar, filtros, historial/favoritos, cuenta/ajustes, notificaciones, red, pantalla/aspecto y reloj);
   * menú lateral (`rv_menu`) con secciones definidas en `util/IptvChannelsProvider.kt`;
   * vista de TV en vivo con reproductor incrustado (`player_view`) y lista de canales (`rv_channels`);
   * vista de catálogo vertical (`catalog_container` / `rv_catalog`) para Películas, Series, Kids/Anime VOD y filtro reciente;
   * vista de Destacados (`destacados_container` / `rv_destacados_movies` / `rv_destacados_series`);
   * fondo dinámico de carátula (`iv_explore_backdrop` + `explore_backdrop_scrim`);
   * reproductor de TV en vivo en pantalla completa (`fullscreen_container` / `fullscreen_player_view` / `fullscreen_osd`, inicia oculto y limpio).
4. `DetailsActivity.kt` y `res/layout/activity_details.xml` — ficha de película/serie con fondo dinámico de pantalla completa (`iv_details_screen_bg` + `details_screen_scrim`), vista previa incrustada, acciones (pantalla completa, idioma, resolución, favorito, notificaciones), temporadas/episodios y carrusel *Quizás te guste*.
5. `PlaybackActivity.kt`, `res/layout/activity_playback.xml` y `res/layout/layout_player_osd.xml` — reproductor en pantalla completa de películas y series (reutiliza `layout_player_osd.xml`, inicia con OSD oculto para reproducción limpia, guarda/reanuda progreso y soporta lista de episodios).
6. `SettingsActivity.kt` y `res/layout/activity_settings.xml` — ajustes de servidor, reproducción, apariencia, parental y diagnóstico.

### C. Reproducción IPTV (`com.example.tvsmart.player`)
1. `PlaybackSettings.kt` — preferencias compartidas (autoplay, decodificación HW/SW, buffer, calidad máxima, idioma de audio/subtítulos, aspecto, timeout).
2. `PlayerFactory.kt` — construcción centralizada de `ExoPlayer` (HTTP keep-alive, User-Agent, extractor TS tolerante, `LoadControl` adaptado a vivo/VOD, fallback de decodificador, `WAKE_MODE_NETWORK`, audio focus).
3. `PlayerRecovery.kt` — reconexión automática progresiva, alternancia `.ts`/`.m3u8` en vivo, preservación de posición en VOD y watchdog de bloqueos.
4. `TrackUtils.kt` — detección y selección real de pistas de audio, subtítulos y video, y etiquetas de calidad/audio para el OSD.

### D. Datos, red, EPG y control parental
1. `xtream/XtreamManager.kt`, `xtream/api/XtreamCodesApi.kt`, `xtream/model/*.kt` — sesión Xtream, perfiles de servidor, caché en archivo y mapeo de canales/películas/series/episodios.
2. `db/AppDatabase.kt`, `db/AppDao.kt`, `db/FavoriteEntity.kt`, `db/WatchHistoryEntity.kt` — persistencia local con `SQLiteOpenHelper` (`tvsmart.db` v2) separada por servidor.
3. `epg/EpgManager.kt`, `epg/XmltvParser.kt`, `epg/adapter/EpgScheduleAdapter.kt`, `epg/model/EpgProgramItem.kt` — guía EPG vía `get_short_epg` y XMLTV acotado en memoria.
4. `parental/ParentalManager.kt` — control parental, PIN con hash, modo Kids y detección de categorías infantiles/anime/adultos.

### E. Adaptadores, diálogos y utilidades
1. `adapter/*.kt` — `CatalogPosterAdapter`, `CategoryMenuAdapter`, `ChannelAdapter`, `ContinueWatchingAdapter`, `EpisodeAdapter`, `FavoriteAdapter`, `FeaturedBannerAdapter`, `RecommendationAdapter`, `SeasonAdapter`.
2. `dialogs/IptvDialogHelper.kt` y `res/layout/dialog_*.xml` — diálogos de la app, incluyendo `showRealtimeSearch` (`EXPLORAR` con fondo dinámico `iv_search_backdrop`), selector de categorías, favoritos/historial, EPG, PIN y login Xtream.
3. `util/*.kt` — `CategoryManager`, `ConnectionDiagnostics`, `IptvChannelsProvider`, `LegalInfo`, `NetworkDiagnostics`, `NotificationCenter`, `ThemeManager`, `UserAgentManager`.
4. `model/*.kt` — `CategoryItem`, `ChannelItem`, `MediaModels`.

### F. Recursos visuales (`app/src/main/res/`)
1. `values/colors.xml`, `values/themes.xml`, `values/dimens.xml`, `values/strings.xml`, `values/attrs.xml` — paleta y temas (`Theme.TvSmart`, `.Gold`, `.Green`, `.Cyan`).
2. `drawable/` — selectores de foco para TV, fondos de tarjetas, iconos vectoriales y `bg_backdrop_scrim.xml`.
3. `layout/` — layouts de actividades, diálogos e ítems de `RecyclerView`.

### G. Archivos heredados de plantilla (referencia)
* `MainFragment.kt`, `VideoDetailsFragment.kt`, `PlaybackVideoFragment.kt`, `CardPresenter.kt`, `DetailsDescriptionPresenter.kt`, `Movie.kt`, `MovieList.kt`, `BrowseErrorActivity.kt`, `ErrorFragment.kt` provienen de la plantilla Leanback inicial. Confirma con `find_usages` antes de asumir que forman parte del flujo activo y no los modifiques sin petición expresa.

## 3. Mapa rápido de navegación de usuario

```text
SplashActivity
  └─> MainActivity
        ├─> TV en vivo (player_view + rv_channels) ──OK/2º OK──> Pantalla completa limpia (fullscreen_container)
        ├─> Películas / Series / Kids / Anime VOD ──> catalog_container (rv_catalog) ──> DetailsActivity
        ├─> Destacados ──> destacados_container (rv_destacados_movies / series) ──> DetailsActivity
        ├─> EXPLORAR (menú) / Búsqueda (barra sup.) ──> IptvDialogHelper.showRealtimeSearch ──> DetailsActivity o TV
        └─> Cuenta / Ajustes ──> SettingsActivity

DetailsActivity
  ├─> Vista previa incrustada (details_player_view)
  ├─> Pantalla completa / Episodio ──> PlaybackActivity (limpio al iniciar)
  └─> Quizás te guste (rv_recommendations) ──> DetailsActivity
```

## 4. Validación mínima antes de terminar cualquier tarea

1. Revisar archivos modificados sin advertencias nuevas evitables ni rastros de debug/credenciales en logs.
2. Ejecutar compilación Gradle en la raíz del proyecto:
   ```powershell
   .\gradlew.bat :app:assembleDebug
   ```
3. Si hay cambios visuales o de foco en TV y no hay dispositivo conectado, indicarlo claramente en la respuesta final sin declarar la reproducción ni la UI en dispositivo como verificadas.
