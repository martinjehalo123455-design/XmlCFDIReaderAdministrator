# ReadXML

Organizador de facturas electrónicas (CFDI). Lee los XML de la carpeta `XMLS/`, obtiene el RFC y el nombre del emisor (`cfdi:Emisor`) y copia cada XML junto con su PDF a una carpeta por proveedor dentro de `proveedores/`. Lleva un registro en texto de los RFC de proveedores en `registros_txt/rfcs_proveedores`.

## Flujo

1. Valida que exista `XMLS/`. Si falta `registros_txt/rfcs_proveedores`, lo crea vacío.
2. Carga los XML de `XMLS/` (solo archivos, no carpetas) y los RFC registrados en un `HashSet`.
3. Para cada XML de la carpeta:
   - Lee el XML; si está roto o tiene DOCTYPE, continúa con el siguiente.
   - Obtiene el `Rfc` del emisor; si no existe o viene vacío, continúa con el siguiente.
   - Obtiene el `Nombre` del emisor y lo limpia para usarlo como carpeta; si no existe o queda vacío, continúa con el siguiente.
   - Registra el RFC en `registros_txt/rfcs_proveedores` (si no estaba).
   - Crea `proveedores/<NOMBRE>/` si no existe.
   - Copia el XML y el PDF con el mismo nombre a esa carpeta (si no están ya).

Cada ejecución revisa todos los XML. Lo que evita duplicados es la verificación `Files.exists(destino)` antes de copiar, así que si se borra `proveedores/`, la siguiente ejecución vuelve a copiar todo.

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

## Errores conocidos

### 1. El proveedor se identifica por nombre, pero se registra por RFC
Las carpetas se crean con el `Nombre` del emisor, pero el registro guarda el `Rfc`. Dos RFC distintos con el mismo nombre terminan en la misma carpeta (por ejemplo, `pruaba.xml` con `MEM840706QH3` y `kjhasgdhjhasgdg.xml` con `MEM840706QH4`, ambos en `MEMOMEDIA/`). Conviene nombrar las carpetas por RFC o como `RFC - NOMBRE`.

### 2. Los XML omitidos no siempre avisan
- Sin `Rfc` o sin nodo `cfdi:Emisor`: se omiten sin ningún mensaje.
- Sin `Nombre`: se imprime `RFC: ...` y luego se omite sin explicar por qué.

### 3. Detalles menores
- `getEmisorName()` ya no revisa si existe el nodo `cfdi:Emisor`; si se llamara con un XML sin emisor, lanzaría `NullPointerException`. Hoy no pasa porque `main` solo la llama después de obtener el RFC.
- `createNewProveedorDirectory()` vuelve a aplicar `toUpperCase()` (innecesario), no revisa el resultado de `mkdirs()` y su comentario dice "Guarda el RFC de un proveedor".
- `NOMBRES_ARCHIVOS_XML_HASH`, la validación `== null` en `main` y el import `ArrayList` ya no se usan. El archivo `registros_txt/nombres_archivos_xml` también sobra.
- El mensaje cuando falta `rfcs_proveedores` dice "No se encuentra el directorio", pero es un archivo.
- En `copyPdfToDirectory()`, el `replaceAll` de `.xml` a `.pdf` no tiene efecto, porque ya recibe el nombre del PDF.
- Las rutas son absolutas (`/Users/martin/...`), así que el proyecto no funciona en otra máquina sin modificarlas.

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
