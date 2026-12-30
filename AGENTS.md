# Instrucciones del proyecto Smart TV

Lee y aplica estas directrices en todo momento y antes de cada cambio en el proyecto.

## Enfoque de desarrollo

* Actúa como desarrollador Android senior: investiga el flujo existente, identifica la causa raíz y sigue los patrones del proyecto.
* Haz cambios pequeños y precisos, limitados a lo necesario para la petición. No modifiques otras funciones, pantallas o dependencias sin necesidad directa o indicación del usuario.
* Conserva los cambios existentes del usuario. Mantén el código Kotlin idiomático, completo y consistente con la arquitectura actual.
* No dejes rastros de IA, texto de planificación, comentarios redundantes, código provisional ni implementaciones a medias. Añade comentarios solo cuando aclaren una decisión no obvia.
* No introduzcas errores, advertencias nuevas, regresiones, fugas de recursos ni fallos de ciclo de vida. Ejecuta las comprobaciones Gradle pertinentes y comunica con claridad cualquier validación que no se haya podido completar.
* Nunca modifiques otras funciones en el proyecto si no se te solicitan y mantén sus funciones.

## Reproducción de IPTV

* Usa Jetpack Media3 (ExoPlayer) como reproductor predeterminado. No incorpies ni sustituyas motores o dependencias de reproducción sin una necesidad técnica concreta.
* Prioriza reproducción fluida y estable de canales en vivo, incluidos canales deportivos. Ajusta el buffering al tipo de contenido y a la latencia esperada: evita cortes sin introducir demoras innecesarias al iniciar o cambiar canales.
* Aprovecha la decodificación por hardware y las capacidades de audio/vídeo disponibles en el dispositivo; no fuerces códecs ni funciones que el hardware no soporte.
* Conserva la proporción de imagen sin estirarla y elige el modo de ajuste adecuado al contenido. Maneja correctamente HLS, DASH y streams progresivos cuando estén disponibles.
* Gestiona el ciclo de vida del reproductor, el audio focus y los errores de reproducción; libera los recursos al cerrar el reproductor. Mantén los controles accesibles con D-pad/OK en Android TV, Google TV y proporciona estados de foco visibles.
* No escribas en logs URLs completas, credenciales ni otros datos sensibles del proveedor.

## Alcance y validación

* Antes de añadir una función, revisa las clases y utilidades existentes y reutilízalas cuando corresponda.
* Añade dependencias solo si son necesarias; evita cambios de arquitectura o refactorizaciones no solicitadas.
* Ejecuta el build y las pruebas específicas que cubran los cambios. No declares una reproducción o validación en dispositivo como verificada si no se probó realmente.
* Siempre aplica el plan de mejoras basado en los objetivos:
* 1\. Rendimiento del reproductor IPTV:
* 
* Optimizar el buffering:
* Analizar el código en PlayerFactory.kt para ajustar los parámetros de buffering (minBuffer, maxBuffer, etc.) según el tipo de contenido (VOD vs. en vivo).
* Considerar la implementación de un sistema de buffering adaptativo que se ajuste dinámicamente a la calidad de la conexión.
* Decodificación por hardware:
* Verificar que la decodificación por hardware esté habilitada en PlayerFactory.kt y que se esté utilizando el códec adecuado para cada tipo de contenido.
* Gestión de recursos:
* Revisar PlaybackActivity.kt para asegurar que los recursos del reproductor (ExoPlayer, vistas, etc.) se liberen correctamente al cerrar la actividad.
* Calidad del código:
* Estructura y organización:
* Considerar la posibilidad de refactorizar MainActivity.kt en componentes más pequeños y específicos para mejorar la legibilidad y mantenibilidad.
* Revisar la estructura de paquetes y clases para seguir las mejores prácticas de Kotlin y Android.
* Patrones de diseño:
* Evaluar la implementación del patrón Singleton en AppDatabase.kt para asegurar que se esté utilizando correctamente y evitar posibles problemas de concurrencia.
* Considerar la utilización de patrones como MVP o MVVM para separar la lógica de la interfaz de usuario.
* Pruebas:
* Implementar pruebas unitarias y de integración para cubrir las funcionalidades críticas del reproductor, la gestión de canales y la base de datos.
* UI/UX:
* Interfaz de usuario:
* Revisar el diseño de la interfaz en MainActivity.kt y PlaybackActivity.kt para mejorar la usabilidad y la experiencia del usuario.
* Considerar la utilización de Material Design Components para una interfaz más moderna y consistente.
* Navegación:
* Optimizar la navegación entre las diferentes pantallas y secciones de la aplicación para que sea más intuitiva y fluida.
* Accesibilidad:
* Asegurar que la aplicación sea accesible para usuarios con discapacidades, siguiendo las directrices de accesibilidad de Android.
* Reproductor IPTV:
* Soporte para formatos:
* Verificar que el reproductor soporte una amplia gama de formatos de video y audio, incluyendo HLS, DASH y streams progresivos.
* Controles de reproducción:
* Mejorar los controles de reproducción en PlaybackActivity.kt para incluir funciones adicionales como avance/retroceso rápido, subtítulos, etc.
* Calidad de video:
* Implementar un sistema para seleccionar la calidad de video en función de la conexión del usuario.
* 
* Recomendaciones adicionales:
* 
* Documentación:
* Mejorar la documentación del código para facilitar su comprensión y mantenimiento.
* Actualizaciones:
* Mantener las dependencias actualizadas, especialmente las bibliotecas de reproducción de medios como ExoPlayer.
* Pruebas en dispositivos reales:
* Probar la aplicación en una variedad de dispositivos Android para asegurar su compatibilidad y rendimiento.
* 
* Archivos clave a revisar:
* 
* PlaybackActivity.kt: Lógica del reproductor y controles de reproducción.
* PlayerFactory.kt: Configuración del reproductor ExoPlayer.
* MainActivity.kt: Navegación y estructura principal de la aplicación.
* AppDatabase.kt: Gestión de la base de datos local.

