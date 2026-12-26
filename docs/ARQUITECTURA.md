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
Kotlin 2.1.20 · KSP 2.1.20-1.0.32 · AGP 8.7.2 · Gradle 8.9 · Compose BOM 2024.12.01 · Hilt 2.53.1 · Room 2.6.1 · DataStore 1.1.1 · Navigation 2.8.5 · Lifecycle 2.8.7 · compileSdk/targetSdk 35 · minSdk 26.

## Pendiente de fases siguientes
Lectores EPUB/PDF con Readium (Fase 2), anotaciones, búsqueda, fuentes (3), colecciones y estadísticas (4), OCR y copias de seguridad (5).

---

# Fase 2: lectores EPUB y PDF

## Motor de lectura: Readium Kotlin Toolkit 3.1.1
- No se desarrollan motores propios: EPUB (parseo, paginación, WebView, posiciones) y PDF (adaptador PDFium) los aporta Readium.
- **Configuración que compila (verificada en GitHub Actions):** Readium 3.1.1, Kotlin 2.1.20, KSP 2.1.20-1.0.32, AGP 8.7.2, Gradle 8.9, compileSdk/targetSdk 35, minSdk 26, con *core library desugaring* activado (lo exige Readium).
- **Por qué no la última (3.4.0):** exige Kotlin 2.4.20, Gradle 9.7 y compileSdk 37. Las 3.1.2 y posteriores piden compileSdk 36 o más. Migrar toda la cadena de herramientas se planifica en la Fase 6.
- **Consecuencia de quedarnos en 3.1.1:** no incluye la corrección de páginas de memoria de 16 KB de la 3.1.2 (solo afecta a dispositivos con ese tamaño de página; ahí podría fallar el PDF).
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

## Correcciones hechas durante la primera compilación real (Fase 2)
- Desugaring de bibliotecas del núcleo de Java activado (`isCoreLibraryDesugaringEnabled` + `desugar_jdk_libs`).
- Paquetes del adaptador PDF: `org.readium.adapter.pdfium.*` (en singular).
- `DirectionalNavigationAdapter` está en `org.readium.r2.navigator.util`.
- `Publication.cover()` y `positions()` son funciones de extensión: requieren importar `org.readium.r2.shared.publication.services.*`.

---

# Fase 3 (parte A): marcadores, anotaciones y personalización de lectura

## Qué incluye
- **Marcadores** en EPUB y PDF: botón animado en la barra superior del lector (aparece al tocar el centro). Se guardan con el localizador de Readium, no con el número de página.
- **Centro de anotaciones** (pestaña "Anotaciones"): lista de todos los marcadores con búsqueda, filtro por libro, renombrar, eliminar, abrir en su ubicación original y exportar a TXT o Markdown (archivo elegido por el usuario con SAF; sin servicios externos).
- **Personalización de lectura (EPUB):** tema, tamaño, disposición (páginas o desplazamiento), fuente (las incluidas en Readium), interlineado, márgenes, espacio entre párrafos y justificado. Se guardan **globalmente** (DataStore) o **solo para un libro** (Room, `reading_preferences`).
- **Selector de tema** rehecho como control segmentado visible (Ajustes y lector).
- Sin cambios en el esquema de Room (sigue en versión 1): las tablas de marcadores y de ajustes por libro ya existían.

## Verificado en la documentación oficial de Readium (para la parte B)
- `EpubPreferences` admite fontFamily, lineHeight, pageMargins, paragraphSpacing, textAlign y publisherStyles. Los ajustes avanzados solo se aplican con `publisherStyles = false`.
- `EpubNavigatorFragment.Configuration(selectionActionModeCallback = ...)` permite sustituir el menú de selección de texto.
- `DecorableNavigator.applyDecorations(decorations, group)` con `Decoration.Style.Highlight/Underline` dibuja subrayados.
- `SearchService.search()` devuelve un `SearchIterator` paginado (`next()` / `close()`).

## Límites reales de Readium (a tener en cuenta)
- **PDF:** el navegador PDF de Readium no admite subrayados ni selección de texto. En PDF solo habrá marcadores y notas por página.
- **Fuentes propias (TTF/OTF):** Readium solo sirve fuentes que estén dentro de los *assets* de la app (`servedAssets`). Las fuentes importadas por el usuario desde el almacenamiento no se pueden aplicar al EPUB. Alternativas: (a) incluir en el repositorio fuentes con licencia abierta en `assets/fonts/` y declararlas; (b) quedarse con las fuentes incluidas en Readium. Queda pendiente de decisión.

## Pendiente de la Fase 3 (parte B)
Subrayados y notas sobre texto seleccionado (EPUB), búsqueda dentro del libro, diccionario y gestor de fuentes (según la decisión anterior).


---

# Fase 3 (parte B): subrayados, notas, búsqueda y diccionario

## Qué incluye
- **Menú de selección propio** (EPUB): al mantener pulsado un texto aparecen Amarillo, Verde, Azul, Rosa, Nota, Diccionario, Copiar y Compartir. Sustituye al menú de selección estándar del navegador mediante `EpubNavigatorFragment.Configuration(selectionActionModeCallback)`.
- **Subrayados:** se guardan con el localizador de Readium y el texto seleccionado (tabla `highlights`), y se dibujan con la API de decoraciones (`applyDecorations`, grupo "highlights"). Las **notas** van en la tabla `annotations`, ligadas al subrayado.
- **Búsqueda en el libro** (EPUB): `Publication.search()` de Readium, con resultados por páginas; al elegir uno se va a su posición y se marca temporalmente.
- **Centro de anotaciones** con tipos (marcadores, subrayados, notas), edición de notas y exportación que incluye el texto citado y las notas.
- El esquema de Room sigue en la versión 1: las tablas ya existían.

## Límites y decisiones
- **PDF:** sin subrayados, selección de texto ni búsqueda (el navegador PDF de Readium no los ofrece). La búsqueda en PDF se abordará en la Fase 5 junto con el OCR.
- **Diccionario:** Android no trae un diccionario propio. La app envía la palabra seleccionada a las aplicaciones de diccionario instaladas (`ACTION_PROCESS_TEXT`); la app no usa Internet. Si no hay ninguna, avisa.
- **Fuentes propias:** no se implementa la importación de TTF/OTF porque Readium solo sirve fuentes incluidas en la propia app. Se mantienen las fuentes incluidas en Readium.
- **Tocar un subrayado dentro del texto** para editarlo queda pendiente: el evento de toque de decoraciones no se pudo confirmar en la documentación. Mientras tanto se editan desde "Contenido → Subrayados" o desde la pestaña Anotaciones.
