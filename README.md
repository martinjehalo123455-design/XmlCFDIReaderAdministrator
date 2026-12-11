# ReadXML

Organizador de facturas electrónicas (CFDI). Lee los XML de la carpeta `XMLS/`, obtiene el RFC y el nombre del emisor (`cfdi:Emisor`) y copia cada XML junto con su PDF a una carpeta por proveedor dentro de `proveedores/`. Lleva un registro en texto de los RFC de proveedores en `registros_txt/rfcs_proveedores`.

Después de procesar los XML que ya están en la carpeta, el programa se queda vigilándola y procesa automáticamente cada XML o PDF nuevo que se agregue. Se puede usar con una ventana (Swing) o desde la consola.

## Cómo usarlo

| Modo | Clase a ejecutar | Carpetas |
|---|---|---|
| Ventana | `VentanaLeerXML` | Se eligen con los botones "Elegir..." y se recuerdan entre ejecuciones |
| Consola | `LeerXML` | Las rutas fijas al inicio de `LeerXML.java` |

En la ventana:
1. Elegir la carpeta de XML y la carpeta de proveedores.
2. Presionar **Iniciar vigilancia**. Se procesan los XML que ya están en la carpeta y después los que vayan llegando.
3. Cada factura aparece en la tabla con su hora, archivo, RFC, proveedor y cómo terminó la copia del XML y del PDF ("Copiado" en verde, errores en rojo).
4. **Detener** pausa la vigilancia. Al volver a iniciar, la tabla se limpia y se revisan otra vez todos los XML.

En consola, el programa no termina solo: se detiene con Ctrl+C o con el botón de stop de IntelliJ.

## Flujo

1. Valida que exista la carpeta de XML. Si falta `registros_txt/rfcs_proveedores`, lo crea vacío.
2. Empieza a vigilar la carpeta de XML (antes de leerla, para no perder archivos que lleguen mientras se procesan los existentes).
3. Carga los XML de la carpeta (solo archivos, no carpetas) y los RFC registrados en un `HashSet`.
4. Para cada XML (los que ya estaban y los que van llegando), `processXmlFile()`:
   - Lee el XML; si está roto o tiene DOCTYPE, continúa con el siguiente.
   - Obtiene el `Rfc` del emisor; si no existe o viene vacío, continúa con el siguiente.
   - Obtiene el `Nombre` del emisor y lo limpia para usarlo como carpeta; si no existe o queda vacío, continúa con el siguiente.
   - Registra el RFC en `registros_txt/rfcs_proveedores` (si no estaba).
   - Crea `proveedores/<NOMBRE>/` si no existe.
   - Copia el XML y el PDF con el mismo nombre a esa carpeta (si no están ya).
   - Avisa el resultado (`ResultadoXml`) a la ventana, si se está usando.
5. Se queda esperando archivos nuevos (ver [Detección automática](#detección-automática-de-archivos-nuevos)).

Cada inicio revisa todos los XML. Lo que evita duplicados es la verificación `Files.exists(destino)` antes de copiar, así que si se borra `proveedores/`, el siguiente inicio vuelve a copiar todo.

## Cambios realizados

### Lectura del XML (`getLectorXmlDocument()`)
- Se bloquea DOCTYPE (`disallow-doctype-decl`). Ningún CFDI legítimo lo usa, y así el parser no intenta conectarse a internet ni procesa entidades externas.
- `builder.setErrorHandler(null)` evita el mensaje duplicado `[Fatal Error]` en la consola; solo queda el mensaje propio con el nombre del archivo.
- Se quitó `setNamespaceAware(true)`, que no tenía efecto porque se llamaba después de crear el `DocumentBuilder`.

### Filtro de archivos (`getXmlFilesFromDirectory()`)
- El filtro usa `file.isFile()`, así que una carpeta llamada `algo.xml` ya no se intenta leer como XML.

### Nombre de la carpeta del proveedor (`getCleanProveedorName()`)
- El nombre se limpia una sola vez en `getEmisorName()` y ese mismo valor se usa para crear la carpeta y para copiar, así que siempre coinciden.
- La limpieza reemplaza caracteres no permitidos (`\ / : * ? " < > |`) por `_`, une espacios repetidos, quita espacios y puntos al final y pasa a mayúsculas. Ejemplo: `"  Acme S.A./C.V.  "` → `ACME S.A._C.V`.
- Si el XML no trae `Nombre`, se omite en lugar de copiarse a `proveedores/null/` o a la raíz de `proveedores/`.

### Validación del RFC (`getEmisorRfc()`)
- Se valida con `isBlank()`, porque `getAttribute()` devuelve `""` (no `null`) cuando el atributo no existe. Los XML sin RFC ya no se copian ni escriben líneas vacías en el registro.

### Registro de RFC (`writeRfcProveedorInTxt()`)
- Antes de escribir, `endsWithNewLine()` revisa si el archivo termina en salto de línea. Si no (por ejemplo, porque se editó a mano), agrega uno para que el RFC nuevo no quede pegado al anterior (`MEM840706QH5NUEVO123456A`).

### Registro de nombres de archivos
- Se eliminó `registros_txt/nombres_archivos_xml` del flujo. No se usaba para decidir nada y marcaba como procesados los XML rotos.

### Procesamiento de un XML (`processXmlFile()`)
- El cuerpo del `for` que estaba en `main` se movió a `processXmlFile(File xml)`, para usarlo tanto con los XML que ya están en la carpeta como con los que llegan después.
- Devuelve `false` solo cuando el XML no se pudo leer (puede que aún se esté copiando y valga la pena reintentar). En los demás casos devuelve `true`.
- `copyXmlToDirectory()` y `copyPdfToDirectory()` devuelven cómo terminó la copia: `"Copiado"`, `"Ya existía"`, `"No encontrado"` o `"Error al copiar"`.

### Detección automática de archivos nuevos
Se usa `WatchService` (`java.nio.file`), que avisa al programa cuando se crea un archivo en la carpeta, sin tener que volver a escanearla.

- **`createXmlDirectoryWatcher()`** registra la carpeta para eventos `ENTRY_CREATE`. Se llama antes de leer la carpeta, para que un archivo que llegue mientras se procesan los existentes no se pierda (en ese caso puede procesarse dos veces, pero no se duplica nada).
- **`watchXmlDirectory()`** espera eventos y procesa los archivos nuevos:
  - Si llega un `.pdf`, se procesa su `.xml`. Así, si el PDF llega después del XML, se copia el PDF que faltaba.
  - Los nombres de cada lote de eventos se juntan en un `LinkedHashSet`, así que un XML y su PDF que llegan juntos se procesan una sola vez.
- **Archivos a medio copiar:** `waitUntilFileIsComplete()` espera a que el tamaño del archivo no cambie durante 2 segundos (revisa cada 500 ms, máximo 60 segundos) antes de leerlo o copiarlo.
- **Reintentos:** si aun así el XML no se puede leer, se reintenta cada `SEGUNDOS_ENTRE_REINTENTOS` (5) segundos, hasta `MAX_REINTENTOS_XML` (3) veces. Mientras hay reintentos pendientes, se usa `watcher.poll(5, SECONDS)` en lugar de `watcher.take()` para no quedarse bloqueado. Si el archivo se borra, se deja de reintentar.
- **Espera en paralelo del XML y el PDF:** la espera del PDF corre en otro hilo (`HILO_ESPERA_PDF`, un `ExecutorService` con un hilo virtual) mientras el hilo principal espera al XML. Si el XML no termina de copiarse o se detiene la vigilancia, la espera del PDF se cancela. El procesamiento (`processXmlFile`) sigue en un solo hilo, porque `RFCS_PROVEEDORES_HASH`, el archivo de RFC y la creación de carpetas no son seguros para varios hilos a la vez.

Tiempos medidos en macOS con OpenJDK 27, desde que se copia el archivo hasta que aparece en la carpeta del proveedor:

| Caso | Tiempo |
|---|---|
| Solo XML | 2 a 4 s |
| XML con su PDF | 2 a 3 s |

Casi todo ese tiempo es la espera de 2 segundos para asegurar que el archivo terminó de copiarse; la detección en sí tarda menos de 2 segundos.

### Interfaz gráfica (`VentanaLeerXML`)
- Ventana Swing (viene con Java, no necesita librerías extra) con el estilo del sistema operativo.
- Elegir la carpeta de XML y la de proveedores con `JFileChooser`. Las carpetas se guardan con `java.util.prefs.Preferences` (nodo `ReadXML`) para la próxima vez.
- Botones **Iniciar vigilancia** y **Detener**. Mientras se vigila no se pueden cambiar las carpetas.
- La vigilancia corre en un hilo aparte (`vigilancia-xml`) para que la ventana no se congele. **Detener** interrumpe ese hilo.
- Tabla de facturas: si un XML se vuelve a procesar (por ejemplo, cuando llega su PDF), se actualiza su fila en lugar de agregar otra. Se puede ordenar con clic en los encabezados.
- Barra de estado con "Vigilando...", "Detenido" o el error (por ejemplo, si la carpeta no existe).

Cambios en `LeerXML` para conectarlo con la ventana:
- `main` ahora solo llama a **`processAndWatch()`**, que contiene la lógica que antes estaba en `main`. Lo usan la consola y la ventana. Se detiene interrumpiendo su hilo (lanza `InterruptedException`); también revisa la interrupción entre XML durante el procesamiento inicial.
- Si la carpeta de XML no existe, `processAndWatch()` lanza `IllegalStateException` con el mensaje. En consola se imprime igual que antes.
- `record ResultadoXml(archivo, rfc, proveedor, estadoXml, estadoPdf)` y `setResultadoListener()`: `processXmlFile()` avisa el resultado de cada XML. En consola el listener no hace nada.
- `setRutaDirArchivosXml()` / `setRutaDirProveedores()` (y sus getters) para cambiar las carpetas. Agregan `/` al final si falta.

## Errores conocidos

### 1. El proveedor se identifica por nombre, pero se registra por RFC
Las carpetas se crean con el `Nombre` del emisor, pero el registro guarda el `Rfc`. Dos RFC distintos con el mismo nombre terminan en la misma carpeta (por ejemplo, `pruaba.xml` con `MEM840706QH3` y `kjhasgdhjhasgdg.xml` con `MEM840706QH4`, ambos en `MEMOMEDIA/`). Conviene nombrar las carpetas por RFC o como `RFC - NOMBRE`.

### 2. En consola, los XML omitidos no siempre avisan
En la ventana sí aparecen en la tabla ("Sin RFC de emisor", "Sin nombre de emisor"), pero en consola:
- Sin `Rfc` o sin nodo `cfdi:Emisor`: se omiten sin ningún mensaje.
- Sin `Nombre`: se imprime `RFC: ...` y luego se omite sin explicar por qué.

### 3. Un XML realmente roto muestra el error varias veces
Por los reintentos, un XML dañado imprime "No se pudo leer el XML" 4 veces (el intento original y 3 reintentos) antes de descartarse.

### 4. Detalles menores
- `getEmisorName()` ya no revisa si existe el nodo `cfdi:Emisor`; si se llamara con un XML sin emisor, lanzaría `NullPointerException`. Hoy no pasa porque `processXmlFile()` solo la llama después de obtener el RFC.
- `createNewProveedorDirectory()` vuelve a aplicar `toUpperCase()` (innecesario), no revisa el resultado de `mkdirs()` y su comentario dice "Guarda el RFC de un proveedor".
- `NOMBRES_ARCHIVOS_XML_HASH` y su validación `== null` en `processAndWatch()` ya no se usan (el `Set` nunca es `null`). El archivo `registros_txt/nombres_archivos_xml` también sobra.
- El mensaje cuando falta `rfcs_proveedores` dice "No se encuentra el directorio", pero es un archivo.
- En `copyPdfToDirectory()`, el `replaceAll` de `.xml` a `.pdf` no tiene efecto, porque ya recibe el nombre del PDF.
- `createTxtFileRFCs()` genera un aviso del compilador porque la variable `writer` no se usa (el archivo sí se crea).
- Las rutas por defecto son absolutas (`/Users/martin/...`). En la ventana se pueden cambiar la carpeta de XML y la de proveedores, pero `registros_txt/` sigue fija en el código, y en modo consola todas lo están.
- Solo se vigila la carpeta de XML, no sus subcarpetas.

## Pendientes
- Obtener el UUID del Timbre Fiscal Digital (`tfd:TimbreFiscalDigital`):

  ```java
  NodeList tfdNodes = doc.getElementsByTagName("tfd:TimbreFiscalDigital");
  if (tfdNodes.getLength() > 0) {
      Element tfd = (Element) tfdNodes.item(0);
      String uuid = tfd.getAttribute("UUID");
      System.out.println("UUID: " + uuid);
  }
  ```
