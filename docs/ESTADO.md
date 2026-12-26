# Estado del proyecto frente al prompt maestro (Fases 1, 2 y 3A)

Leyenda: **Hecho** · **Parcial** · **Pendiente (fase)** · **Límite de Readium**
Nada de esto se ha probado con un conjunto amplio de libros reales; "hecho" significa implementado y revisado en el código.

## Principios
| Requisito | Estado |
|---|---|
| Funciona sin conexión, sin cuentas, sin servidores, sin publicidad, sin telemetría | Hecho (el manifiesto no declara permiso de Internet) |
| No modifica los documentos originales | Hecho (solo lectura; la exportación escribe en un archivo nuevo elegido por el usuario) |
| Almacenamiento por referencia (SAF, permiso persistente verificado) | Hecho |
| Referencias rotas: no se pierde progreso ni anotaciones, se puede volver a vincular | Hecho |

## Biblioteca
| Requisito | Estado |
|---|---|
| Cuadrícula y lista, portadas, progreso, formato, estado de lectura | Hecho (portadas y metadatos se extraen en segundo plano tras importar) |
| Categorías: Todos, Leyendo, Recientes, Sin empezar, Terminados, Favoritos | Hecho |
| Categoría Colecciones | Pendiente (Fase 4) |
| Búsqueda por título, autor, editorial, ISBN y nombre de archivo (sin distinguir acentos) | Hecho (ISBN solo si el libro lo declara) |
| Filtros: formato, autor, estado, favoritos | Hecho |
| Filtros: colección, fecha de incorporación | Pendiente (Fase 4) |
| Orden por título, autor, fecha, última lectura, progreso | Hecho |
| Orden personalizado | Pendiente (Fase 4) |
| Acciones: abrir, favorito, terminado, reiniciar, información, volver a vincular, quitar | Hecho |
| Acciones: añadir a colección, editar metadatos, cambiar portada | Pendiente (Fase 4) |

## Importación
| Requisito | Estado |
|---|---|
| EPUB y PDF, selección múltiple con SAF, progreso y cancelación | Hecho |
| Detección de duplicados (URI y huella del contenido) | Hecho |
| Validación por firma, archivos incompatibles, archivos corruptos (aviso al abrir) | Hecho |
| Sin bloquear el hilo principal | Hecho |

## Lector EPUB
| Requisito | Estado |
|---|---|
| Páginas / desplazamiento continuo, gestos laterales, índice, recordar posición (localizador) | Hecho |
| Barra de progreso, porcentaje, saltar a una ubicación | Hecho (barra interactiva) |
| Tema claro, oscuro, sepia, adaptación al sistema | Hecho |
| Brillo desde el lector | Hecho |
| Fuente serif/sans y otras incluidas en Readium, tamaño, interlineado, márgenes, espacio entre párrafos, justificado | Hecho |
| Ajustes globales y por libro | Hecho |
| Grosor de fuente, sangría, ancho del área de lectura, colores personalizados | Pendiente (Fase 6) |
| Fuentes TTF/OTF propias y gestor de fuentes | Límite de Readium (solo sirve fuentes incluidas en la app); se mantienen las fuentes de Readium |
| Marcadores | Hecho |
| Selección de texto: subrayar en 4 colores, notas, copiar, compartir | Hecho |
| Editar un subrayado (color, nota, eliminar) | Hecho (desde Contenido → Subrayados y desde Anotaciones) |
| Tocar un subrayado en el texto para editarlo | Pendiente (falta confirmar el evento de toque en la documentación de Readium) |
| Búsqueda en el libro (resultados por páginas, salto al resultado) | Hecho en EPUB |
| Búsqueda en PDF | Pendiente (Fase 5, junto al OCR; Readium no la ofrece para PDF) |
| Diccionario | Parcial: ofrece la palabra a las apps de diccionario instaladas en el teléfono (Android no incluye uno propio) |
| Enlaces externos dentro del EPUB | Pendiente |

## Lector PDF
| Requisito | Estado |
|---|---|
| Visualización, desplazamiento, zoom por gestos, número de página, salto directo a página | Hecho (barra interactiva) |
| Recordar última página | Hecho |
| Marcadores, índice del documento | Hecho |
| Modo doble página, ajustar al ancho/página, miniaturas, pantalla completa, historial de páginas | Pendiente (Fase 6) |
| Selección de texto, resaltados | Límite de Readium (el navegador PDF no lo admite) |
| OCR local | Pendiente (Fase 5) |

## Anotaciones
| Requisito | Estado |
|---|---|
| Centro de anotaciones: marcadores, subrayados y notas; buscar, filtrar por libro y tipo, editar, eliminar, volver a la ubicación | Hecho |
| Exportar a TXT y Markdown | Hecho |
| Filtros por tipo (marcadores, subrayados, notas) | Hecho |
| Exportar a PDF, filtro por color | Pendiente |

## Ajustes, navegación y accesibilidad
| Requisito | Estado |
|---|---|
| Cuatro secciones: Biblioteca, Actividad, Anotaciones, Ajustes | Hecho (Actividad llega en la Fase 4) |
| Ajustes: apariencia, biblioteca, almacenamiento, privacidad | Hecho |
| Ajustes: lectura, PDF, copias de seguridad, accesibilidad (apartados propios) | Pendiente (Fases 5 y 6) |
| Reducir animaciones (propio y del sistema) | Hecho |
| TalkBack: descripciones en botones de símbolo | Parcial (se revisa a fondo en la Fase 6) |
| Rotación y cierre forzado no pierden progreso ni anotaciones | Hecho (Room + DataStore) |

## Limitaciones técnicas conocidas
- Readium 3.1.1 no incluye la corrección de páginas de memoria de 16 KB (3.1.2).
- Sin controles de pantalla completa: las barras del sistema siguen visibles al leer.
