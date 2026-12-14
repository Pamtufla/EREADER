# Arquitectura (Fase 1)

## Capas (un solo módulo Gradle, paquetes estrictos)
- `domain/`: modelos, interfaces de repositorio y casos de uso. Kotlin puro, sin dependencias de Android (las URIs viajan como String).
- `data/`: Room (`local/db`), DataStore (`local/prefs`), Storage Access Framework (`storage`) e implementaciones de repositorio.
- `presentation/`: ViewModels (Hilt) y pantallas Compose por sección (biblioteca, ajustes, navegación).
- `ui/`: sistema de diseño (tokens, tipografía, motion, componentes propios).
- `di/`: módulos de Hilt.

Regla de dependencias: presentation → domain ← data. `domain` no conoce a nadie.

## Decisiones
- **Almacenamiento por referencia:** solo se guarda la URI, un permiso persistente (verificado de verdad) y una huella (tamaño + SHA-256 de los primeros 256 KB). Nunca se copia ni se modifica el original. Android limita los permisos persistentes (128 en versiones antiguas, 512 desde Android 11).
- **Formato por firma:** PDF por `%PDF-`; EPUB por firma zip + extensión/MIME `.epub`. La validación profunda del EPUB llega con el motor de lectura.
- **Archivo no disponible:** el registro, el progreso y las anotaciones se conservan; la biblioteca lo marca y se puede volver a vincular (solo se acepta un archivo con la misma huella).
- **Quitar de la biblioteca:** borra el registro y, en cascada, su progreso y anotaciones. Siempre con confirmación y sin tocar el archivo.
- **Room v1** con todo el esquema previsto; sin migración destructiva. Los esquemas se exportan a `app/schemas` (el workflow los sube como artefacto `room-schemas` para guardarlos en el repositorio).
- **Sin Internet:** el manifiesto no declara el permiso INTERNET. `allowBackup="false"` evita copias automáticas a la nube de Google; las copias propias llegan en la Fase 5.
- **Un solo módulo por ahora:** reduce el riesgo de compilar sin Android Studio; la separación por paquetes permite extraer módulos más adelante.

## Versiones (comprobadas en las publicaciones oficiales de cada proyecto)
Kotlin 2.0.21 · KSP 2.0.21-1.0.28 · AGP 8.7.3 · Gradle 8.9 · Compose BOM 2024.12.01 · Hilt 2.53.1 · Room 2.6.1 · DataStore 1.1.1 · Navigation 2.8.5 · Lifecycle 2.8.7 · compileSdk/targetSdk 35 · minSdk 26.

## Pendiente de fases siguientes
Lectores EPUB/PDF con Readium (Fase 2), anotaciones, búsqueda, fuentes (3), colecciones y estadísticas (4), OCR y copias de seguridad (5).

---

# Fase 2: lectores EPUB y PDF

## Motor de lectura: Readium Kotlin Toolkit 3.0.3
- No se desarrollan motores propios: EPUB (parseo, paginación, WebView, posiciones) y PDF (adaptador PDFium) los aporta Readium.
- **Por qué 3.0.3 y no la última (3.4.0):** la 3.4.0 exige Kotlin 2.4.20, Gradle 9.7 y compileSdk 37; las 3.1 a 3.3 piden Kotlin 2.1+ y compileSdk 36+. Migrar toda la cadena de herramientas (AGP, Kotlin, Hilt, KSP, Room, Compose) sin poder compilar en local es un riesgo grande. La 3.0.x se compila con Kotlin 1.9.24 / Gradle 8.6 / compileSdk 34 como mínimos, por lo que encaja con Kotlin 2.0.21, AGP 8.7.3 y compileSdk 35.
- **Consecuencias de quedarnos en 3.0.3:** (1) sin la corrección de las páginas de memoria de 16 KB de la 3.1.2 (solo afecta a dispositivos que usen ese tamaño de página; en ellos podría fallar el PDF); (2) sin mejoras posteriores (giro de página animado, etc.). Hay que planificar la migración de la cadena de herramientas en la Fase 6.
- **Al migrar a Readium 3.4 o superior:** los localizadores de PDF guardados cambian (la posición se corrigió en una página); hay que migrarlos con `Publication.migrateLegacyPdfiumLocator()`.

## Cómo se integra
- `data/reader/ReaderEngine`: abre el libro directamente desde su URI (SAF), sin copiarlo.
- `reader/`: ViewModel (carga, metadatos, guardado de progreso), pantalla del lector y anfitriones de los navegadores (Fragments dentro de Compose mediante `AndroidViewBinding`).
- `MainActivity` pasa a `FragmentActivity` y no restaura fragmentos tras la muerte del proceso (los navegadores no pueden restaurarse sin su libro). El progreso está en Room.
- `android:configChanges` evita recrear la Activity al rotar.
- Progreso: se guarda el localizador de Readium en JSON (no el número de página) con un pequeño retardo, y otra vez al salir. Se escribe en un ámbito de aplicación para no perder el último guardado.
- Primera apertura de un libro: se extraen título, autor, editorial y portada reales (la portada se guarda como archivo en el almacenamiento privado).

## Límites conocidos de esta fase
- Los enlaces externos dentro de un EPUB no se abren.
- En PDF el tema solo afecta a la interfaz; las páginas conservan su aspecto original.
- Sin búsqueda, marcadores, subrayados ni selección de texto (Fase 3).
- Sin barra para saltar a una posición arbitraria: se navega con el índice, los bordes de la pantalla y el desplazamiento.
- Nada de esto se ha probado todavía con libros reales.
