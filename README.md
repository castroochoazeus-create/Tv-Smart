# Smart IPTV Player (Tv Smart)

Aplicación Android TV / Google TV en Kotlin para reproducir contenido IPTV mediante **Xtream Codes API** y guía **EPG (XMLTV)**, impulsada por **Jetpack Media3 (ExoPlayer)** y diseñada para navegación completa con control remoto (D-pad / OK / Atrás).

---

## Características principales

- **TV en vivo:** reproductor incrustado con transición fluida a pantalla completa (`PlayerView.switchTargetView`), cambio rápido de canales, barra lateral de canales y categorías en vivo, recuperación automática (`PlayerRecovery`) y alternancia de flujo `.ts` / `.m3u8`.
- **Catálogo VOD:** secciones de Películas, Series, Kids, Anime y Destacados con fondos dinámicos, vista de detalles (`DetailsActivity`) con temporadas, episodios, recomendaciones y reanudación de progreso.
- **Reproductor dedicado (`PlaybackActivity`):** OSD limpio bajo demanda, selección de pistas de audio, subtítulos, calidad/resolución y relación de aspecto.
- **Búsqueda en tiempo real (`EXPLORAR`):** búsqueda instantánea sobre canales y catálogo VOD.
- **Guía EPG:** programación actual y próxima desde `get_short_epg` y XMLTV.
- **Control parental y perfiles múltiples:** PIN de seguridad, modo Kids, clasificación máxima y gestión independiente de favoritos e historial por servidor en SQLite (`tvsmart.db`).
- **Diagnóstico de red y apariencia:** prueba de conectividad (módem/Internet/servidor), selección de `User-Agent`, temas de color y formato de reloj.
- **Actualizaciones automáticas (OTA) desde GitHub:** comprobación automática al iniciar y comprobación manual desde **Ajustes → Acerca de**, descarga con barra de progreso e instalación directa del `.apk` en Android TV.

---

## Requisitos técnicos

- **Lenguaje:** Kotlin (Java 11 bytecode target)
- **Android SDK:** `minSdk 23` · `targetSdk 35` · `compileSdk 37`
- **Build:** Gradle `9.8.2` · Android Gradle Plugin `9.5.0` · JDK `25`
- **Motor multimedia:** `androidx.media3` (ExoPlayer `1.3.1`)

---

## Compilación local

```powershell
# Compilar APK debug
.\gradlew.bat :app:assembleDebug

# Ejecutar pruebas unitarias
.\gradlew.bat :app:testDebugUnitTest
```

---

## Configuración de actualizaciones automáticas desde GitHub

El proyecto incluye el gestor [`GitHubUpdateManager.kt`](app/src/main/java/com/example/tvsmart/update/GitHubUpdateManager.kt) y dos flujos de GitHub Actions:

- [`.github/workflows/android-ci.yml`](.github/workflows/android-ci.yml): ejecuta pruebas unitarias y compilación debug en cada `push` o `pull_request` hacia `main`/`master`.
- [`.github/workflows/release.yml`](.github/workflows/release.yml): compila el `.apk` y crea automáticamente un **GitHub Release** cada vez que publicas un tag con formato `v*` (por ejemplo `v2.2.0`).

### 1. Repositorio configurado

El repositorio oficial ya está configurado en [`gradle.properties`](gradle.properties) y [`app/build.gradle.kts`](app/build.gradle.kts):

```properties
github.owner=castroochoazeus-create
github.repo=Tv-Smart
```

> En las compilaciones generadas automáticamente por **GitHub Actions**, `GITHUB_OWNER` y `GITHUB_REPO` también se detectan automáticamente a partir de las variables del repositorio (`GITHUB_REPOSITORY_OWNER` y `GITHUB_REPOSITORY`).

### 2. Configurar firma del APK en GitHub Secrets (recomendado para OTA)

Android TV exige que una actualización esté firmada con el **mismo certificado** que la versión instalada. En tu repositorio de GitHub (`castroochoazeus-create/Tv-Smart`) ve a **Settings → Secrets and variables → Actions** y agrega estos secretos:

| Secreto | Descripción |
| :--- | :--- |
| `KEYSTORE_BASE64` | Archivo `.jks` / `.keystore` codificado en Base64 |
| `KEYSTORE_PASSWORD` | Contraseña del keystore |
| `KEY_ALIAS` | Alias de la clave de firma |
| `KEY_PASSWORD` | Contraseña de la clave |

En PowerShell puedes convertir tu keystore a Base64 con:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("ruta\a\tu-release.jks")) | Set-Clipboard
```

*(Si aún no configuras los secretos de firma, el workflow publicará un APK `debug` para pruebas iniciales).*

### 3. Publicar una nueva versión

1. Actualiza `versionCode` y `versionName` en [`app/build.gradle.kts`](app/build.gradle.kts) (ejemplo: `versionCode = 3`, `versionName = "2.2.0"`).
2. Haz commit de tus cambios y crea un tag con la misma versión:
   ```powershell
   git add .
   git commit -m "Release v2.2.0"
   git tag v2.2.0
   git push origin main --tags
   ```
3. GitHub Actions compilará el `.apk` y lo adjuntará al Release `v2.2.0`. La app instalada en el televisor detectará la nueva versión al iniciar o desde **Ajustes → Acerca de → Actualizaciones desde GitHub**.

---

## Subir el proyecto por primera vez a GitHub

```powershell
git init
git branch -M main
git add .
git commit -m "Initial commit: Smart IPTV Player"
git remote add origin https://github.com/castroochoazeus-create/Tv-Smart.git
git push -u origin main
```

---

## Licencia y aviso legal

Este proyecto está protegido bajo licencia propietaria (**Todos los derechos reservados**). Consulta el archivo [LICENSE.md](LICENSE.md) para más detalles.

**Smart IPTV Player** es únicamente un reproductor multimedia y no provee ni aloja contenido audiovisual.
