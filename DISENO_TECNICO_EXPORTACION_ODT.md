# Diseno tecnico: Exportacion ofimatica libre (ODT)

## 1. Objetivo
Implementar exportacion a formato ofimatico libre `ODT` sin APIs de pago, manteniendo:
- Texto del atestado como texto editable.
- Firmas manuscritas como imagen.
- Imagenes escaneadas como imagen.
- Compatibilidad con el flujo actual de abrir/compartir archivos.

## 2. Alcance y no alcance
### Alcance (MVP)
- Exportar un ODT con el contenido del atestado (plantillas JSON actuales).
- Incluir bloque de firmas (imagenes o texto de fallback).
- Incluir anexos escaneados (identidad, conducir, circulacion, ITV) como imagenes en secciones al final.
- Guardado en `filesDir/atestados/` y comparticion via `FileProvider`.

### No alcance (MVP)
- OCR de imagenes o firmas.
- Conversion PDF->ODT.
- Replicar al 100% el layout milimetrico del PDF (se prioriza legibilidad/edicion en ODT).

## 3. Principios de diseno
- **Fuente unica de datos**: reutilizar modelos/storage ya existentes.
- **Unico motor de contenido**: separar resolucion de plantillas del render (PDF/ODT).
- **Formato abierto y portable**: ODT minimo valido mediante ZIP + XML estandar OASIS.
- **No perdida de informacion grafica**: firmas y escaneos siempre como `Pictures/*`.

## 4. Arquitectura propuesta

### 4.1 Capa de dominio de exportacion
Nuevo archivo:
- `app/src/main/java/com/oscar/sincarnet/AtestadoExportModels.kt`

Modelos propuestos:
- `enum class ExportFormat { PDF, ODT }`
- `data class AtestadoExportSnapshot(...)`
  - court/person/ocurrencia/vehicle/manifestacion/inicioModal
  - firmas (`Map<PdfSignatureSlot, PdfSignatureContent<ImageBitmap>>`)
  - escaneos (`DocumentScanner`): DNI front/back, conducir front/back, circulacion back/front, ITV

Responsabilidad:
- Representar el estado completo a exportar sin acoplarse al formato destino.

### 4.2 Resolver de contenido (reutilizable PDF/ODT)
Nuevos archivos:
- `app/src/main/java/com/oscar/sincarnet/export/AtestadoTemplateResolver.kt`
- `app/src/main/java/com/oscar/sincarnet/export/AtestadoContentBlocks.kt`

Responsabilidad:
- Reusar la logica actual de `AtestadoContinuousPdfGenerator` para:
  - carga de plantillas JSON (`docs/*.json`),
  - sustitucion de placeholders,
  - ensamblado de bloques de texto semanticos (`titulo`, `parrafos`, `listas`, `secciones`).

Salida propuesta:
- `AtestadoResolvedContent` (estructura neutral) para ser renderizada por PDF o ODT.

### 4.3 Motor ODT
Nuevos archivos:
- `app/src/main/java/com/oscar/sincarnet/odt/OdtExporter.kt`
- `app/src/main/java/com/oscar/sincarnet/odt/OdtPackageWriter.kt`
- `app/src/main/java/com/oscar/sincarnet/odt/OdtXmlBuilder.kt`
- `app/src/main/java/com/oscar/sincarnet/odt/OdtImageEncoder.kt`

Responsabilidades:
- `OdtExporter`: orquestacion, recibe `AtestadoExportSnapshot` y genera `File`.
- `OdtPackageWriter`: crea ZIP ODT con entradas en orden correcto.
- `OdtXmlBuilder`: genera `content.xml`, `styles.xml`, `manifest.xml`.
- `OdtImageEncoder`: serializa `Bitmap/ImageBitmap` a `PNG/JPEG` y calcula dimensiones.

## 5. Formato ODT minimo viable
Un ODT es un ZIP con entradas especificas.

Entradas minimas:
1. `mimetype` (primera entrada, **sin compresion**):
   - `application/vnd.oasis.opendocument.text`
2. `content.xml`
3. `styles.xml`
4. `META-INF/manifest.xml`
5. `Pictures/*` (firmas y escaneos)

### 5.1 `content.xml`
Contendra:
- Titulo principal y metadatos (ej. numero de diligencias).
- Secciones del atestado (texto editable).
- Seccion de firmas:
  - imagen si existe firma manuscrita,
  - texto fallback si no existe.
- Seccion anexos escaneados:
  - cada cara como imagen insertada (`draw:frame` + `draw:image`).

### 5.2 Estilos (MVP)
- `P_Title`, `P_Heading`, `P_Body`, `P_List`.
- Un estilo de marco para imagen (`FrameImage`) con ajuste proporcional.

## 6. Estrategia de imagenes (requisito clave)
- Firmas: guardar como `PNG` (preserva trazo y transparencia).
- Escaneos: guardar como `JPEG` calidad 85 (mejor tamano) o `PNG` si se detecta muy poco color.
- Sin OCR: las imagenes se incrustan tal cual.
- Nombrado sugerido:
  - `Pictures/sign_instructor.png`
  - `Pictures/sign_secretary.png`
  - `Pictures/sign_investigated.png`
  - `Pictures/scan_identity_front.jpg`, etc.

## 7. Integracion con codigo actual

### 7.1 Punto de entrada desde UI
- `MainActivity.kt`: agregar accion "Exportar ODT" junto a PDF.
- `FirmasAtestadoScreen.kt`: extender flujo de generacion/comparticion con formato ODT.
- `DocumentScannerScreen.kt`: cuando haya anexos escaneados, incluirlos en snapshot para ODT.

### 7.2 Reutilizacion de datos existentes
- `JuzgadoAtestadoStorage`, `PersonaInvestigadaStorage`, `OcurrenciaDelitStorage`, `VehiculoStorage`, `ManifestacionStorage`.
- Estado de firmas actual (`PdfSignatureSlot -> PdfSignatureContent`).
- Estado de escaneos ya gestionado en `DocumentScannerScreen`.

### 7.3 API interna propuesta
```kotlin
internal interface AtestadoExporter {
    suspend fun export(snapshot: AtestadoExportSnapshot): File
}

internal class OdtExporter(
    private val context: Context
) : AtestadoExporter { /* ... */ }
```

## 8. Manejo de errores
Crear jerarquia simple:
- `ExportError.TemplateError`
- `ExportError.ImageEncodeError`
- `ExportError.XmlBuildError`
- `ExportError.PackageWriteError`

Comportamiento:
- Log tecnico (`Log.e`) con causa raiz.
- Mensaje de usuario claro (similar a errores PDF actuales).
- Si falla una imagen no critica, fallback a texto "Imagen no disponible" y continuar (configurable).

## 9. Rendimiento y memoria
- Procesar imagenes en `Dispatchers.IO`.
- Escalar imagenes grandes (max lado, p.ej. 2200 px) antes de incrustar.
- Escribir ZIP en streaming (`ZipOutputStream`) sin mantener todo el ODT en RAM.

## 10. Seguridad y privacidad
- Mantener salida en almacenamiento interno de app (`filesDir/atestados`).
- Compartir solo mediante `FileProvider` (sin rutas directas).
- No enviar contenido a red ni servicios externos.

## 11. Plan de implementacion por fases

### Fase 1 - Base ODT (2-3 dias)
- Crear `AtestadoExportSnapshot`.
- Implementar `OdtPackageWriter` + ODT minimo con texto fijo.
- Abrir ODT en LibreOffice para validar estructura.

### Fase 2 - Contenido real (2-4 dias)
- Extraer resolver de plantillas desde `AtestadoContinuousPdfGenerator`.
- Mapear bloques de texto al `content.xml`.

### Fase 3 - Firmas e imagenes escaneadas (2-3 dias)
- Incrustar firmas como PNG.
- Incrustar anexos escaneados como JPEG/PNG.
- Validar que no hay OCR ni conversion a texto.

### Fase 4 - Integracion UI y comparticion (1-2 dias)
- Botones/flujo de exportacion ODT.
- Apertura/comparticion con MIME ODT.

### Fase 5 - Testing y endurecimiento (2 dias)
- Tests unitarios XML/manifest.
- Test de integracion: generar ODT real y verificar entradas ZIP.

## 12. Estrategia de pruebas

### Unitarias
- Placeholders: reemplazos correctos en bloques.
- XML: escape de caracteres y estructura de nodos.
- Manifest: toda imagen declarada en `manifest.xml`.

### Integracion
- Generar ODT con datos reales mockeados.
- Verificar con `ZipFile` que existen:
  - `mimetype`, `content.xml`, `styles.xml`, `META-INF/manifest.xml`, `Pictures/*`.
- Abrir manualmente en LibreOffice y comprobar:
  - texto editable,
  - firmas y escaneos visibles como imagen.

## 13. Riesgos y mitigaciones
- **Riesgo**: divergencia de contenido PDF vs ODT.
  - **Mitigacion**: resolver comun de plantillas/datos.
- **Riesgo**: ODT invalido por detalles de ZIP/XML.
  - **Mitigacion**: tests sobre ZIP y validacion en LibreOffice.
- **Riesgo**: OOM por imagenes grandes.
  - **Mitigacion**: downscale y escritura en streaming.

## 14. Criterios de aceptacion
- Se genera archivo `.odt` sin servicios externos ni pago.
- LibreOffice abre el archivo sin reparacion.
- Texto principal del atestado es editable.
- Firmas manuscritas aparecen como imagen.
- Escaneos anexos aparecen como imagen.
- Flujo de compartir/abrir funciona igual que PDF.

