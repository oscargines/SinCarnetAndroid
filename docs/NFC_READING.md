# Lectura NFC del DNIe

## Alcance

La lectura del DNI electrónico se ejecuta únicamente en Android. El flujo usa el
`ReaderMode` de `NfcAdapter` para detectar el documento y `jmulticard-2.0` para
establecer PACE mediante `IsoDep` y extraer los grupos de datos del DNIe.

## Flujo de lectura

1. El usuario introduce el CAN de seis dígitos. El campo utiliza teclado numérico
   y la validación solo acepta enteros.
2. `MainActivity.enableNfcReaderModeForDniRead()` devuelve `NfcAvailability`:
   - `READY`: se activa `ReaderMode` con NFC-A/NFC-B y se omite la comprobación NDEF.
   - `DISABLED` / `UNSUPPORTED` / `ERROR`: se muestra el motivo en el diálogo CAN
     y **no** se abre la espera (evita quedarse colgado sin posibilidad de leer).
3. El callback de `ReaderMode` publica el `Tag` detectado en `NfcTagRepository`
   mediante un canal `CONFLATED` con su timestamp. No hay polling.
4. `NfcReadingHelper` espera de forma suspendida (`NfcTagRepository.nextTag()`)
   con un timeout de 60 s, acepta únicamente un tag detectado después del inicio
   del intento y mantiene `ReaderMode` activo mientras se ejecuta la lectura.
5. `NfcDniReader` crea `MrtdKeyStoreImpl`, ejecuta `engineLoad` y obtiene DG1 y
   DG13. Los fallos se clasifican en `NfcReadFailure` (`TAG_OUT_OF_DATE`,
   `CARD_REJECTED`, `TAG_LOST`, `MISSING_LIBRARY`, etc.).
6. Al terminar, se limpia el tag almacenado y se desactiva `ReaderMode`. Si la
   conexión falla, el reintento exige detectar el documento de nuevo.

### Tag caducado ("Tag is out of date")

Un `android.nfc.Tag` deja de ser válido en cuanto el servicio NFC vuelve a
descubrir la etiqueta; usarlo después lanza
`SecurityException: Permission Denial: Tag (ID: ...) is out of date`.

Para evitarlo:

- El tag se entrega de forma **inmediata** por el canal; no se reutiliza un
  `Tag` almacenado de un intento anterior (`NfcTagRepository.clear()` antes de
  cada intento y tras cada lectura).
- `NfcDniReader` captura `SecurityException` y la traduce a
  `NfcReadFailure.TAG_OUT_OF_DATE`, que se muestra como *"El documento se ha
  movido o retirado durante la lectura..."*.
- El usuario **nunca** ve el texto crudo de una excepción: los errores se
  muestran con recursos de cadena localizados (`NfcUiError`).

### Sin intent-filter NFC

El manifest **no** declara `android.nfc.action.TAG_DISCOVERED`. La lectura se
hace exclusivamente vía `ReaderMode` bajo demanda. El filtro se eliminó a
propósito porque:

- Permitía que un `Tag` entrara por `onNewIntent` en paralelo a `ReaderMode`,
  sustituyendo el tag esperado.
- Hacía que la app se abriera sola al acercar cualquier tag.
- Activaba en Android 16 la lista/aviso *"Launch via NFC"*, que el usuario
  podía interpretar como un error de permisos.

### NFC desactivado o no disponible

`enableNfcReaderModeForDniRead()` informa del estado real (`DISABLED`,
`UNSUPPORTED`, `ERROR`). En esos casos se muestra un mensaje localizado en el
propio diálogo CAN y la espera nunca inicia. El timeout de 60 s sin documento
también cierra la espera y desactiva `ReaderMode`.

## Dependencias y compatibilidad

La combinación actual es deliberada:

| Dependencia | Uso |
|---|---|
| `jmulticard-2.0.jar` | PACE, transporte APDU y acceso a `MrtdKeyStoreImpl` |
| `bcprov-jdk15on:1.50` | Primitivas y clases ASN.1 usadas por jMulticard |
| `bcpkix-jdk15on:1.50` | CMS/PKIX usados durante la validación criptográfica |
| `dniedroid-release.jar` | Tipos y decodificación de grupos del DNIe |

`jmulticard-2.0` fue compilado contra la API antigua de Bouncy Castle y referencia
`org.bouncycastle.asn1.DERObjectIdentifier`. Esta clase no está disponible en las
versiones modernas usadas anteriormente, por lo que la aplicación detectaba el
tag correctamente pero fallaba antes de iniciar PACE con `NoClassDefFoundError`.
La comprobación de runtime valida explícitamente esa clase antes de comenzar la
sesión.

Los JAR locales de Bouncy Castle para Android se excluyen porque contienen
SpongyCastle reempaquetado (`org.spongycastle`) y no proporcionan las clases
`org.bouncycastle` que necesita jMulticard. No se deben sustituir estas versiones
sin validar la compatibilidad binaria de toda la cadena NFC.

## Datos extraídos

- DG1: nombre, apellidos, documento, fecha de nacimiento, nacionalidad y sexo.
- DG13: filiación, lugar de nacimiento y domicilio.
- `residenceAddress` se forma como:

  `actualAddress + actualPopulation + actualProvince`

  Los componentes vacíos se omiten y se separan con un espacio. Población y
  provincia también se conservan en `residencePopulation` y `residenceProvince`.

## Diagnóstico

Los tags de log son `MainActivityNfc`, `NfcReadingHelper` y `NfcDniReader`.
Incluyen UID, tecnologías, timestamp de detección, hilo, presencia de `IsoDep`,
estado de conexión, tamaño máximo de transacción, duración y cadena de causas.
El CAN nunca se escribe en los logs.

Para capturar una sesión limpia:

```powershell
adb logcat -c
adb logcat -s MainActivityNfc NfcReadingHelper NfcDniReader
```

Interpretación básica:

- `isoDepPresent=false`: el tag no expone la tecnología necesaria.
- `Tag is out of date` / `TAG_OUT_OF_DATE`: el tag se usó tras quedar obsoleto;
  se reintenta con un tag nuevo.
- `NoClassDefFoundError`: problema de empaquetado o versión de dependencias.
- `IOException`/`TagLostException` durante `engineLoad`: pérdida física del
  documento o de la sesión NFC.
- `CryptoCardException`: CAN incorrecto, documento bloqueado o rechazo de tarjeta.

Los fallos se clasifican en `NfcReadFailure`
(`data/src/commonMain/.../nfc/NfcReadFailure.kt`); el detalle completo queda en
logcat y al usuario solo se muestra un mensaje localizado.

## Fuentes principales

- `app/src/main/java/com/oscar/sincarnet/MainActivity.kt`
- `presentation/src/androidMain/kotlin/com/oscar/sincarnet/NfcReadingHelper.kt`
- `data/src/androidMain/kotlin/com/oscar/sincarnet/data/datasource/nfc/NfcDniReader.kt`
- `data/src/androidMain/kotlin/com/oscar/sincarnet/data/datasource/nfc/NfcTagRepository.kt`
- `data/build.gradle.kts`
