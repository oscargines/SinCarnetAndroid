# Documentación técnica — v1.68.0

## Documentos complementarios y Traspaso de Diligencias por QR

| Campo | Valor |
|-------|-------|
| **Proyecto** | SinCarnet Android |
| **Versión** | 1.68.0 (`versionCode` 9) |
| **Fecha** | 2026-12-08 |
| **Alcance** | Hub «Documentos Complementarios», acta de protección de datos, traspaso de diligencias por QR con PDF A4, punto de ocurrencia en mapa |

---

## 1. Hub «Documentos Complementarios»

Nuevo botón en **Toma de datos** (`DocumentosComplementariosAtestadoScreen`) que agrupa los
documentos que no son diligencias del atestado:

- **Derechos Datos Personales** (`DerechosDatosPersonalesScreen`): vista previa, impresión
  Zebra y generación de PDF A4 del acta de protección de datos.
- **Traspaso de Diligencias** (`TraspasoDiligenciasScreen`): flujo QR transmisor/receptor.

### Acta de protección de datos

- Plantilla: `app/src/main/assets/docs/14acta_proteccion_datos.json`. **No se modifica su
  contenido**; sus metadatos `observaciones` y `nota` se omiten siempre en la salida.
- Cuerpo impreso propio en `DocumentPrinter` (no reutiliza `buildDiligenciaBody` para no
  alterar las diligencias existentes).
- PDF A4 con `generateAtestadoContinuousPdf` mediante `ACTA_PROTECCION_DATOS_PDF_FILE_NAME`
  (`acta_proteccion_datos.pdf`).

---

## 2. Traspaso de Diligencias (QR)

### 2.1 Flujo

1. **Transmisor**: «Generar QR» muestra un único QR con número de atestado, fecha/hora de
   entrega, unidad (Datos actuantes) y las firmas del instructor y del secretario.
2. **Receptor**: «Escanear QR» lee el código con la cámara (ZXing Core 3.5.3, sin conexión
   ni Google Play Services) y vuelca los datos y las firmas recibidas.
3. Tras leer el QR se habilitan los campos del receptor y el botón **«Capturar firma»** del
   instructor/tramitador, que abre la pantalla de captura manuscrita y persiste la firma
   como PNG en `filesDir/traspaso/firma_tramitador.png` (sobrevive a reinicios de la app).
4. **«Generar PDF»** produce `TraspasoDiligencias.pdf` en A4 para abrir o compartir. **No se
   imprime en Zebra.**

### 2.2 QR

- Códec: `data/.../data/qr/TraspasoQrCodec.kt` — payload `SCTD` con 6 cadenas + firmas
  comprimidas con Deflate (`MAX_BYTES = 2300`).
- Imagen: `TraspasoQrImage.kt`. Decodificación de frames: `TraspasoQrFrameDecoder.kt`.
- Firmas recibidas: `TraspasoQrStorage.kt` (PNG por firmante).
- Tests: `TraspasoQrCodecTest.kt` (8 casos, ida y vuelta y límites).

### 2.3 PDF con el formato común

El PDF del traspaso **usa la misma plantilla y el mismo generador que el resto de
diligencias** (`AtestadoContinuousPdfGenerator`), no un dibujado a mano:

- Plantilla: `app/src/main/assets/docs/15diligencia_traspaso.json`, con los textos del
  impreso y marcadores `[[...]]` para los datos dinámicos (fecha/hora largas, unidad,
  folio, número de folios, provincia fiscal, casillas ☐/☒ y las líneas libres de anexo).
- Cabecera estándar (escudos, caja «ATESTADO NUMERO») con el **número de atestado del
  campo «Número de diligencias» de Datos Juzgado**, no el número de boletín. El número viaja
  en el QR y en el receptor se copia a `JuzgadoAtestadoData.numeroDiligencias` antes de
  generar. Migración automática del valor antiguo guardado (boletín) en la pantalla.
- Marcador nuevo estándar `[[numerodiligencias]]` en el motor de plantillas
  (`CitacionDocumentLoader.replaceCitacionPlaceholders`), frente a `[[numeroexpediente]]`,
  que sigue siendo el número de boletín.
- Nuevo parámetro opcional `extraPlaceholders: Map<String, String>` en
  `generateAtestadoContinuousPdf` (por defecto vacío, **sin cambios para otras diligencias**);
  se aplica al final, después del pase tolerante de typos, y prevalece sobre él.
- Firmas de instructor y secretario (con TIP) **entre el cuerpo y el contenido de la primera
  sección**, como en el impreso (`CitacionDocument.firmasTrasCuerpo`).
- Firma del instructor/tramitador **centrada después de todo el texto**
  (`CitacionDocument.firmaFinalTitulo` + `firmaFinal`); si aún no se ha capturado, queda el
  hueco con la etiqueta.
- Nombre de fichero: `TRASPASO_DILIGENCIAS_PDF_FILE_NAME` (`TraspasoDiligencias.pdf`).
- El generador dibujado a mano `TraspasoDiligenciasPdfGenerator.kt` se ha eliminado.

---

## 3. Punto de ocurrencia en mapa

- `MapaUbicacionScreen` (OpenStreetMap vía osmdroid) con marcador central, «Mi ubicación»,
  zoom y geocodificación inversa.
- Resultado: calle/número o carretera/PK + localidad y término municipal, trasladado a
  **Datos de la ocurrencia** mediante `ResultadoPuntoMapa` (savedStateHandle).
- `OcurrenciaDelitData` gana los campos `calle` y `numero`, con persistencia en
  `OcurrenciaDelitStorage`.
- Tests: `ResultadoPuntoMapaTest.kt`.

---

## 4. Ficheros nuevos o modificados (resumen)

| Fichero | Cambio |
|---------|--------|
| `app/src/main/assets/docs/14acta_proteccion_datos.json` | Plantilla del acta (sin cambios de contenido) |
| `app/src/main/assets/docs/15diligencia_traspaso.json` | **Nuevo**: plantilla del traspaso |
| `data/.../document/CitacionDocumentLoader.kt` | `extraPlaceholders`, `[[numerodiligencias]]`, `firmasTrasCuerpo`, `firmaFinalTitulo` |
| `data/.../pdf/AtestadoContinuousPdfGenerator.kt` | Rama plantilla 15, firmas tras cuerpo, firma final centrada, `TRASPASO_DILIGENCIAS_PDF_FILE_NAME` |
| `data/.../print/DocumentPrinter.kt` | Cuerpo y vista previa del acta de protección de datos |
| `data/.../data/qr/*` | **Nuevo**: códec, imagen y decodificador de frames QR |
| `data/.../repository/TraspasoQrStorage.kt` | **Nuevo**: firmas del QR + firma del tramitador |
| `data/.../repository/TraspasoDiligenciasStorage.kt` | **Nuevo**: formulario del traspaso |
| `domain/.../model/TraspasoDiligenciasData.kt` | **Nuevo**: modelo del traspaso |
| `presentation/.../TraspasoDiligenciasScreen.kt` | **Nuevo**: pantalla transmisor/receptor |
| `presentation/.../DocumentosComplementariosAtestadoScreen.kt` | **Nuevo**: hub de documentos |
| `presentation/.../DerechosDatosPersonalesScreen.kt` | **Nuevo**: pantalla del acta |
| `presentation/.../MapaUbicacionScreen.kt` / `PuntoMapa.kt` | **Nuevo**: mapa y punto georreferenciado |
| `presentation/.../MainViewModel.kt` | Generación de PDFs del acta y del traspaso, firma persistente |
| `app/build.gradle.kts` | `versionName` 1.68.0, `versionCode` 9 |

---

## 5. Pendiente / notas

- La firma del instructor/tramitador no viaja en el QR: se captura siempre en el dispositivo
  receptor (decisión de diseño v1).
- Las firmas del QR viajan sin cifrar; la opción de clave compartida queda comentada, sin
  decidir.
- `14acta_proteccion_datos.json` conserva su `[[numeroexpediente]]` (boletín) a propósito.
