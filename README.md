<div align="center">

# SinCarnet Android

### Herramienta operativa para la gestión de atestados por conducción sin permiso o licencia en vigor

[![Platform](https://img.shields.io/badge/Platform-Android%2012%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Language-Kotlin-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Version](https://img.shields.io/badge/Version-1.68.2-blue)](app/build.gradle.kts)
[![Docs](https://img.shields.io/badge/API%20Docs-Dokka%20V2-orange)](docs/api/index.html)
[![License](https://img.shields.io/badge/License-Uso%20interno-lightgrey)](#licencia-y-uso)

</div>

---

## 📦 Descarga directa

- [⬇️ Descargar último APK firmado publicado (v1.68.0)](https://raw.githubusercontent.com/oscargines/SinCarnetAndroid/main/SinCarnet_V.1.68.0.apk)

> El último APK firmado disponible para descarga directa es la versión 1.68.0. La versión 1.68.1 se prepara para su distribución mediante Google Play.

## 🛠️ Cambios implementados (última actualización)

### v1.68.2 - Estabilidad de lectura NFC y escáner CAN
- **NFC - primer intento tras instalar (error de permisos)**: se eliminó el uso de un `Tag` almacenado, que en Android queda obsoleto y lanza `SecurityException: Permission Denial: Tag is out of date`. El tag detectado ahora se entrega de forma inmediata por un canal (`NfcTagRepository`) y `NfcDniReader` clasifica los fallos en `NfcReadFailure`.
- **NFC - mensajes de error localizados**: el usuario ya nunca ve el texto crudo de una excepción; los errores se muestran con recursos de cadena (`NfcUiError`), incluido el caso "Tag caducado" (*"El documento se ha movido o retirado durante la lectura..."*).
- **NFC - sin cuelgues**: `enableNfcReaderModeForDniRead()` devuelve `NfcAvailability` (`READY`/`DISABLED`/`UNSUPPORTED`/`ERROR`); si el lector no puede activarse se avisa en el diálogo CAN y no se abre la espera. Nueva espera con timeout de 60 s que cierra la sesión y desactiva `ReaderMode`.
- **NFC - sin intent-filter**: se elimina `android.nfc.action.TAG_DISCOVERED` del manifiesto. La lectura es exclusivamente vía `ReaderMode` bajo demanda; desaparece la apertura automática de la app al acercar cualquier tag y el aviso "Launch via NFC" de Android 16.
- **Escáner CAN de cámara**: analizador de frames aislado con garantías de ciclo de vida (`ImageProxy` siempre cerrado, `isProcessing` siempre liberado, callbacks de ML Kit en el executor principal, sin bloqueos en `onDispose`, `unbind` concreto en lugar de `unbindAll`).
- **Escáner CAN - diálogos**: el diálogo del CAN ya no queda compuesto mientras la cámara está abierta (se acabaron las dos ventanas anidadas) y los errores de cámara/OCR se muestran en un panel dentro del propio diálogo, con opción de reintento o cierre manual.
- **Escáner CAN - permisos**: al denegar el permiso de forma permanente aparece "Abrir ajustes" y el permiso se revalida al volver a la app.
- **Dependencias**: CameraX actualizado de 1.4.1 a 1.6.2 (correcciones de congelamiento de preview y crashes en dispositivos recientes).
- Se establece `versionCode` 12 para la publicación en Google Play.

### v1.68.1 - Corrección de inicio en compilaciones Release
- Se corrigen en el manifiesto los nombres completos de `MainActivity` y `SinCarnetApplication` para que coincidan con el paquete real de las clases aunque el `namespace` de la aplicación sea distinto.
- Se evita que R8 elimine las clases de entrada necesarias para iniciar la aplicación desde el AAB de Google Play.
- Se establece `versionCode` 11 para la publicación en Google Play.

### v1.68.0 - Documentos complementarios y traspaso de diligencias por QR
- Nuevo hub "Documentos Complementarios" en Toma de datos, con el Acta de Protección de Datos (plantilla `14acta_proteccion_datos.json`): impresión Zebra y PDF A4 con el formato común de diligencias.
- Nueva pantalla de "Traspaso de Diligencias" con flujo QR entre dos dispositivos (transmisor/receptor) sin conexión: un único QR con número de atestado, fecha, hora, unidad y las firmas del instructor y del secretario.
- El PDF del traspaso se genera con la plantilla común (`15diligencia_traspaso.json`) y el mismo formato que el resto de diligencias: cabecera con el número de atestado (campo "Número de diligencias" de Datos Juzgado), casillas ☐/☒ de anexos y medios de envío, y bloque de firmas.
- Firmas de instructor y secretario entre el cuerpo y la primera sección; nueva firma del instructor/tramitador capturada en el dispositivo, persistente entre sesiones y dibujada centrada al final del texto.
- Nuevo marcador estándar `[[numerodiligencias]]` (número de atestado) en el motor de plantillas, frente a `[[numeroexpediente]]` (número de boletín).
- Punto de ocurrencia georreferenciado sobre mapa (OpenStreetMap) con geocodificación inversa: calle/número, carretera/PK, localidad y término municipal.
- Tests unitarios del códec QR del traspaso y del punto del mapa.

### v1.67.0 - Emparejamiento automático de impresoras y escáner CAN
- El botón "Emparejar" de la pantalla de impresoras inicia el emparejamiento Bluetooth real (`createBond`).
- Al completarse el emparejamiento, la impresora RW420/ZQ521 se valida, se guarda y queda como predeterminada automáticamente.
- Validación del modelo con reintentos tras el emparejamiento; los errores se muestran en un diálogo y se mantiene la restricción estricta a RW420/ZQ521.
- El botón "Guardar" persiste la impresora seleccionada como predeterminada.
- Nuevo escáner por cámara del CAN con OCR local (ML Kit embebido): detecta el código de 6 dígitos, lo rellena y espera confirmación del usuario.

### v1.66.2 - Actualización de distribución y corrección del campo TIP
- Nueva compilación release firmada sobre la base funcional de v1.66.1.
- El campo TIP de los actuantes ya no muestra el historial guardado y abre el teclado al pulsarlo.
- APK distribuible publicado como `SinCarnet_V.1.66.2.apk`.

### v1.65.4 - Atestado completo y exportación documental
- Flujo de generación completa con validación de documentos escaneados o declaración de inexistencia.
- Captura y persistencia de jefatura provincial, número de boletín, antecedentes y modo de envío.
- Incorporación de las diligencias de denuncias, antecedentes y remisión al PDF completo.
- Generación ordenada de portada, resumen, atestado, portada de anexos y documentos escaneados.
- Compartición y visualización del PDF completo desde la pantalla de generación.
- Layout PDF específico para portada y resumen con recursos institucionales y datos dinámicos.
- Documentación técnica ampliada en `DOCUMENTACION_ATESTADO_COMPLETO_V1.65.4.md`.

### v1.66.1 - Trazabilidad del dispositivo y control del sello
- Identificador persistente basado en `ANDROID_ID`, mostrado como `ID: XXXX` en splash y About.
- Identificador `Id XXXX` incorporado al sello institucional del PDF.
- Switch persistente para decidir si el sello se pinta en el atestado completo.
- El estado del switch se aplica a portada, diligencias y documentos escaneados.
- Documentación de certificación y comprobación en `DOCUMENTACION_ATESTADO_COMPLETO_V1.66.1.md`.

### v1.52.5 - Lectura NFC de DNIe y diagnóstico de conexión
- **Lectura DNIe corregida**: `ReaderMode` permanece activo durante toda la sesión de `IsoDep` y se desactiva al finalizar la lectura.
- **Dependencias NFC compatibles**: se utiliza `jmulticard-2.0` junto con Bouncy Castle `bcprov-jdk15on:1.50` y `bcpkix-jdk15on:1.50`, combinación necesaria porque `jmulticard-2.0` referencia `org.bouncycastle.asn1.DERObjectIdentifier`.
- **Datos DG13 completos**: el domicilio concatena `actualAddress`, `actualPopulation` y `actualProvince`, conservando también los campos individuales.
- **Reintento seguro**: cada reintento descarta el `Tag` anterior y espera una nueva detección NFC.
- **Diagnóstico**: se registran UID, tecnologías (`IsoDep`/`NfcB`), timestamps, estado de conexión, duración de PACE y cadena de excepciones sin registrar el CAN.
- **Entrada CAN**: el campo de seis dígitos utiliza teclado numérico y validación exclusiva de enteros.
- **Documentación técnica**: consultar [Guía de lectura NFC](docs/NFC_READING.md).

### v1.51.3 - Actualización denominación juzgados (LO 1/2025)
- **Denominación juzgados actualizada** según la Ley Orgánica 1/2025, de 2 de enero, de medidas en materia de eficiencia del Servicio Público de Justicia:
  - "Juzgado de Instrucción" → **Sección de Instrucción del Tribunal de Instancia**
  - "Juzgado de lo Penal" → **Sección de lo Penal del Tribunal de Instancia**
  - "Juzgado de Primera Instancia" → **Sección Civil y de Instrucción del Tribunal de Instancia**
- **Modal informativo**: Añadido aviso al abrir las pantallas de selección de juzgado (Consulta de Juzgados y Datos de Juzgado del Atestado) informando del cambio de nomenclatura con referencia a la LO 1/2025.
- **Base de datos de juzgados actualizada** con la denominación vigente de los órganos judiciales.
- **Versión en "Acerca de"**: El diálogo "Acerca de..." ahora muestra la versión de la app (Versión 1.51.3).

### v1.50.3 - Actualización de seguridad y dependencias
- **Actualización de seguridad crítica**: BouncyCastle actualizado de 1.50 a 1.78.1
  - Corrige vulnerabilidades CVE-2018-1000654, CVE-2020-15522, CVE-2020-28052
- **Protección de código**: Activado minifyEnabled y shrinkResources en builds release
  - Ofuscación de código con R8 para prevenir ingeniería inversa
- **Seguridad de red**: Añadido network_security_config.xml
  - Tráfico HTTP deshabilitado por defecto (solo HTTPS permitido)
- **Backups seguros**: Configurados backup_rules.xml y data_extraction_rules.xml
  - Datos sensibles de atestados y documentos excluidos de backups automáticos
- **Dependencias actualizadas**:
  - core-ktx: 1.10.1 → 1.15.0
  - lifecycle-runtime-ktx: 2.6.1 → 2.8.6
  - activity-compose: 1.8.0 → 1.9.3
  - compose-bom: 2024.09.00 → 2024.12.01
  - koin: 3.5.6 → 4.0.0
  - CameraX: 1.3.4 → 1.4.1
  - Play Services Location: 21.0.1 → 21.3.0
  - kotlinx-coroutines-android: 1.8.0 → 1.9.0
- **Credenciales de firma**: Rotadas contraseñas del keystore por seguridad

### v1.50.2
- Versión de app actualizada a **1.50.2**.
- **Colaboración Alcoholemia - Selección de pruebas**: cambiado RadioGroup por CheckBoxs para las pruebas de alcoholemia y drogas.
  - Permite seleccionar ambas pruebas simultáneamente.
  - Validación: al menos una prueba debe estar seleccionada para continuar.
  - Flujo de navegación encadenado cuando se seleccionan ambas: ColaboraciónAlcohol → Etilómetro → Drogas → Firmas.
- **Oficio Custodia Sangre**: nuevo documento completo de solicitud de custodia y conservación de muestras de sangre con flujo de 3 pantallas (formulario, datos siniestro con NFC, firma + generación PDF).
  - Firma del agente instructor con firma manuscrita integrada en el PDF.
  - Maquetación PDF institucional: cabecera Guardia Civil, escudos, bracket decorativo, referencias S/REF y N/REF, tabla de conductor, párrafos del oficio.
  - Fechas en formato español (ej. "04 de septiembre de 2026").
  - Campo de número de diligencia (Atestado Núm.).
- **Solicitud Custodia a Juzgado**: nuevo documento de solicitud de mandamiento judicial de requerimiento a centro sanitario con flujo de 3 pantallas.
  - Destinatario: Ilmo. Señor Magistrado - Juez del Juzgado de Instrucción.
  - Tabla de 3 columnas: Nombre y Apellidos | D.N.I. | Matrícula.
  - Párrafo con fecha de entrega del oficio al centro sanitario.
  - Generación PDF con maquetación completa replicando el modelo oficial.
- **Documentos Complementarios**: añadido botón de información con modal explicativo sobre el Título 11 (Control de Alcoholemia y Drogas).
- Corregido el botón de generación de PDF para que abra el documento directamente (FileProvider + ACTION_VIEW).
- Corregido typo en `ActaTrasladoVehiculoFirmasScreen`.

---

---

## Índice

1. [Descripción del proyecto](#1-descripción-del-proyecto)
2. [Advertencia de uso](#2-advertencia-de-uso)
3. [Funcionalidades](#3-funcionalidades)
4. [Arquitectura](#4-arquitectura)
5. [Stack tecnológico](#5-stack-tecnológico)
6. [Estructura del repositorio](#6-estructura-del-repositorio)
7. [Compilación y distribución](#7-compilación-y-distribución)
8. [Firma de la aplicación](#8-firma-de-la-aplicación)
9. [Documentación API](#9-documentación-api)
10. [Requisitos del entorno](#10-requisitos-del-entorno)
11. [Licencia y uso](#11-licencia-y-uso)

---

## 1. Descripción del proyecto

**SinCarnet** es una aplicación Android nativa desarrollada en **Kotlin** con **Jetpack Compose** que proporciona a los agentes actuantes un flujo de trabajo integral para los supuestos de conducción sin permiso o licencia en vigor.

La aplicación centraliza en un único dispositivo móvil las tareas operativas de:

- consulta de casuística normativa y jurisprudencial,
- recogida estructurada de datos del atestado,
- generación de documentación oficial en formatos **PDF** y **ODT**,
- captura de firmas manuscritas,
- escaneado de documentos identificativos,
- lectura de DNI electrónico mediante **NFC**,
- impresión directa sobre impresoras **Zebra** vía **Bluetooth**.

> El objetivo es reducir el tiempo de tramitación en campo, minimizar errores de transcripción y garantizar la consistencia formal de la documentación generada.

---

## 2. Advertencia de uso

> ⚠️ **Aviso importante**
>
> Esta aplicación es una herramienta de consulta y apoyo operativo. **No sustituye** la normativa oficial vigente, las instrucciones de servicio internas, las resoluciones judiciales ni el criterio jurídico profesional de los agentes intervinientes. Su uso queda bajo la responsabilidad exclusiva del usuario.

---

## 3. Funcionalidades

### 3.1 Consulta de casuística

El módulo de consulta implementa un árbol de decisión interactivo que cubre los supuestos más habituales:

| Rama | Descripción |
|------|-------------|
| **Pérdida de vigencia** | Permiso caducado o no renovado |
| **Suspensión judicial** | Privación cautelar o definitiva por resolución judicial |
| **Carecer de permiso** | Nunca obtuvo habilitación |
| **Casos especiales** | Permisos extranjeros, vehículos especiales, etc. |

Cada nodo del árbol devuelve una **resolución visual** con observaciones operativas, referencias normativas y recomendaciones de diligencia.

### 3.2 Generación de atestado

Flujo guiado de recogida de datos que abarca:

- datos de lugar, hora y circunstancias del hecho,
- datos de la persona investigada,
- datos del vehículo implicado,
- juzgado competente (consultado desde base de datos interna),
- datos de los funcionarios actuantes,
- firmas manuscritas de todas las partes,
- anexos de documentación escaneada.

La salida documental puede generarse como:

- **PDF** — atestado y diligencias en formato continuo o simple,
- **ODT** — con plantilla institucional y maquetación conservada.

### 3.3 Firma digital manuscrita

- Canvas interactivo para la captura de firma en pantalla táctil.
- Exportación de la firma como imagen integrada en el documento.
- Soporte de firmas múltiples (instructor, secretario, investigado).

### 3.4 Lectura NFC de DNI electrónico

- Integración con `dniedroid` para la lectura del chip del DNI-e y NIE.
- Extracción automática de datos del titular al atestado.
- Gestión del ciclo de vida de la etiqueta NFC mediante repositorio singleton.

### 3.5 Impresión Bluetooth (Zebra)

- Detección automática de impresoras Zebra emparejadas.
- Validación de modelo mediante protocolo **SGD**.
- Generación de comandos **CPCL** para impresión de diligencias.
- Política de compatibilidad configurable por modelo.

### 3.6 Escaneado de documentos

- Captura mediante **CameraX**.
- Corrección de perspectiva y recorte automático.
- Adjunto de imágenes al atestado.

---

## 4. Arquitectura

```
┌──────────────────────────────────────────────────────────┐
│                       UI Layer                           │
│  Jetpack Compose · Screens · SharedComponents · Theme    │
└───────────────────────┬──────────────────────────────────┘
                        │ State / Events
┌───────────────────────▼──────────────────────────────────┐
│                   Application Core                        │
│  MainActivity · NavigationState · DocumentPrinter        │
└──────┬────────────────┬──────────────────┬───────────────┘
       │                │                  │
┌──────▼──────┐  ┌──────▼──────┐  ┌───────▼───────┐
│  Generación │  │ Persistencia│  │   Hardware    │
│  documental │  │  (Storage)  │  │   (NFC/BT)    │
│             │  │             │  │               │
│ PDF/ODT     │  │SharedPrefs  │  │ NfcTagRepo    │
│ Generators  │  │ + SQLite    │  │ BluetoothUtils│
└─────────────┘  └─────────────┘  └───────────────┘
```

### Principios de diseño

- **Actividad única** (`MainActivity`) con navegación controlada por estado Compose.
- **Storage managers** por dominio (`ActuantesStorage`, `PersonaInvestigadaStorage`, etc.) sobre `SharedPreferences`.
- **Data sources SQLite** para juzgados y nacionalidades (`.db` assets empaquetados).
- **Repositorio NFC singleton** (`NfcTagRepository`) con gestión del ciclo de vida.
- **Generación documental separada** del modelo: `AtestadoContinuousPdfGenerator` y `AtestadoPdfGenerator`.

---

## 5. Stack tecnológico

| Componente | Tecnología | Versión |
|------------|-----------|---------|
| Lenguaje | Kotlin | JVM 11 |
| UI Toolkit | Jetpack Compose + Material 3 | BOM 2024.12.01 |
| Build System | Gradle Kotlin DSL | — |
| `minSdk` | Android 12 | API 31 |
| `targetSdk` / `compileSdk` | Android 15 | API 35 |
| Cámara | CameraX | 1.4.1 |
| Criptografía | BouncyCastle (`bcprov-jdk15on`) | 1.78.1 |
| DNI electrónico | dniedroid + jmulticard | 2.0 |
| Localización | Google Play Services Location | 21.3.0 |
| Impresión | CPCL / Zebra SDK (local AAR) | — |
| Documentación | Dokka | V2 (2.0.0) |

---

## 6. Estructura del repositorio

```text
SinCarnetAndroid/
├── app/
│   ├── build.gradle.kts          # Configuración del módulo + Dokka
│   ├── proguard-rules.pro
│   └── src/main/
│       ├── assets/               # Bases de datos SQLite y plantillas ODT
│       └── java/com/oscar/sincarnet/
│           ├── MainActivity.kt               # Orquestador principal
│           ├── DocumentPrinter.kt            # Coordinador de impresión
│           ├── AtestadoContinuousPdfGenerator.kt  # Generación PDF/ODT
│           ├── BluetoothPrinterUtils.kt      # Render CPCL + Bluetooth
│           ├── NfcDniReader.kt               # Lectura DNI-e
│           ├── data/                         # Repositorios y data sources
│           ├── model/                        # Data classes del dominio
│           ├── storage/                      # Storage managers
│           ├── ui/
│           │   ├── screens/                  # Pantallas Compose
│           │   ├── components/               # Componentes reutilizables
│           │   └── theme/                    # Color · Type · Theme
│           └── utils/                        # Utilidades transversales
├── docs/
│   └── api/                      # Documentación KDoc generada (Dokka V2)
│       └── index.html
├── keystore/
│   └── sincarnet-release.jks     # Keystore de firma release
├── SinCarnet_V.1.68.0.apk        # APK firmado publicado para descarga directa
├── build.gradle.kts              # Configuración raíz
├── settings.gradle.kts
├── gradle/
│   └── libs.versions.toml        # Version catalog
├── keystore.properties           # Credenciales de firma (no en VCS)
├── local.properties              # SDK local (no en VCS)
└── README.md
```

---

## 7. Compilación y distribución

### 7.1 Build de depuración

```powershell
./gradlew assembleDebug
```

### 7.2 Validación técnica completa

Ejecuta compilación, tests unitarios y publicación de documentación en un único paso:

```powershell
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:publishDokkaToDocs
```

### 7.3 Build de release firmado

```powershell
./gradlew assembleRelease
```

El APK firmado se genera inicialmente en:

```text
app/build/outputs/apk/release/app-release.apk
```

Para distribución directa desde GitHub, el artefacto versionado publicado en la raíz del repositorio es:

```text
SinCarnet_V.1.68.0.apk
```

> Es necesario que `keystore.properties` esté correctamente configurado con la ruta y credenciales del keystore antes de ejecutar el build de release.

La configuración y las decisiones de compatibilidad de la lectura NFC se describen en [docs/NFC_READING.md](docs/NFC_READING.md).

---

## 8. Firma de la aplicación

La configuración de firma utiliza el mecanismo estándar de Gradle con separación de credenciales:

| Fichero | Propósito |
|---------|-----------|
| `keystore/sincarnet-release.jks` | Keystore JKS con la clave de firma |
| `keystore.properties` | Alias, contraseñas y ruta del keystore (**no versionar**) |
| `app/build.gradle.kts` | Bloque `signingConfigs` que consume las propiedades |

El archivo `keystore.properties` debe excluirse del control de versiones (`.gitignore`) para proteger las credenciales de firma.

---

## 9. Documentación API

El proyecto genera documentación de la API interna mediante **Dokka V2** a partir de los comentarios **KDoc** presentes en el código fuente.

### 9.1 Cobertura documental

| Métrica | Valor |
|---------|-------|
| Archivos Kotlin documentados | 61 / 61 |
| Cobertura KDoc | **100 %** |
| Líneas de KDoc | ~2 300+ |
| Herramienta | Dokka V2 (2.0.0) |

### 9.2 Consultar la documentación

La documentación publicada y versionada en el repositorio está disponible en:

```text
docs/api/index.html
```

### 9.3 Regenerar y publicar la documentación

```powershell
# Genera HTML y copia la salida a docs/api/
./gradlew :app:publishDokkaToDocs
```

```powershell
# Solo generación local (salida en app/build/dokka/html/)
./gradlew :app:dokkaGeneratePublicationHtml
```

Tras regenerar, añadir la carpeta `docs/api/` al commit:

```powershell
git add docs/api README.md
git commit -m "docs: regenera documentación Dokka V2"
git push
```

> La carpeta `app/build/` es temporal y **no debe versionarse**.

---

## 10. Requisitos del entorno

| Requisito | Versión mínima recomendada |
|-----------|---------------------------|
| Android Studio | Hedgehog 2023.1.1+ |
| JDK | 11 (compatible con Gradle) |
| Android SDK | API 31 – 35 instaladas |
| Gradle | Según `gradle/wrapper/gradle-wrapper.properties` |
| `local.properties` | `sdk.dir` apuntando al SDK local |

---

## 11. Licencia y uso

Proyecto de **uso interno / operativo**. Cualquier reutilización, adaptación o despliegue institucional debe realizarse conforme a la normativa aplicable y a las políticas internas del organismo correspondiente.

---

<div align="center">

**SinCarnet Android** · v1.51.3 · API 31–35 · Kotlin · Jetpack Compose

</div>
