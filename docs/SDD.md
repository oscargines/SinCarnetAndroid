# SDD — Software Design Document

## SinCarnet: Arquitectura Multi-Capa Multi-Plataforma

| Campo | Valor |
|-------|-------|
| **Proyecto** | SinCarnet |
| **Versión** | 1.5 |
| **Fecha** | 2026-07-04 |
| **Estado** | Fases 1–4 completadas — Fase 5 parcial — Fase 6 iniciada (targets iOS + PlatformStorage actual) |
| **Autor** | Oscar |

---

## Tabla de Contenidos

1. [Introducción](#1-introducción)
2. [Arquitectura General](#2-arquitectura-general)
3. [Estructura de Módulos](#3-estructura-de-módulos)
4. [Responsabilidades por Capa](#4-responsabilidades-por-capa)
5. [Estrategia Multi-Plataforma (KMP + CMP)](#5-estrategia-multi-plataforma-kmp--cmp)
6. [Modelo de Datos de Dominio](#6-modelo-de-datos-de-dominio)
7. [Interfaces de Repositorio](#7-interfaces-de-repositorio)
8. [Casos de Uso](#8-casos-de-uso)
9. [Capa de Presentación: ViewModels y Estado](#9-capa-de-presentación-viewmodels-y-estado)
10. [Navegación](#10-navegación)
11. [Inyección de Dependencias (Koin)](#11-inyección-de-dependencias-koin)
12. [Consideraciones de Plataforma](#12-consideraciones-de-plataforma)
13. [Plan de Migración](#13-plan-de-migración)
14. [Estrategia de Pruebas](#14-estrategia-de-pruebas)
15. [Glosario](#15-glosario)

---

## 1. Introducción

### 1.1 Propósito

Este documento describe la arquitectura de software para la migración del proyecto **SinCarnetAndroid** a una arquitectura por capas multi-plataforma denominada **SinCarnet**. El objetivo es separar el monolito actual en componentes independientes desplegables por separado, preparando el proyecto para su expansión a iOS.

### 1.2 Alcance

- Refactorización del monolito Android en **6 módulos Gradle independientes**.
- Uso de **Kotlin Multiplatform (KMP)** + **Compose Multiplatform (CMP)** para compartir código entre Android e iOS.
- Migración de la navegación manual (`when(currentRoute)`) a **Navigation Compose** (CMP).
- Migración de dependencias manuales a **Koin** (inyección de dependencias multiplataforma).
- Mantenimiento del **100% de la funcionalidad existente** durante y después de la migración.
- Preparación arquitectónica para iOS (futuro): el código compartido estará disponible, pero la app iOS se desarrollará posteriormente.

### 1.3 Definiciones

| Término | Definición |
|---------|------------|
| **Capa** | Componente arquitectónico independiente con responsabilidad única |
| **KMP** | Kotlin Multiplatform — permite compilar código Kotlin a múltiples plataformas |
| **CMP** | Compose Multiplatform — permite compartir UI Compose entre plataformas |
| **expect/actual** | Mecanismo de KMP para declarar una función/clase en `commonMain` e implementarla por plataforma |
| **StateFlow** | Flujo reactivo de Kotlin Coroutines que emite estado a sus observadores |
| **UseCase** | Clase que encapsula una operación de negocio atómica |
| **SDD** | Software Design Document (este documento) |

---

## 2. Arquitectura General

### 2.1 Diagrama de Capas

```mermaid
graph TB
    subgraph "App Entry Points"
        APP_ANDROID[":app-android<br/>Android Application"]
        APP_IOS[":app-ios<br/>iOS App (futuro)"]
    end

    subgraph "Capa de Presentación"
        PRES[":presentation<br/>Compose Multiplatform<br/>Screens + ViewModels + Navigation"]
    end

    subgraph "Capa de Negocio"
        DOMAIN[":domain<br/>Kotlin Multiplatform<br/>Modelos + Casos de Uso + Interfaces Repo"]
    end

    subgraph "Capa de Datos"
        DATA[":data<br/>Kotlin Multiplatform<br/>Repositorios + Storages<br/>(expect/actual por plataforma)"]
    end

    APP_ANDROID --> PRES
    APP_IOS --> PRES
    PRES --> DOMAIN
    DATA --> DOMAIN

    style DOMAIN fill:#4CAF50,color:#fff
    style DATA fill:#2196F3,color:#fff
    style PRES fill:#FF9800,color:#fff
    style APP_ANDROID fill:#9C27B0,color:#fff
    style APP_IOS fill:#9C27B0,color:#fff,color:#ccc
```

### 2.2 Principios Arquitectónicos

1. **Regla de Dependencias**: Las dependencias apuntan hacia el dominio. El dominio no conoce a nadie.
2. **Inversión de Dependencias**: `:presentation` y `:data` dependen de interfaces definidas en `:domain`.
3. **Responsabilidad Única**: Cada módulo tiene una responsabilidad clara y única.
4. **Independencia de Despliegue**: Cada módulo puede compilarse, testease y versionarse de forma independiente.
5. **Independencia de Frameworks**: El dominio no depende de Android, iOS ni ningún framework externo.
6. **Testabilidad**: Cada capa se puede testear de forma aislada.

### 2.3 Regla de Dependencias entre Módulos

```mermaid
graph LR
    subgraph "App Entry Point (Android)"
        APP[":app"]
    end
    subgraph "Capa de Presentación"
        PRES[":presentation<br/>Compose + ViewModels"]
    end
    subgraph "Capa de Negocio"
        DOMAIN[":domain<br/>Modelos de dominio"]
    end
    subgraph "Capa de Datos"
        DATA[":data<br/>Storage + PDF + NFC + BT"]
    end

    APP --> PRES
    APP --> DATA
    APP --> DOMAIN
    PRES --> DATA
    PRES --> DOMAIN
    DATA --> DOMAIN

    style DOMAIN fill:#4CAF50,color:#fff
    style DATA fill:#2196F3,color:#fff
    style PRES fill:#FF9800,color:#fff
    style APP fill:#9C27B0,color:#fff
```

| Módulo | Depende de | Tipo (actual) | Tipo (objetivo KMP) |
|--------|------------|---------------|---------------------|
| `:domain` | (nada, solo Kotlin stdlib) | Kotlin JVM Library | Kotlin Library (KMP) |
| `:data` | `:domain` | Android Library | Android/iOS Library (KMP) |
| `:presentation` | `:domain` + `:data` | Android Library con Compose | Android/iOS Library (CMP) |
| `:app` | `:presentation`, `:data`, `:domain` + Koin | Android Application | — |
| `:app-android` | — | — (futuro) | Android Application |
| `:app-ios` | — | — (futuro) | iOS App |

---

## 3. Estructura de Módulos

### 3.1 Estructura de Directorios

```
SinCarnet/
├── settings.gradle.kts
├── build.gradle.kts
├── gradle/
│   └── libs.versions.toml
│
├── domain/
│   ├── build.gradle.kts
│   └── src/
│       └── commonMain/
│           └── kotlin/com/oscar/sincarnet/domain/
│               ├── model/          # Modelos de dominio
│               ├── repository/     # Interfaces de repositorio
│               └── usecase/        # Casos de uso
│
├── data/
│   ├── build.gradle.kts
│   └── src/
│       ├── commonMain/
│       │   └── kotlin/com/oscar/sincarnet/data/
│       │       ├── repository/     # Implementaciones comunes de repos
│       │       ├── mapper/         # DTO ↔ Domain mappers
│       │       └── datasource/     # Interfaces expect de data sources
│       ├── androidMain/
│       │   └── kotlin/com/oscar/sincarnet/data/
│       │       ├── repository/     # RepositoryImpl Android
│       │       ├── datasource/      # SharedPreferences, NFC, BT, Camera, SQLite
│       │       ├── pdf/            # Generadores PDF Android
│       │       ├── print/          # Impresión Bluetooth Zebra
│       │       └── document/       # Document loaders JSON
│       └── iosMain/                # (futuro)
│           └── kotlin/com/oscar/sincarnet/data/
│               ├── repository/     # RepositoryImpl iOS
│               └── datasource/     # NSUserDefaults, CoreNFC, CoreBluetooth, etc.
│
├── presentation/
│   ├── build.gradle.kts
│   └── src/
│       ├── commonMain/
│       │   └── kotlin/com/oscar/sincarnet/presentation/
│       │       ├── screens/        # 18 Composable screens
│       │       ├── components/     # SharedComponents, AboutDialog, Card
│       │       ├── viewmodel/      # ViewModels (StateFlow)
│       │       ├── uistate/        # UI state classes
│       │       ├── navigation/     # NavGraph + Route sealed class
│       │       └── theme/          # Color, Theme, Type
│       ├── androidMain/
│       │   └── ...                 # (mínimo, ajustes Android)
│       └── iosMain/
│           └── ...                 # (mínimo, ajustes iOS)
│
├── app-android/
│   ├── build.gradle.kts
│   └── src/
│       └── main/
│           ├── AndroidManifest.xml
│           ├── java/com/oscar/sincarnet/
│           │   ├── MainActivity.kt  # Minimal: setContent { App() }
│           │   ├── SinCarnetApplication.kt  # @KoinApp
│           │   └── di/
│           │       └── AndroidModule.kt  # Koin Android-specific
│           ├── assets/
│           │   ├── databases/      # juzgados.db, paises.db, dispositivos.db
│           │   ├── docs/           # JSON templates
│           │   ├── fonts/          # Calibri
│           │   ├── icons/          # Iconos
│           │   └── images/         # Escudos
│           └── res/                # strings, drawables, etc.
│
└── app-ios/                         # (futuro)
    └── SinCarnetIOS.xcodeproj
```

> **Nota sobre el estado actual (Fase 4 completada)**:
> Los módulos `:domain`, `:data` y `:presentation` están migrados a estructura KMP. `:domain` usa `kotlin("multiplatform")` con `commonMain`; `:data` y `:presentation` usan `kotlin("multiplatform")` + `com.android.library` con `androidMain` + `commonMain`. Los fuentes viven en `commonMain/` (compartido) y `androidMain/` (Android específico). `PlatformStorage` (expect/actual) abstrae `SharedPreferences` en `:data/commonMain`.

### 3.2 Configuración Gradle

#### `settings.gradle.kts`

```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "SinCarnet"
include(":domain")
include(":data")
include(":presentation")
include(":app-android")
// include(":app-ios")  // Futuro
```

#### `:domain/build.gradle.kts`

```kotlin
plugins {
    id("org.jetbrains.kotlin.multiplatform")
}

kotlin {
    androidTarget()
    iosX64()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.8.0")
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

// Configuración Android
android {
    namespace = "com.oscar.sincarnet.domain"
    compileSdk = 35
    defaultConfig {
        minSdk = 31
    }
}
```

#### `:data/build.gradle.kts`

```kotlin
plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.library")
}

kotlin {
    androidTarget()
    iosX64()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            implementation(project(":domain"))
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.8.0")
        }
        androidMain.dependencies {
            implementation("androidx.core:core-ktx:1.10.1")
            implementation("androidx.camera:camera-core:1.3.4")
            // BouncyCastle, Zebra SDK, dniedroid AAR, etc.
        }
    }
}

android {
    namespace = "com.oscar.sincarnet.data"
    compileSdk = 35
    defaultConfig {
        minSdk = 31
    }
}
```

#### `:presentation/build.gradle.kts`

```kotlin
plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.library")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    androidTarget()
    iosX64()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            implementation(project(":domain"))
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.8.0")
            // Compose Multiplatform
            implementation("org.jetbrains.compose:compose-ui:1.6.10")
            implementation("org.jetbrains.compose:compose-material3:1.6.10")
            implementation("org.jetbrains.compose:compose-navigation:1.6.10")
            // Koin
            implementation("io.insert-koin:koin-compose:3.5.6")
        }
    }
}

android {
    namespace = "com.oscar.sincarnet.presentation"
    compileSdk = 35
    defaultConfig {
        minSdk = 31
    }
    buildFeatures {
        compose = true
    }
}
```

#### `:app-android/build.gradle.kts`

```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.oscar.sincarnet"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.oscar.sincarnet"
        minSdk = 31
        targetSdk = 35
        versionCode = 1
        versionName = "1.31.00"
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }
}

dependencies {
    implementation(project(":presentation"))
    implementation(project(":data"))
    implementation(project(":domain"))
    // Koin Android
    implementation("io.insert-koin:koin-android:3.5.6")
    // Dependencias Android runtime
    implementation("org.bouncycastle:bcprov-jdk15on:1.50")
    implementation("org.bouncycastle:bcpkix-jdk15on:1.50")
}
```

---

## 4. Responsabilidades por Capa

### 4.1 `:domain` — Capa de Negocio

**Responsabilidad**: Contiene la lógica de negocio pura, los modelos del dominio, las interfaces de repositorio y los casos de uso. No tiene dependencias de Android, iOS ni de ningún framework.

| Componente | Descripción |
|------------|-------------|
| **model/** | Data classes que representan entidades del dominio (PersonaInvestigada, Vehiculo, Actuantes, etc.) |
| **repository/** | Interfaces que definen los contratos de acceso a datos (puertos de salida) |
| **usecase/** | Clases que encapsulan operaciones de negocio atómicas |

**Reglas**:
- Sin dependencias de Android (`Context`, `SharedPreferences`, etc.)
- Sin dependencias de Compose ni UI
- Testable con JUnit puro
- Todo el código en `commonMain` (sin `expect/actual`)

### 4.2 `:data` — Capa de Persistencia y Datos

**Responsabilidad**: Implementa las interfaces de repositorio definidas en `:domain`, gestionando el acceso a almacenamiento local (SharedPreferences, SQLite, archivos), hardware (NFC, Bluetooth, cámara) y generación de documentos (PDF, plantillas JSON).

| Componente | Descripción |
|------------|-------------|
| **repository/** (`androidMain`) | `PersonaInvestigadaRepositoryImpl`, `VehiculoRepositoryImpl`, etc. |
| **datasource/** (`androidMain`) | Wrappers de SharedPreferences, SQLite, NFC (DNIe), Bluetooth (Zebra), CameraX |
| **datasource/** (`iosMain`) | (Futuro) NSUserDefaults, CoreNFC, CoreBluetooth, AVFoundation |
| **pdf/** | Generadores PDF: `AtestadoPdfGenerator`, `AtestadoContinuousPdfGenerator` |
| **print/** | Impresión Bluetooth: `DocumentPrinter`, `BluetoothPrinterUtils`, `ZebraPrinterProbe` |
| **document/** | Loaders JSON: `CitacionDocumentLoader`, `ManifestacionDocumentLoader` |
| **mapper/** | Conversión DTO ↔ Modelo de Dominio |

**Reglas**:
- Toda dependencia Android vive en `androidMain`
- Toda dependencia iOS vive en `iosMain`
- `commonMain` contiene lógica compartida y declaraciones `expect`
- Las implementaciones `actual` son específicas por plataforma

### 4.3 `:presentation` — Capa de Presentación

**Responsabilidad**: Contiene toda la UI (Compose Multiplatform), los ViewModels (state holders), la navegación y el tema de la aplicación.

| Componente | Descripción |
|------------|-------------|
| **screens/** | 18 Composable screens compartidos |
| **components/** | Componentes reutilizables: `BackIconButton`, `OptionRadioRow`, `PrintIconButton`, `AboutDialog`, `PerdidaVigenciaFuntionCard` |
| **viewmodel/** | 18 ViewModels con `StateFlow<XxxUiState>` |
| **uistate/** | Data classes/selladas que representan el estado de cada pantalla |
| **navigation/** | `Route` sealed class + `NavGraph` |
| **theme/** | `Color.kt`, `Theme.kt`, `Type.kt` |

**Reglas**:
- Las screens no acceden directamente a repositorios ni storages
- Los ViewModels llaman a casos de uso del dominio
- Toda la UI se comparte entre Android e iOS vía Compose Multiplatform
- El estado se gestiona con `StateFlow`, observado en las screens con `collectAsState()`

### 4.4 `:app-android` — Punto de Entrada Android

**Responsabilidad**: Ensable los módulos, inicializa Koin, configura el `AndroidManifest`, y provee el `MainActivity` minimal.

| Componente | Descripción |
|------------|-------------|
| `SinCarnetApplication` | `Application` con `@KoinApp` e inicialización de Koin modules |
| `MainActivity` | `ComponentActivity` con `setContent { App() }` (2-5 líneas de UI) |
| **di/** | `AndroidModule.kt` — módulo Koin con dependencias específicas Android |
| **assets/** | Bases de datos, fuentes, imágenes, plantillas JSON |
| **res/** | Strings, drawables, themes de Android |

---

## 5. Estrategia Multi-Plataforma (KMP + CMP)

### 5.1 Qué se comparte vs qué es específico por plataforma

```mermaid
graph TB
    subgraph "commonMain (100% compartido)"
        MODELOS[Modelos de Dominio]
        INTERFACES[Interfaces de Repositorio]
        USECASES[Casos de Uso]
        SCREENS[Compose UI]
        VIEWMODELS[ViewModels]
        NAV[Navigation Compose]
        THEME[Tema]
    end

    subgraph "androidMain (específico Android)"
        AND_PREFS[SharedPreferences]
        AND_NFC[NFC + DNIe AAR]
        AND_BT[Bluetooth + Zebra SDK]
        AND_CAM[CameraX]
        AND_LOC[FusedLocationProvider]
        AND_PDF[android.graphics.pdf]
        AND_SQL[android.database.sqlite]
    end

    subgraph "iosMain (específico iOS, futuro)"
        IOS_PREFS[NSUserDefaults / DataStore]
        IOS_NFC[CoreNFC]
        IOS_BT[CoreBluetooth]
        IOS_CAM[AVFoundation]
        IOS_LOC[CoreLocation]
        IOS_PDF[UIGraphicsPDFRenderer]
        IOS_SQL[SQLite native / GRDB]
    end

    MODELOS -.-> AND_PREFS
    INTERFACES -.-> IOS_PREFS
```

| Funcionalidad | Android (`androidMain`) | iOS (`iosMain`) — Futuro |
|---------------|------------------------|--------------------------|
| Almacenamiento clave-valor | `SharedPreferences` | `NSUserDefaults` o `DataStore` |
| Bases SQLite embebidas | `SQLiteDatabase.openDatabase()` | SQLite nativa o `GRDB.swift` |
| NFC (lectura DNIe) | `NfcAdapter` + `dniedroid.aar` | `CoreNFC` |
| Bluetooth (Zebra) | `android.bluetooth` + Zebra SDK JAR | `CoreBluetooth` |
| Cámara (escaneo docs) | `CameraX` | `AVFoundation` |
| Localización | `FusedLocationProvider` | `CoreLocation` |
| File system | `Context.filesDir` | `NSFileManager` |
| Generación PDF | `android.graphics.pdf.PdfDocument` | `UIGraphicsPDFRenderer` o librería KMP |
| Criptografía DNIe | BouncyCastle 1.50 + jmulticard | (Requiere investigación de bibliotecas iOS) |

### 5.2 Patrón `expect/actual` (Implementado en Fase 4)

Las funcionalidades que requieren acceso a plataforma se declaran como `expect` en `commonMain` y se implementan como `actual` en cada plataforma. En Fase 4 se implementó `PlatformStorage` y `PlatformContext`:

```kotlin
// :data/src/commonMain/.../PlatformContext.kt
expect class PlatformContext

// :data/src/commonMain/.../PlatformStorage.kt
expect class PlatformStorage(name: String, context: PlatformContext) {
    fun getString(key: String, defValue: String): String
    fun putString(key: String, value: String)
    fun getInt(key: String, defValue: Int): Int
    fun putInt(key: String, value: Int)
    fun getBoolean(key: String, defValue: Boolean): Boolean
    fun putBoolean(key: String, value: Boolean)
    fun remove(key: String)
    fun contains(key: String): Boolean
    fun clear()
}

// :data/src/androidMain/.../PlatformStorage.kt
actual class PlatformStorage(name: String, context: PlatformContext) {
    private val prefs = context.value.getSharedPreferences(name, Context.MODE_PRIVATE)

    actual fun getString(key: String, defValue: String): String =
        prefs.getString(key, defValue) ?: defValue
    // ... resto de métodos actual

// iOS (Futuro)
actual class PlatformStorage(name: String, context: PlatformContext) {
    private val defaults = NSUserDefaults.standardUserDefaults()
    // ...
}
```

**Extensiones útiles**:
```kotlin
// :data/src/androidMain/.../PlatformContext.kt
fun android.content.Context.toStorage(name: String): PlatformStorage =
    PlatformStorage(name, PlatformContext(this))
```

**Storage classes reubicadas a `commonMain`**: `ActuantesStorage`, `AtestadoInicioStorage`, `JuzgadoAtestadoStorage`, `ManifestacionStorage`, `OcurrenciaDelitStorage`, `PersonaInvestigadaStorage`, `VehiculoStorage`. Reciben `PlatformStorage` en lugar de `Context`.

**Route sealed class reubicada a `presentation/commonMain`**: `Route.kt` es código puramente Kotlin sin dependencias Android y puede ser compartido con iOS.

### 5.3 Librerías externas — Resumen

| Librería | Módulo destino | Plataforma |
|----------|----------------|------------|
| Compose Multiplatform (UI + Material3 + Navigation) | `:presentation` | commonMain |
| kotlinx-coroutines | `:domain`, `:data`, `:presentation` | commonMain |
| Koin (Core + Compose) | `:presentation` | commonMain |
| Koin Android | `:app-android` | androidMain |
| Zebra SDK (JARs) | `:data` | androidMain |
| dniedroid-release.aar | `:data` | androidMain |
| BouncyCastle bcprov-jdk15on 1.50 | `:data` / `:app-android` | androidMain |
| BouncyCastle bcpkix-jdk15on 1.50 | `:data` / `:app-android` | androidMain |
| jmulticard (DNIe) | `:data` | androidMain |
| AndroidX Core KTX | `:data` | androidMain |
| CameraX | `:data` | androidMain |
| Play Services Location | `:data` | androidMain |
| ExifInterface | `:data` | androidMain |

---

## 6. Modelo de Datos de Dominio

Todos los modelos viven en `:domain/commonMain` sin dependencias de Android.

### 6.1 Modelos de Entidad

```kotlin
// domain/model/PersonaInvestigada.kt
data class PersonaInvestigada(
    val nationality: String = "España",
    val sex: String = "Desconocido",
    val firstName: String = "",
    val lastName1: String = "",
    val lastName2: String = "",
    val documentIdentification: String = "",
    val address: String = "",
    val birthDate: String = "",
    val birthPlace: String = "",
    val birthProvince: String = "",
    val fatherName: String = "",
    val motherName: String = "",
    val residencePopulation: String = "",
    val residenceProvince: String = "",
    val phone: String = "",
    val email: String = "",
    val rightToRemainSilentInformed: Boolean? = null,
    val waivesLegalAssistance: Boolean? = null,
    val requestsPrivateLawyer: Boolean? = null,
    val requestsDutyLawyer: Boolean? = null,
    val accessesEssentialProceedings: Boolean? = null,
    val needsInterpreter: Boolean? = null,
    val otrosDocumentos: String? = null
)

// domain/model/Vehiculo.kt
data class Vehiculo(
    val brand: String = "",
    val model: String = "",
    val plate: String = "",
    val registrationDate: String = "",
    val nationality: String = "España",
    val itvDate: String = "",
    val insurer: String = "",
    val vehicleType: String = "",
    val clasePermiso: String = "",
    val ownerIsOther: Boolean = false,
    val ownerName: String = "",
    val ownerLastNames: String = "",
    val ownerDni: String = "",
    val ownerAddress: String = "",
    val ownerPhone: String = ""
)

// domain/model/Actuantes.kt
data class Actuantes(
    val instructorEmployment: String = "",
    val instructorTip: String = "",
    val instructorUnit: String = "",
    val secretaryEmployment: String = "",
    val secretaryTip: String = "",
    val secretaryUnit: String = "",
    val sameUnit: Boolean = false
)

// domain/model/Manifestacion.kt
data class Manifestacion(
    val renunciaAsistenciaLetrada: Boolean? = null,
    val deseaDeclarar: Boolean? = null,
    val respuestasPreguntas: Map<Int, String> = emptyMap()
)

// domain/model/JuzgadoAtestado.kt
data class JuzgadoAtestado(
    val ccaaId: Int? = null,
    val ccaaNombre: String = "",
    val provinciaId: Int? = null,
    val provinciaNombre: String = "",
    val municipioNombre: String = "",
    val sedeId: Int? = null,
    val sedeNombre: String = "",
    val sedeDireccion: String = "",
    val sedeTelefono: String = "",
    val sedeCodigoPostal: String = "",
    val numeroDiligencias: String = "",
    val tipoJuicio: String = "",
    val fechaJuicioRapido: String = "",
    val horaJuicioRapido: String = ""
) {
    fun isJuicioRapido(): Boolean {
        val tipoNormalized = java.text.Normalizer
            .normalize(tipoJuicio, java.text.Normalizer.Form.NFD)
            .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
            .lowercase().trim()
        if (tipoNormalized.contains("rapido")) return true
        if (fechaJuicioRapido.isNotBlank() || horaJuicioRapido.isNotBlank()) return true
        return false
    }
}

// domain/model/OcurrenciaDelito.kt
data class OcurrenciaDelito(
    val carretera: String = "",
    val pk: String = "",
    val localidad: String = "",
    val provincia: String = "",
    val terminoMunicipal: String = "",
    val fecha: String = "",
    val hora: String = "",
    val derechosInformacionMomento: String = ""
)

// domain/model/AtestadoInicio.kt
data class AtestadoInicio(
    val motivo: String = "",
    val norma: String = "",
    val articulo: String = "",
    val dgtNoRecord: Boolean = false,
    val internationalNoRecord: Boolean = false,
    val existsRecord: Boolean = false,
    val vicisitudesOption: String = "",
    val jefaturaProvincial: String = "",
    val tiempoPrivacion: String = "",
    val juzgadoDecreta: String = ""
)

// domain/model/PrintProgress.kt
data class PrintProgress(
    val isVisible: Boolean = false,
    val currentDoc: String = "",
    val currentIndex: Int = 0,
    val totalDocs: Int = 0,
    val isError: Boolean = false,
    val errorMessage: String = ""
)

// domain/model/SavedBluetoothPrinter.kt
data class SavedBluetoothPrinter(
    val id: Int,
    val nombre: String,
    val mac: String
)

// domain/model/NfcDniPersonData.kt
data class NfcDniPersonData(
    val firstName: String,
    val lastName1: String,
    val lastName2: String,
    val documentType: String,
    val documentNumber: String,
    val optionalData: String,
    val fatherName: String,
    val motherName: String,
    val birthDateAammdd: String,
    val birthPlace: String,
    val birthProvince: String,
    val residenceAddress: String,
    val residencePopulation: String,
    val residenceProvince: String,
    val nationality: String,
    val sex: String
)

// domain/model/NfcTagDebugInfo.kt
data class NfcTagDebugInfo(
    val hasTag: Boolean,
    val uid: String,
    val techList: String,
    val ageMs: Long,
    val capturedAtMillis: Long
)

// domain/model/Juzgado.kt (datos de consulta read-only)
data class JuzgadoComunidadAutonoma(val id: Int, val nombre: String)
data class JuzgadoProvincia(val id: Int, val nombre: String)
data class JuzgadoMunicipio(val nombre: String)
data class JuzgadoSede(
    val id: Int,
    val nombre: String,
    val direccion: String?,
    val telefono: String?,
    val codigoPostal: String?
)
```

### 6.2 Mapa: Modelo Storage Actual → Modelo de Dominio

| Storage class actual | Modelo de dominio | Cambios |
|----------------------|-------------------|---------|
| `PersonaInvestigadaData` | `PersonaInvestigada` | Renombrar, hacer público |
| `VehiculoData` | `Vehiculo` | Renombrar, hacer público |
| `ActuantesData` | `Actuantes` | Renombrar, hacer público |
| `ManifestacionData` | `Manifestacion` | Renombrar, hacer público |
| `JuzgadoAtestadoData` | `JuzgadoAtestado` | Renombrar + mover `isJuicioRapido()` a método de dominio |
| `OcurrenciaDelitData` | `OcurrenciaDelito` | Renombrar, hacer público |
| `AtestadoInicioModalData` | `AtestadoInicio` | Renombrar, hacer público |
| `PrintProgress` | `PrintProgress` | Sin cambios (ya público) |
| `SavedBluetoothPrinter` | `SavedBluetoothPrinter` | Hacer público |
| `NfcDniPersonData` | `NfcDniPersonData` | Hacer público |
| `NfcTagDebugInfo` | `NfcTagDebugInfo` | Hacer público |
| `JuzgadoComunidadAutonoma` etc. | `JuzgadoComunidadAutonoma` etc. | Hacer públicos |

---

## 7. Interfaces de Repositorio

Las interfaces viven en `:domain/commonMain`. Las implementaciones en `:data`.

### 7.1 Repositorios de Entidades del Atestado

```kotlin
// domain/repository/PersonaInvestigadaRepository.kt
interface PersonaInvestigadaRepository {
    fun load(): PersonaInvestigada
    fun save(data: PersonaInvestigada)
    fun saveRightsSelections(
        rightToRemainSilentInformed: Boolean?,
        waivesLegalAssistance: Boolean?,
        requestsPrivateLawyer: Boolean?,
        requestsDutyLawyer: Boolean?,
        accessesEssentialProceedings: Boolean?,
        needsInterpreter: Boolean?
    )
    fun clear()
}

// domain/repository/VehiculoRepository.kt
interface VehiculoRepository {
    fun load(): Vehiculo
    fun save(data: Vehiculo)
    fun clear()
}

// domain/repository/ActuantesRepository.kt
interface ActuantesRepository {
    fun load(): Actuantes
    fun save(data: Actuantes)
    fun clearWithBackup()
    fun recoverDeleted(): Actuantes?
    fun hasRecoverableBackup(): Boolean
    fun getTipHistory(): List<String>
    fun getUnitHistory(): List<String>
    fun addTipToHistory(tip: String, isInstructor: Boolean)
    fun addUnitToHistory(unit: String, isInstructor: Boolean)
}

// domain/repository/ManifestacionRepository.kt
interface ManifestacionRepository {
    fun load(): Manifestacion
    fun save(data: Manifestacion)
    fun clear()
}

// domain/repository/JuzgadoAtestadoRepository.kt
interface JuzgadoAtestadoRepository {
    fun load(): JuzgadoAtestado
    fun save(data: JuzgadoAtestado)
    fun clear()
}

// domain/repository/OcurrenciaDelitoRepository.kt
interface OcurrenciaDelitoRepository {
    fun load(): OcurrenciaDelito
    fun save(data: OcurrenciaDelito)
    fun clear()
}

// domain/repository/AtestadoInicioRepository.kt
interface AtestadoInicioRepository {
    fun load(): AtestadoInicio
    fun save(data: AtestadoInicio)
    fun clear()
}
```

### 7.2 Repositorios de Hardware y Placa

```kotlin
// domain/repository/BluetoothConfigRepository.kt
interface BluetoothConfigRepository {
    fun loadSavedPrinters(): List<SavedBluetoothPrinter>
    fun savePrinter(nombre: String, mac: String): SavedBluetoothPrinter
    fun getDefaultPrinter(): SavedBluetoothPrinter?
    fun setDefaultPrinterMac(mac: String)
}

// domain/repository/NfcTagRepository.kt
interface NfcTagRepository {
    fun debugInfo(): NfcTagDebugInfo
    fun clear()
}

// domain/repository/NfcDniReaderRepository.kt
interface NfcDniReaderRepository {
    fun read(can: String): Result<NfcDniPersonData>
}
```

### 7.3 Repositorios de Bases de Datos (Solo Lectura)

```kotlin
// domain/repository/JuzgadosRepository.kt
interface JuzgadosRepository {
    fun loadCcaa(): List<JuzgadoComunidadAutonoma>
    fun loadProvincias(ccaaId: Int): List<JuzgadoProvincia>
    fun loadMunicipios(provinciaId: Int): List<JuzgadoMunicipio>
    fun loadSedes(municipio: String): List<JuzgadoSede>
}

// domain/repository/PaisesRepository.kt
interface PaisesRepository {
    fun loadNationalities(): List<String>
}
```

### 7.4 Servicios de Documentos (Interfaces)

```kotlin
// domain/repository/PdfGeneratorRepository.kt
interface PdfGeneratorRepository {
    fun generateAtestadoPdf(/* params */): String  // returns file path
    fun generateAtestadoContinuousPdf(/* params */): String
}

// domain/repository/DocumentPrinterRepository.kt
interface DocumentPrinterRepository {
    fun imprimirAtestadoCompleto(
        printerMac: String,
        progress: (PrintProgress) -> Unit
    ): Result<Unit>
}

// domain/repository/DocumentLoaderRepository.kt
interface DocumentLoaderRepository {
    fun loadCitacionTemplate(/* params */): String
    fun loadManifestacionTemplate(/* params */): String
}
```

---

## 8. Casos de Uso

Los casos de uso viven en `:domain/commonMain`. Orquestan repositorios y contienen lógica de negocio.

### 8.1 Lista de Casos de Uso

| Caso de Uso | Descripción | Repositorios usados |
|-------------|-------------|---------------------|
| `GestionarAtestadoUseCase` | Orquesta guardado/carga de todas las entidades del atestado | PersonaInvestigada, Vehiculo, Actuantes, Manifestacion, JuzgadoAtestado, OcurrenciaDelito, AtestadoInicio |
| `CalcularPerdidaVigenciaUseCase` | Lógica de decisión para pérdida de vigencia | (Sin repos, lógica pura) |
| `ValidarDatosPersonaUseCase` | Validaciones de campos de persona investigada | PersonaInvestigadaRepository |
| `ValidarDatosVehiculoUseCase` | Validaciones de campos de vehículo | VehiculoRepository |
| `ValidarDatosActuantesUseCase` | Validaciones de actuantes | ActuantesRepository |
| `GenerarPdfUseCase` | Orquesta generación de PDF desde datos guardados | Todos los repositorios de atestado + PdfGeneratorRepository |
| `ImprimirDocumentoUseCase` | Orquesta impresión Bluetooth | BluetoothConfig + DocumentPrinter + todos los repos de atestado |
| `LeerDniNfcUseCase` | Orquesta lectura DNIe vía NFC | NfcTagRepository + NfcDniReaderRepository |
| `GuardarPersonaDesdeNfcUseCase` | Mapea datos DNIe a PersonaInvestigada y guarda | PersonaInvestigadaRepository |
| `ConsultarJuzgadosUseCase` | Consulta jerarquía CCAA → Provincia → Municipio → Sede | JuzgadosRepository |
| `ConsultarNacionalidadesUseCase` | Lista nacionalidades para dropdowns | PaisesRepository |
| `GestionarImpresorasUseCase` | Listar, guardar, seleccionar impresoras Bluetooth | BluetoothConfigRepository |
| `ResetAtestadoSessionUseCase` | Limpia todos los datos del atestado actual | Todos los repositorios de atestado |

### 8.2 Ejemplo de Caso de Uso

```kotlin
// domain/usecase/GestionarAtestadoUseCase.kt
class GestionarAtestadoUseCase(
    private val personaRepo: PersonaInvestigadaRepository,
    private val vehiculoRepo: VehiculoRepository,
    private val actuantesRepo: ActuantesRepository,
    private val manifestacionRepo: ManifestacionRepository,
    private val juzgadoRepo: JuzgadoAtestadoRepository,
    private val ocurrenciaRepo: OcurrenciaDelitoRepository,
    private val inicioRepo: AtestadoInicioRepository
) {
    fun loadAll(): AtestadoCompleto = AtestadoCompleto(
        persona = personaRepo.load(),
        vehiculo = vehiculoRepo.load(),
        actuantes = actuantesRepo.load(),
        manifestacion = manifestacionRepo.load(),
        juzgado = juzgadoRepo.load(),
        ocurrencia = ocurrenciaRepo.load(),
        inicio = inicioRepo.load()
    )

    fun resetAll() {
        personaRepo.clear()
        vehiculoRepo.clear()
        manifestacionRepo.clear()
        juzgadoRepo.clear()
        ocurrenciaRepo.clear()
        inicioRepo.clear()
        actuantesRepo.clearWithBackup()
    }
}

data class AtestadoCompleto(
    val persona: PersonaInvestigada,
    val vehiculo: Vehiculo,
    val actuantes: Actuantes,
    val manifestacion: Manifestacion,
    val juzgado: JuzgadoAtestado,
    val ocurrencia: OcurrenciaDelito,
    val inicio: AtestadoInicio
)
```

---

## 9. Capa de Presentación: ViewModels y Estado

> **Estado actual (Fase 2 completada)**: Se implementó un único `MainViewModel` en `:presentation` que centraliza todo el estado previamente en `MainActivity`. Los ViewModels por pantalla listados a continuación representan el objetivo arquitectónico final; se irán extrayendo en iteraciones posteriores cuando se introduzcan casos de uso y `RepositoryImpl`.

### 9.1 Lista de ViewModels

| ViewModel | Screen asociada | Estado principal |
|-----------|-----------------|-------------------|
| `SplashViewModel` | `SplashScreen` | `showSplash: Boolean` |
| `CasesViewModel` | `CasesScreen` | `showAboutDialog: Boolean` |
| `ExpiredValidityViewModel` | `ExpiredValidityScreen` | Decision tree state |
| `JudicialSuspensionViewModel` | `JudicialSuspensionScreen` | Decision tree state |
| `WithoutPermitViewModel` | `WithoutPermitScreen` | Decision tree state |
| `SpecialCasesViewModel` | `SpecialCasesScreen` | Decision tree state |
| `MainAtestadoViewModel` | `TomaDatosAtestadoScreen` | Navigation hub state |
| `DatosPersonaInvestigadaViewModel` | `DatosPersonaInvestigadaScreen` | `PersonaInvestigada` + NFC state |
| `DatosVehiculoViewModel` | `DatosVehiculoScreen` | `Vehiculo` |
| `DatosActuantesViewModel` | `DatosActuantesScreen` | `Actuantes` + history lists |
| `DatosOcurrenciaDelitoViewModel` | `DatosOcurrenciaDelitScreen` | `OcurrenciaDelito` |
| `DatosJuzgadoAtestadoViewModel` | `DatosJuzgadoAtestadoScreen` | `JuzgadoAtestado` + picker state |
| `ManifestacionViewModel` | `ManifestacionScreen` | `Manifestacion` |
| `FirmasAtestadoViewModel` | `FirmasAtestadoScreen` | Signatures map + PDF gen state |
| `FirmaManuscritaViewModel` | `FirmaManuscritaScreen` | Signature bitmap |
| `ConsultaJuzgadosViewModel` | `ConsultaJuzgadosScreen` | CCAA/Prov/Mun/Sede + selections |
| `BluetoothPrinterViewModel` | `BluetoothPrinterScreen` | Printers list + default printer |
| `DocumentScannerViewModel` | `DocumentScannerScreen` | Scan state |

### 9.2 Patrón ViewModel

```kotlin
// presentation/viewmodel/DatosPersonaInvestigadaViewModel.kt
class DatosPersonaInvestigadaViewModel(
    private val PersonaInvestigadaRepository: PersonaInvestigadaRepository,
    private val leerDniNfcUseCase: LeerDniNfcUseCase,
    private val guardarPersonaDesdeNfcUseCase: GuardarPersonaDesdeNfcUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(DatosPersonaInvestigadaUiState())
    val uiState: StateFlow<DatosPersonaInvestigadaUiState> = _uiState.asStateFlow()

    init {
        loadFromStorage()
    }

    fun updateNationality(value: String) {
        _uiState.update { it.copy(nationality = value) }
    }

    fun saveData() {
        val state = _uiState.value
        PersonaInvestigadaRepository.save(state.toPersonaInvestigada())
    }

    fun readDniFromNfc(can: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isNfcLoading = true, nfcError = null) }
            val result = leerDniNfcUseCase(can)
            result.onSuccess { dniData ->
                guardarPersonaDesdeNfcUseCase(dniData)
                loadFromStorage()
                _uiState.update { it.copy(isNfcLoading = false) }
            }.onFailure { error ->
                _uiState.update { it.copy(isNfcLoading = false, nfcError = error.message) }
            }
        }
    }

    private fun loadFromStorage() {
        val data = PersonaInvestigadaRepository.load()
        _uiState.update { DatosPersonaInvestigadaUiState.from(data) }
    }
}

// presentation/uistate/DatosPersonaInvestigadaUiState.kt
data class DatosPersonaInvestigadaUiState(
    val nationality: String = "España",
    val sex: String = "Desconocido",
    val firstName: String = "",
    val lastName1: String = "",
    val lastName2: String = "",
    val documentIdentification: String = "",
    val address: String = "",
    val birthDate: String = "",
    val birthPlace: String = "",
    val fatherName: String = "",
    val motherName: String = "",
    val phone: String = "",
    val email: String = "",
    val isNfcLoading: Boolean = false,
    val nfcError: String? = null
) {
    fun toPersonaInvestigada() = PersonaInvestigada(
        nationality = nationality,
        sex = sex,
        firstName = firstName,
        lastName1 = lastName1,
        lastName2 = lastName2,
        documentIdentification = documentIdentification,
        address = address,
        birthDate = birthDate,
        birthPlace = birthPlace,
        fatherName = fatherName,
        motherName = motherName,
        phone = phone,
        email = email
    )

    companion object {
        fun from(data: PersonaInvestigada) = DatosPersonaInvestigadaUiState(
            nationality = data.nationality,
            sex = data.sex,
            firstName = data.firstName,
            lastName1 = data.lastName1,
            // ...
        )
    }
}
```

### 9.3 Screen que usa ViewModel

```kotlin
// presentation/screens/DatosPersonaInvestigadaScreen.kt
@Composable
fun DatosPersonaInvestigadaScreen(
    viewModel: DatosPersonaInvestigadaViewModel = koinViewModel(),
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    // ... UI usa uiState.firstName, uiState.nationality, etc.
    // ... Botones llaman a viewModel.updateNationality(...), viewModel.saveData(), etc.
}
```

---

## 10. Navegación

### 10.1 Rutas Tipadas

```kotlin
// presentation/navigation/Route.kt
sealed class Route(val route: String) {
    data object Splash : Route("splash")
    data object Cases : Route("cases")
    data object ExpiredValidity : Route("expired_validity")
    data object JudicialSuspension : Route("judicial_suspension")
    data object WithoutPermit : Route("without_permit")
    data object SpecialCases : Route("special_cases")
    data object Courts : Route("courts")
    data object AtestadoData : Route("atestado_data")
    data object AtestadoOcurrenciaDelit : Route("atestado_ocurrencia_delit")
    data object AtestadoPersonData : Route("atestado_person_data")
    data object AtestadoManifestacion : Route("atestado_manifestacion")
    data object AtestadoVehicleData : Route("atestado_vehicle_data")
    data object AtestadoCourtData : Route("atestado_court_data")
    data object AtestadoActingData : Route("atestado_acting_data")
    data object AtestadoSignatures : Route("atestado_signatures")
    data object FirmaScreen : Route("firma_screen")
    data object BluetoothPrinter : Route("bluetooth_printer")
    data object DocumentScanner : Route("document_scanner")
}
```

### 10.2 NavGraph

```kotlin
// presentation/navigation/NavGraph.kt
@Composable
fun NavGraph(
    navController: NavHostController,
    viewModel: MainViewModel,
    uiState: MainUiState,
    modifier: Modifier = Modifier,
    onOpenPdf: (File) -> Unit = {},
    onSharePdf: (File) -> Unit = {}
) {
    NavHost(
        navController = navController,
        startDestination = Route.Cases.route,
        modifier = modifier
    ) {
        composable(Route.Cases.route) {
            CasesScreen(
                onExpiredValidityClick = { navController.navigate(Route.ExpiredValidity.route) },
                onJudicialSuspensionClick = { navController.navigate(Route.JudicialSuspension.route) },
                onWithoutPermitClick = { navController.navigate(Route.WithoutPermit.route) },
                onSpecialCasesClick = { navController.navigate(Route.SpecialCases.route) },
                onCourtsClick = { navController.navigate(Route.Courts.route) },
                onAboutClick = { viewModel.onShowAboutDialogChange(true) }
            )
        }
        // ... 16 rutas más (una por pantalla)
    }

    if (uiState.showAboutDialog) {
        AboutDialog(onDismissRequest = { viewModel.onShowAboutDialogChange(false) })
    }
}
```

### 10.3 Mapa de Navegación (Mermaid)

```mermaid
graph LR
    SPLASH[SplashScreen] -->|timeout 3s| CASES[CasesScreen]
    CASES --> EXPIRED[ExpiredValidityScreen]
    CASES --> JUDICIAL[JudicialSuspensionScreen]
    CASES --> WITHOUT[WithoutPermitScreen]
    CASES --> SPECIAL[SpecialCasesScreen]
    CASES --> COURTS[ConsultaJuzgadosScreen]
    CASES --> ATESTADO[TomaDatosAtestadoScreen]
    CASES --> BT[BluetoothPrinterScreen]
    CASES --> SCANNER[DocumentScannerScreen]

    EXPIRED -->|atestado| ATESTADO
    JUDICIAL -->|atestado| ATESTADO
    WITHOUT -->|atestado| ATESTADO
    SPECIAL -->|atestado| ATESTADO

    ATESTADO --> OCURRENCIA[DatosOcurrenciaDelitScreen]
    ATESTADO --> PERSONA[DatosPersonaInvestigadaScreen]
    ATESTADO --> VEHICULO[DatosVehiculoScreen]
    ATESTADO --> JUZGADO[DatosJuzgadoAtestadoScreen]
    ATESTADO --> ACTUANTES[DatosActuantesScreen]
    ATESTADO --> MANIFESTACION[ManifestacionScreen]
    ATESTADO --> FIRMAS[FirmasAtestadoScreen]

    FIRMAS --> FIRMA[FirmaManuscritaScreen]
    FIRMAS -->|imprimir| BT

    PERSONA -->|NFC DNIe| PERSONA
```

---

## 11. Inyección de Dependencias (Koin)

> **Estado actual (Fase 2 completada)**: Koin está configurado con un único módulo `appModule` en `:app` que provee `MainViewModel`. Los repositorios formales y casos de uso no están aún registrados; el `MainViewModel` instancia los `*Storage` directamente. La estructura completa de módulos descrita a continuación es el objetivo final.

### 11.1 Módulos Koin

```kotlin
// domain/di/DomainModule.kt (o en :app-android)
val domainModule = module {
    // Use cases
    factory { CalcularPerdidaVigenciaUseCase() }
    factory { GestionarAtestadoUseCase(get(), get(), get(), get(), get(), get(), get()) }
    factory { LeerDniNfcUseCase(get(), get()) }
    factory { GuardarPersonaDesdeNfcUseCase(get()) }
    // ... etc.
}

// data/di/DataModule androidMain
val dataModule = module {
    // Repositorios
    single<PersonaInvestigadaRepository> { PersonaInvestigadaRepositoryImpl(get()) }
    single<VehiculoRepository> { VehiculoRepositoryImpl(get()) }
    single<ActuantesRepository> { ActuantesRepositoryImpl(get()) }
    single<ManifestacionRepository> { ManifestacionRepositoryImpl(get()) }
    single<JuzgadoAtestadoRepository> { JuzgadoAtestadoRepositoryImpl(get()) }
    single<OcurrenciaDelitoRepository> { OcurrenciaDelitoRepositoryImpl(get()) }
    single<AtestadoInicioRepository> { AtestadoInicioRepositoryImpl(get()) }
    single<BluetoothConfigRepository> { BluetoothConfigRepositoryImpl(get()) }
    single<JuzgadosRepository> { JuzgadosRepositoryImpl(get()) }
    single<PaisesRepository> { PaisesRepositoryImpl(get()) }
    single<NfcTagRepository> { NfcTagRepositoryImpl() }
    single<NfcDniReaderRepository> { NfcDniReaderRepositoryImpl() }
    single<PdfGeneratorRepository> { PdfGeneratorRepositoryImpl(get()) }
    single<DocumentPrinterRepository> { DocumentPrinterRepositoryImpl(get(), get()) }
}

// presentation/di/PresentationModule
val presentationModule = module {
    // ViewModels
    viewModel { DatosPersonaInvestigadaViewModel(get(), get(), get()) }
    viewModel { DatosVehiculoViewModel(get()) }
    viewModel { DatosActuantesViewModel(get()) }
    // ... 15 más
}

// app-android/di/AndroidModule
val androidModule = module {
    single<Context> { androidContext() }
    single { KeyValueDataSource(get()) }
}
```

### 11.2 Inicialización

```kotlin
// app/src/main/java/com/oscar/sincarnet/SinCarnetApplication.kt
class SinCarnetApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@SinCarnetApplication)
            modules(appModule)
        }
    }
}

val appModule = module {
    viewModel { MainViewModel(get()) }
}
```

```kotlin
// app/src/main/java/com/oscar/sincarnet/MainActivity.kt
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SinCarnetAppContent()
        }
    }
}

@Composable
private fun SinCarnetAppContent() {
    val viewModel: MainViewModel = koinViewModel()
    val uiState by viewModel.uiState.collectAsState()
    // ... navegación when(currentRoute) + manejo de sideEffects
}
```

### 11.3 Diagrama de Resolución de Dependencias

```mermaid
graph TD
    subgraph "Koin Module Registration"
        ANDROID[androidModule] --> CONTEXT[Context]
        DATA[dataModule] --> REPO1[PersonaInvestigadaRepositoryImpl]
        DATA --> REPO2[VehiculoRepositoryImpl]
        DATA --> REPO3[ActuantesRepositoryImpl]
        DATA --> REPO_N[... otros repos]
        DOMAIN[domainModule] --> UC1[GestionarAtestadoUseCase]
        DOMAIN --> UC2[LeerDniNfcUseCase]
        DOMAIN --> UC_N[... otros UseCases]
        PRES[presentationModule] --> VM1[DatosPersonaInvestigadaViewModel]
        PRES --> VM2[DatosVehiculoViewModel]
        PRES --> VM_N[... otros ViewModels]
    end

    subgraph "Runtime Resolution"
        SCREEN[DatosPersonaInvestigadaScreen] -->|koinViewModel| VM1
        VM1 -->|inject| UC2
        VM1 -->|inject| REPO1
        UC2 -->|inject| REPO_N
        REPO1 -->|inject| CONTEXT
    end
```

---

## 12. Consideraciones de Plataforma

### 12.1 Consideraciones Android

#### NFC y DNIe

| Aspecto | Detalle |
|---------|---------|
| Activity coupling | ReaderMode requiere `Activity` en parámetro. Se gestiona en `MainActivity` y se inyecta el tag al repositorio. |
| Librería dniedroid | AAR local (`libs/dniedroid-release.aar`). Solo disponible en `:data/androidMain`. |
| BouncyCastle | Versión 1.50 (jdk15on) requerida por dniedroid. Última con `DERObjectIdentifier`. |
| JARs excluidos | `jmulticard-2.0.jar`, `prov-1.58.0.0.jar`, `pkix-1.54.0.0.jar`, `core-1.58.0.0.jar` conflictivos |

```kotlin
// :app-android/build.gradle.kts — BouncyCastle + AAR
implementation(fileTree("libs") {
    include("*.jar")
    exclude("jmulticard-2.0.jar", "prov-1.58.0.0.jar", "pkix-1.54.0.0.jar", "core-1.58.0.0.jar")
})
implementation(files("libs/dniedroid-release.aar"))
implementation("org.bouncycastle:bcprov-jdk15on:1.50")
implementation("org.bouncycastle:bcpkix-jdk15on:1.50")
```

#### Bluetooth Zebra

| Aspecto | Detalle |
|---------|---------|
| Zebra SDK | JARs locales en `libs/`. Solo en `:data/androidMain`. |
| Permisos | `BLUETOOTH`, `BLUETOOTH_ADMIN`, `BLUETOOTH_CONNECT` (API 31+) |
| Política | `BluetoothPrinterPolicy` valida modelos permitidos vía `ZebraPrinterProbe` |

#### Cámara (CameraX)

| Aspecto | Detalle |
|---------|---------|
| Dependencias | `camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view` en `:data/androidMain` |
| ExifInterface | Para corregir orientación de imágenes capturadas |

#### NDK

```kotlin
ndk {
    abiFilters += listOf("arm64-v8a", "armeabi-v7a")
}
```

### 12.2 Consideraciones iOS (Futuro)

| Aspecto | Detalle |
|---------|---------|
| NFC | `CoreNFC` — requiere entitlement `com.apple.developer.nfc.readersession` |
| Bluetooth | `CoreBluetooth` (BLE). Zebra SDK no disponible en iOS — protocolo directo o librería第三方 |
| DNIe | No existe librería equivalente a dniedroid. Options: (a) implementar PACE en Swift, (b) no soportar lectura DNIe en iOS |
| Cámara | `AVFoundation` — equivalente funcional a CameraX |
| PDF | `UIGraphicsPDFRenderer` o librería KMP |
| Persistencia | `NSUserDefaults` o `DataStore` multi-plataforma |
| SQLite | SQLite nativa o `GRDB.swift` o `SQLDelight` (KMP-compatible) |
| Build | Xcode project consumes `.xcframework` generated by KMP |

### 12.3 Archivos Assets

| Asset | Módulo destino | Notas |
|-------|----------------|-------|
| `databases/juzgados.db` | `:app-android/assets/` | Base SQLite de juzgados por CCAA |
| `databases/paises.db` | `:app-android/assets/` | Base SQLite de países |
| `databases/dispositivos.db` | `:app-android/assets/` | Base SQLite de impresoras Bluetooth |
| `docs/*.json` | `:app-android/assets/` | Plantillas de documentos imprimibles |
| `fonts/*` | `:app-android/assets/` | Fuentes Calibri para PDF |
| `icons/*` | `:app-android/assets/` | Iconos retroceso, sobre nosotros |
| `images/*` | `:app-android/assets/` | Escudos España, Guardia Civil |

### 12.4 Permisos Android

```xml
<!-- AndroidManifest.xml -->
<uses-permission android:name="android.permission.NFC" />
<uses-permission android:name="android.permission.BLUETOOTH" />
<uses-permission android:name="android.permission.BLUETOOTH_ADMIN" />
<uses-permission android:name="android.permission.BLUETOOTH_CONNECT" />
<uses-permission android:name="android.permission.CAMERA" />
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
<uses-feature android:name="android.hardware.nfc" android:required="false" />
<uses-feature android:name="android.hardware.camera" android:required="false" />
```

---

## 13. Plan de Migración

### 13.1 Visión General

```mermaid
gantt
    title Cronograma de Migración SinCarnet
    dateFormat YYYY-MM-DD
    axisFormat %d-%b

    section Fase 1: Modularización
    Crear módulos KMP           :f1a, 2026-07-04, 1d
    Mover código a commonMain   :f1b, after f1a, 2d
    Ajustar imports y compilar  :f1c, after f1b, 1d
    Probar app Android          :f1d, after f1c, 1d

    section Fase 2: ViewModels
    Modelos de dominio          :f2a, after f1d, 1d
    Interfaces de repos         :f2b, after f2a, 1d
    RepoImpl en :data           :f2c, after f2b, 2d
    ViewModels + UiState        :f2d, after f2c, 3d
    Refactorizar screens        :f2e, after f2d, 2d
    Probar app Android          :f2f, after f2e, 1d

    section Fase 3: Navigation
    Route sealed class          :f3a, after f2f, 1d
    NavGraph                    :f3b, after f3a, 1d
    Migrar navegación           :f3c, after f3b, 1d
    Probar app Android          :f3d, after f3c, 1d

    section Fase 4: expect/actual
    Separar Android-specific    :f4a, after f3d, 2d
    Koin wiring completo        :f4b, after f4a, 1d
    Probar app Android          :f4c, after f4b, 1d

    section Fase 5: Tests
    Migrar tests existentes     :f5a, after f4c, 1d
    Tests nuevos de dominio    :f5b, after f5a, 1d

    section Fase 6: iOS (futuro)
    Implementar actual iOS      :f6a, after f5b, 21d
    Crear app-ios               :f6b, after f6a, 7d
```

### 13.2 Fase 1: Modularización Sin Cambios de Lógica ✅ COMPLETADA

**Objetivo**: Separar físicamente el código en módulos Gradle independientes manteniendo la funcionalidad existente.

**Resultado real**:

- Módulos creados: `:domain`, `:data`, `:presentation`, `:app`.
- `:domain` es una librería JVM pura (`kotlin-jvm`) con los modelos de dominio.
- `:data` es una librería Android (`android-library`) con repositorios, data sources, PDF, impresión y NFC.
- `:presentation` es una librería Android (`android-library`) con Compose, pantallas, tema y ViewModels.
- `:app` es la aplicación Android que depende de los tres módulos anteriores.
- Se conservó `com.oscar.sincarnet` como package base de las screens en `:presentation` para minimizar cambios en imports.
- Se duplicaron temporalmente los recursos de UI (`strings.xml`, `colors.xml`, `themes.xml`, drawables) en `:presentation`; los recursos del manifest permanecen en `:app`.

**Comandos de verificación ejecutados**:

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :data:testDebugUnitTest
```

**Criterios de Aceptación cumplidos**:
- `./gradlew :app:assembleDebug` compila sin errores.
- La app se instala y funciona idéntico a antes.
- Los tests existentes pasan.

### 13.3 Fase 2: Extracción de ViewModels + Koin ✅ COMPLETADA

**Objetivo**: Sacar el estado y la lógica de `MainActivity` a un `MainViewModel` y configurar Koin para la inyección de dependencias.

**Resultado real**:

1. **En `:presentation`**:
   - Se creó `MainUiState` con sub-estados agrupadas (`NavigationState`, `AtestadoFormState`, `SignatureState`, `ActuantesState`, `PersonaInvestigadaState`, `VehiculoState`, `DocumentGenerationState`).
   - Se creó `MainViewModel` (`AndroidViewModel`) con `StateFlow<MainUiState>` y `SharedFlow<MainSideEffect>` para acciones que requieren Activity (abrir PDF, compartir, Toast).
   - El `MainViewModel` gestiona navegación, firmas, datos de actuantes/persona/vehículo, generación de PDF/ODT y la lógica de impresión de citaciones.

2. **En `:app`**:
   - Se creó `SinCarnetApplication` con inicialización de Koin.
   - Se registró `MainViewModel` en el módulo Koin.
   - `MainActivity` se simplificó a: inicialización NFC, `setContent { SinCarnetAppContent() }` y helpers de PDF/ODT/Intents.
   - `MainActivity` observa `uiState`, pasa valores a las screens y delega callbacks al `MainViewModel`.
   - El ciclo de vida NFC (`onNewIntent`, `onResume`, `onPause`) permanece en `MainActivity` por requerir `Activity`.

3. **En `:domain` / `:data`**:
   - No se crearon casos de uso ni `RepositoryImpl` formales en esta fase. El `MainViewModel` usa directamente los `*Storage` existentes de `:data`.
   - Esta deuda técnica se abordará en la Fase 4/5 junto con `expect/actual` y Koin wiring completo.

**Comandos de verificación ejecutados**:

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :data:testDebugUnitTest :presentation:assembleDebug
./gradlew :app:installDebug
```

**Criterios de Aceptación cumplidos**:
- El estado de `MainActivity` vive en `MainViewModel`.
- Las screens reciben datos y callbacks desde `MainActivity` + `MainViewModel`.
- Koin inicializa correctamente y provee el ViewModel.
- NFC, Bluetooth, PDF y navegación funcionan en el dispositivo de prueba.
- Tests existentes pasan.

### 13.4 Fase 3: Migración a Navigation Compose ✅ COMPLETADA

**Objetivo**: Reemplazar `when(currentRoute)` por `NavHost` de Navigation Compose.

**Resultado real**:

1. **Dependencias**: Añadida `androidx.navigation:navigation-compose:2.8.0` a `:app` y `:presentation`.
2. **Rutas**: Creada `Route` sealed class en `presentation/.../navigation/Route.kt` con los 17 destinos.
3. **NavGraph**: Creado `NavGraph.kt` con `NavHost` y un `composable` por pantalla. Cada pantalla recibe su estado desde `MainViewModel` y delega la navegación al `NavController`.
4. **MainActivity**: Simplificada a `Scaffold { NavGraph(...) }`. Se eliminaron todas las constantes de ruta y el bloque `when(currentRoute)`.
5. **Navegación**:
   - Navegación hacia adelante vía `navController.navigate(Route.Xxx.route)`.
   - Retroceso vía `navController.popBackStack()` en los `onBackClick` de las pantallas.
   - El flujo de impresora y firma funciona por back stack natural (pop vuelve al origen).
   - `resetAtestadoSession()` se ejecuta al iniciar un atestado desde las pantallas de casuística.
6. **Splash**: Se mantiene como UI condicional en `MainActivity` mientras `MainUiState.showSplash` sea `true`; después aparece el `NavHost` con `startDestination = Route.Cases`.

**Comandos de verificación ejecutados**:

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :data:testDebugUnitTest
./gradlew :app:installDebug
```

**Criterios de Aceptación cumplidos**:
- Navegación funciona y respeta el back stack.
- `SplashScreen` aparece solo al inicio.
- `MainActivity` ya no gestiona rutas ni estados de navegación.
- Tests unitarios pasan y la app se instala correctamente.

### 13.5 Fase 4: Separación expect/actual ✅ COMPLETADA

**Objetivo**: Mover código Android-specific a `:data/androidMain` mediante `expect/actual`.

**Resultado real**:

1. **expect/actual PlatformStorage**: Se creó `PlatformContext` y `PlatformStorage` como `expect class` en `:data/commonMain` y `actual class` en `:data/androidMain`. `PlatformStorage` envuelve `SharedPreferences` con operaciones get/put para String, Int, Boolean, más `remove()`, `contains()`, `clear()`.

2. **PlatformContext**: `actual class PlatformContext(val value: android.content.Context)` en `:data/androidMain`. Extensión `android.content.Context.toStorage(name)` para crear fácilmente `PlatformStorage` desde cualquier contexto Android.

3. **Storage classes migradas a commonMain**: Las 7 clases de almacenamiento basadas en SharedPreferences (`ActuantesStorage`, `AtestadoInicioStorage`, `JuzgadoAtestadoStorage`, `ManifestacionStorage`, `OcurrenciaDelitStorage`, `PersonaInvestigadaStorage`, `VehiculoStorage`) se movieron de `androidMain` a `commonMain`. Ahora reciben `PlatformStorage` en lugar de `Context`.

4. **BluetoothPrinterStorage**: Permanece en `androidMain` por usar `SQLiteDatabase`.

5. **Route.kt**: Migrado a `:presentation/commonMain` por ser código Kotlin puro.

6. **Actualización de callers**: Se actualizaron `DocumentPrinter` (`:data/androidMain`), `MainViewModel` y las pantallas Compose (`:presentation/androidMain`) para usar `context.toStorage("prefs_name")`.

**Workarounds técnicos**:
- `android.builtInKotlin=false` y `android.newDsl=false` en `gradle.properties` para compatibilidad AGP 9.x + `kotlin-multiplatform`.
- `kotlin("android")` añadido a `:app` para que Kotlin compile fuentes de la app.
- `compilerOptions { jvmTarget.set(JvmTarget.JVM_11) }` en `:app` para coincidir con `compileOptions`.
- `dokkaSourceSets.configureEach { }` en `:app` para evitar duplicado de source set "main".

**Comandos de verificación ejecutados**:
```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :data:testDebugUnitTest
./gradlew :app:installDebug
```

**Criterios de Aceptación cumplidos**:
- `:domain` no importa nada de Android.
- `:data/commonMain` no importa nada de Android (solo `PlatformStorage` que es expect).
- Solo `:data/androidMain`, `:presentation/androidMain` y `:app` importan APIs Android.
- La app se compila, instala y funciona correctamente en dispositivo.
- Tests unitarios pasan.

### 13.6 Fase 5: Tests

**Objetivo**: Migrar tests existentes a sus módulos correctos + añadir tests de dominio.

**Resultado real**:
- Los 4 tests de decisión (`ExpiredValidityDecisionTest`, `JudicialSuspensionDecisionTest`, `WithoutPermitDecisionTest`, `SpecialCaseDecisionTest`) se migraron de `:app/test` a `:domain/commonTest`.
- Las funciones de decisión y tipos (`BorderBehavior`, `ExpiredValidityDecision`, `resolveExpiredValidityDecision`, etc.) se extrajeron de los archivos de pantalla a `:domain/commonMain/kotlin/com/oscar/sincarnet/domain/decision/`.
- Las referencias a `R.string.X` se reemplazaron por string keys (`"expired_validity_crime_message"`, etc.) y se creó un mapper `String?.toMessageRes(): Int?` en `:presentation/androidMain`.
- Los tests usan `kotlin.test` (assertEquals, Test) sin dependencia de Android.

**Migraciones adicionales realizadas**:
- `BluetoothPrinterPolicy.kt` (pure Kotlin) movido de `:data/androidMain` a `:data/commonMain`.
- `AtestadoSignaturePdfAdapter.kt` (pure Kotlin) movido de `:data/androidMain` a `:data/commonMain`.
- `BluetoothPrinterPolicyTest` movido de `:app/test` a `:data/androidUnitTest/.../data/print/`.
- `AtestadoSignaturePdfAdapterTest` movido de `:app/test` a `:data/androidUnitTest/.../data/pdf/`.
- `ExampleUnitTest` (placeholder genérico) eliminado de `:app/test`.

| Tests restantes | Módulo actual | Tipo | Notas |
|-----------------|---------------|------|-------|
| `ReplacePlaceholdersTolerantTest` | `:data/androidUnitTest` | JUnit | Función `replaceCitacionPlaceholders` en `:data/androidMain` (usa `Context` para assets) |
| `CitacionDocumentLoaderTest` | `:data/androidUnitTest` | JUnit | Misma función que arriba |
| `CollectInmovilizacionManifestacionesTest` | `:data/androidUnitTest` | Reflection test | Usa reflexión sobre generador PDF Android-specific |
| `ExampleInstrumentedTest` | `:app/androidTest` | Instrumentado | Test de instrumentación Android |

### 13.7 Fase 6: Implementación iOS (En progreso)

**Objetivo**: Crear `:app-ios` e implementar `actual` en `:data/iosMain`.

**Resultado real** (Windows host — iOS targets SKIPPED en local, requieren macOS para compilar Kotlin/Native):

1. **Targets iOS añadidos** a `:domain`, `:data`, `:presentation`:
   - `iosArm64()` — dispositivos físicos iPhone/iPad
   - `iosSimulatorArm64()` — simulador en Apple Silicon
   - `iosX64()` — simulador en Intel Mac
   - `kotlin.native.ignoreDisabledTargets=true` en `gradle.properties` para silenciar en Windows

2. **`actual` implementations en `:data/iosMain`**:
   - `PlatformContext` — clase vacía (iOS no tiene equivalente a `android.content.Context`)
   - `PlatformStorage` — wrapper sobre `NSUserDefaults(suiteName:)` con `synchronize()` en cada escritura

3. **`iosMain` source sets configurados**:
   - `:data/iosMain` — sin dependencias extra (`Foundation` disponible por defecto en Kotlin/Native)
   - `:presentation/iosMain` — depende de `:data` (para acceso a almacenamiento)

**Archivo puente iOS**: `:data/iosMain/.../IosPlatformBridge.kt` — contiene:
- Documentación detallada de cada API iOS equivalente para cada servicio Android
- `IosPlatformBridge` object con directorio de documentos y ruta del bundle
- Función `readJsonFromBundle()` para cargar assets (reemplaza `Context.assets`)
- TODOs con el código iOS real comentado, listo para descomentar en macOS

**Pendiente (requiere macOS + conocimientos iOS)**:

| Tarea | API Recomendada | Dificultad |
|-------|-----------------|------------|
| Compilar Kotlin/Native | `./gradlew :domain:compileKotlinIosArm64 :data:compileKotlinIosArm64` | Baja |
| Generar .xcframework | `./gradlew :data:assembleXCFramework` | Baja |
| Base de datos | SQLDelight (KMP) — migrar SQLiteDatabase a .sq files | Media |
| NFC (lectura DNIe) | CoreNFC + implementar PACE en Swift | Alta |
| Bluetooth (impresora Zebra) | CoreBluetooth + protocolo CPCL manual | Alta |
| Cámara (escaneo documentos) | AVFoundation + Vision + CoreImage | Alta |
| Localización | CLLocationManager (CoreLocation) | Media |
| PDF | UIGraphicsPDFRenderer (UIKit) | Media |
| Assets (JSON, fuentes, imágenes) | NSBundle.mainBundle | Baja |
| UI completa | Compose Multiplatform (`ComposeUIViewController`) | Media |
| Koin para iOS | `startKoin { modules(iosModule) }` | Baja |
| Crear proyecto Xcode | Xcode + Swift Package Manager para .xcframework | Media |

**Nota**: DNIe requiere `CoreNFC` con entitlement `com.apple.developer.nfc.readersession`. La librería dniedroid es Android-specific y no tiene equivalente iOS; habrá que implementar PACE en Swift/Kotlin-Native si se desea leer DNIe en iOS. La impresora Zebra no tiene SDK oficial para iOS — habrá que implementar comunicación CPCL/ZPL directamente sobre CoreBluetooth.

---

## 14. Estrategia de Pruebas

### 14.1 Pirámide de Tests

```mermaid
graph BT
    UNIT[Tests Unitarios<br/>:domain + :data commonTest<br/>JUnit puro, sin Android] -->|base| INT
    INT[Tests de Integración<br/>:data androidTest<br/>Robolectric/instrumented<br/>SharedPrefs, SQLite mock/init] -->|medio| UI
    UI[Tests UI<br/>:presentation test<br/>Compose UI Test] -->|cima| MANUAL
    MANUAL[Pruebas Manuales<br/>NFC real, Bluetooth real,<br/>cámara real, impresión real]
```

### 14.2 Cobertura por Capa

| Capa | Tipo de Tests | Framework | Cobertura esperada |
|------|---------------|-----------|-------------------|
| `:domain` | Unit tests | JUnit 4 / kotlin.test | 80%+ (lógica de negocio pura) |
| `:data` commonTest | Unit tests | JUnit 4 | 60%+ (mappers, lógica común) |
| `:data` androidTest | Instrumented | AndroidX Test / Robolectric | 40%+ (SharedPrefs, SQLite, NFC mock) |
| `:presentation` | UI tests | Compose UI Test | 30%+ (screens críticas) |
| `:app-android` | Instrumental | Espresso | Smoke tests |

### 14.3 Tests Críticos Obligatorios

1. **`CalcularPerdidaVigenciaUseCase`** — Toda la matriz de decisión de pérdida de vigencia
2. **`GestionarAtestadoUseCase`** — Guardar/cargar/reset de todas las entidades
3. **`DocumentoPrinterRepository`** — Generación PDF no falla con datos válidos
4. **`JuzgadosRepository`** — Carga jerárquica CCAA → Provincia → Municipio → Sede
5. **`PaisesRepository`** — `withSpainFirst()` ordena correctamente

---

## 15. Glosario

| Término | Definición |
|---------|------------|
| **Atestado** | Documento policial que recoge los hechos de una infracción. La entidad principal de SinCarnet. |
| **DNIe** | Documento Nacional de Identidad electrónico español. Léible vía NFC con CAN. |
| **CAN** | Card Access Number: 6 dígitos requeridos para autenticación PACE del DNIe. |
| **CPCL** | Command Programming Language: lenguaje de comandos para impresoras Zebra. |
| **KMP** | Kotlin Multiplatform. Permite compilar código Kotlin a JVM, Android, iOS, etc. |
| **CMP** | Compose Multiplatform. Extiende Jetpack Compose a Kotlin Multiplatform (Android + iOS + Desktop). |
| **expect/actual** | Mecanismo KMP: `expect` declara una API en commonMain, `actual` la implementa por plataforma. |
| **Koin** | Framework de inyección de dependencias para Kotlin. Compatible con KMP. |
| **StateFlow** | Flujo reactivo de Kotlin Coroutines que emite valor de estado a observadores. |
| **UseCase / Interactor** | Clase que encapsula una operación de negocio atómica. Depende de repositorios. |
| **Repository Pattern** | Patrón que abstrae el acceso a datos mediante interfaces, permitiendo múltiples implementaciones. |
| **SDD** | Software Design Document. Este documento. |
| **NavHost** | Componente de Navigation Compose que gestiona el back-stack de composables. |
| **Scaffold** | Componente de Material 3 que provee estructura básica de pantalla (top bar, FAB, etc.). |
| **ReaderMode** | Modo NFC de Android donde la Activity recibe etiquetas detectadas vía callback en vez de Intent dispatch. |
| **PACE** | Password Authenticated Connection Establishment. Protocolo del DNIe para autenticación NFC. |

---

## Apéndice A: Mapa de Archivos Actual → Módulo Destino

| Archivo actual (`app/src/main/java/com/oscar/sincarnet/`) | Módulo destino | Ruta nueva |
|---------------------------------------------------------|----------------|------------|
| `MainActivity.kt` | `:app-android` | `.../MainActivity.kt` (simplificado) |
| `SplashScreen.kt` | `:presentation` | `presentation/screens/SplashScreen.kt` |
| `CasesScreen.kt` | `:presentation` | `presentation/screens/CasesScreen.kt` |
| `ExpiredValidityScreen.kt` | `:presentation` | `presentation/screens/ExpiredValidityScreen.kt` |
| `JudicialSuspensionScreen.kt` | `:presentation` | `presentation/screens/JudicialSuspensionScreen.kt` |
| `WithoutPermitScreen.kt` | `:presentation` | `presentation/screens/WithoutPermitScreen.kt` |
| `SpecialCasesScreen.kt` | `:presentation` | `presentation/screens/SpecialCasesScreen.kt` |
| `ConsultaJuzgadosScreen.kt` | `:presentation` | `presentation/screens/ConsultaJuzgadosScreen.kt` |
| `TomaDatosAtestadoScreen.kt` | `:presentation` | `presentation/screens/TomaDatosAtestadoScreen.kt` |
| `DatosOcurrenciaDelitScreen.kt` | `:presentation` | `presentation/screens/DatosOcurrenciaDelitScreen.kt` |
| `DatosPersonaInvestigadaScreen.kt` | `:presentation` | `presentation/screens/DatosPersonaInvestigadaScreen.kt` |
| `DatosVehiculoScreen.kt` | `:presentation` | `presentation/screens/DatosVehiculoScreen.kt` |
| `DatosJuzgadoAtestadoScreen.kt` | `:presentation` | `presentation/screens/DatosJuzgadoAtestadoScreen.kt` |
| `DatosActuantesScreen.kt` | `:presentation` | `presentation/screens/DatosActuantesScreen.kt` |
| `ManifestacionScreen.kt` | `:presentation` | `presentation/screens/ManifestacionScreen.kt` |
| `FirmasAtestadoScreen.kt` | `:presentation` | `presentation/screens/FirmasAtestadoScreen.kt` |
| `FirmaManuscritaScreen.kt` | `:presentation` | `presentation/screens/FirmaManuscritaScreen.kt` |
| `BluetoothPrinterScreen.kt` | `:presentation` | `presentation/screens/BluetoothPrinterScreen.kt` |
| `DocumentScannerScreen.kt` | `:presentation` | `presentation/screens/DocumentScannerScreen.kt` |
| `SharedComponents.kt` | `:presentation` | `presentation/components/SharedComponents.kt` |
| `AboutDialog.kt` | `:presentation` | `presentation/components/AboutDialog.kt` |
| `PerdidaVigenciaFuntion.kt` | `:presentation` | `presentation/components/PerdidaVigenciaFuntionCard.kt` |
| `ui/theme/Color.kt` | `:presentation` | `presentation/theme/Color.kt` |
| `ui/theme/Theme.kt` | `:presentation` | `presentation/theme/Theme.kt` |
| `ui/theme/Type.kt` | `:presentation` | `presentation/theme/Type.kt` |
| `PersonaInvestigadaStorage.kt` | `:data` | `data/repository/PersonaInvestigadaRepositoryImpl.kt` |
| `VehiculoStorage.kt` | `:data` | `data/repository/VehiculoRepositoryImpl.kt` |
| `ActuantesStorage.kt` | `:data` | `data/repository/ActuantesRepositoryImpl.kt` |
| `ManifestacionStorage.kt` | `:data` | `data/repository/ManifestacionRepositoryImpl.kt` |
| `JuzgadoAtestadoStorage.kt` | `:data` | `data/repository/JuzgadoAtestadoRepositoryImpl.kt` |
| `OcurrenciaDelitStorage.kt` | `:data` | `data/repository/OcurrenciaDelitoRepositoryImpl.kt` |
| `AtestadoInicioStorage.kt` | `:data` | `data/repository/AtestadoInicioRepositoryImpl.kt` |
| `BluetoothPrinterStorage.kt` | `:data` | `data/repository/BluetoothConfigRepositoryImpl.kt` |
| `JuzgadosDataSource.kt` | `:data` | `data/datasource/JuzgadosRepositoryImpl.kt` |
| `NationalityUtils.kt` | `:data` | `data/datasource/PaisesRepositoryImpl.kt` |
| `NfcTagRepository.kt` | `:domain` | `domain/repository/NfcTagRepository.kt` (interface) |
| `NfcDniReader.kt` | `:data` | `data/datasource/nfc/NfcDniReaderRepositoryImpl.kt` |
| `AtestadoPdfGenerator.kt` | `:data` | `data/pdf/AtestadoPdfGenerator.kt` |
| `AtestadoContinuousPdfGenerator.kt` | `:data` | `data/pdf/AtestadoContinuousPdfGenerator.kt` |
| `AtestadoSignaturePdfAdapter.kt` | `:data` | `data/pdf/AtestadoSignaturePdfAdapter.kt` |
| `DocumentPrinter.kt` | `:data` | `data/print/DocumentPrinter.kt` |
| `BluetoothPrinterUtils.kt` | `:data` | `data/print/BluetoothPrinterUtils.kt` |
| `BluetoothPrinterPolicy.kt` | `:data` | `data/print/BluetoothPrinterPolicy.kt` (model → `:domain` si no usa Android) |
| `ZebraPrinterProbe.kt` | `:data` | `data/print/ZebraPrinterProbe.kt` |
| `PrintProgress.kt` | `:domain` | `domain/model/PrintProgress.kt` |
| `Printsignatures.kt.kt` | `:data` | `data/print/PrintSignatures.kt` (fix double .kt) |
| `ImprimirAtestadoCompleto.kt` | `:data` | `data/print/ImprimirAtestadoCompleto.kt` |
| `CitacionDocumentLoader.kt` | `:data` | `data/document/CitacionDocumentLoader.kt` |
| `ManifestacionDocumentLoader.kt` | `:data` | `data/document/ManifestacionDocumentLoader.kt` |
| `DocumentScanUtils.kt` | `:data` | `data/camera/DocumentScanUtils.kt` |
| `assets/databases/*` | `:app-android` | `app-android/src/main/assets/databases/` |
| `assets/docs/*` | `:app-android` | `app-android/src/main/assets/docs/` |
| `assets/fonts/*` | `:app-android` | `app-android/src/main/assets/fonts/` |
| `assets/icons/*` | `:app-android` | `app-android/src/main/assets/icons/` |
| `assets/images/*` | `:app-android` | `app-android/src/main/assets/images/` |

---

## Apéndice B: Comando de Verificación

Tras cada fase, ejecutar para verificar que todo compila y los tests pasan:

```bash
# Compilar Debug APK
./gradlew :app-android:assembleDebug

# Ejecutar tests unitarios
./gradlew :domain:allTests
./gradlew :data:testDebugUnitTest
./gradlew :presentation:testDebugUnitTest

# Ejecutar tests instrumentados (requiere dispositivo/emulador)
./gradlew :app-android:connectedAndroidTest

# Generar documentación Dokka
./gradlew :app-android:dokkaGeneratePublicationHtml
```