# ReadXML

Organizador de facturas electrónicas (CFDI). Lee los XML de la carpeta `XMLS/`, obtiene el RFC y el nombre del emisor (`cfdi:Emisor`) y copia cada XML junto con su PDF a una carpeta por proveedor dentro de `proveedores/`. Lleva un registro en texto de los archivos procesados y de los RFC de proveedores en `registros_txt/`.

## Flujo

1. Valida que exista `XMLS/`. Si faltan los archivos de registro, los crea vacíos.
2. Carga los XML de `XMLS/` y los registros de texto en sus `HashSet`.
3. Para cada XML de la carpeta:
   - Registra su nombre en `registros_txt/nombres_archivos_xml` (si no estaba).
   - Lee el XML; si está roto, continúa con el siguiente.
   - Obtiene el `Rfc` del emisor; si viene vacío, continúa con el siguiente.
   - Obtiene el `Nombre` del emisor.
   - Registra el RFC en `registros_txt/rfcs_proveedores` (si no estaba).
   - Crea `proveedores/<NOMBRE>/` si no existe.
   - Copia el XML y el PDF con el mismo nombre a esa carpeta (si no están ya).

## Errores conocidos

### 1. Los registros de texto no se usan para decidir nada
Los archivos de `registros_txt/` se escriben en cada ejecución, pero ninguna decisión depende de ellos: `isThisNewFile()` y `proveedorExist()` existen pero no se llaman. Hay que decidir si son solo bitácora (y quitar las cargas innecesarias, incluida la de `loadFileXmlNamesInHash()` dentro del ciclo) o si deben evitar el reprocesamiento. Lo que hoy evita duplicados es la verificación `Files.exists(destino)`.

### 2. El proveedor se identifica por nombre, pero se registra por RFC
Las carpetas se crean con el `Nombre` del emisor, pero el registro guarda el `Rfc`. Dos RFC distintos con el mismo nombre terminan en la misma carpeta (por ejemplo, `pruaba.xml` con `MEM840706QH3` y `kjhasgdhjhasgdg.xml` con `MEM840706QH4`, ambos en `MEMOMEDIA/`). Conviene nombrar las carpetas por RFC o como `RFC - NOMBRE`.

### 3. El nombre de la carpeta al crearla no coincide con el de la copia
`createNewProveedorDirectory()` reemplaza los caracteres especiales por `_` y pasa el nombre a mayúsculas, pero `copyXmlToDirectory()` y `copyPdfToDirectory()` usan el nombre original. Con un nombre como `ACME S.A./C.V.` se crea `ACME S.A._C.V.` y la copia falla. Hay que limpiar el nombre una sola vez en `main` y usar ese valor en las tres funciones.

### 4. Si falta el `Nombre`, los archivos se copian en la raíz de `proveedores/`
`getAttribute("Nombre")` devuelve `""` (no `null`) cuando el atributo no existe, así que la ruta destino queda como `proveedores/` y el XML y el PDF se copian sueltos ahí. Hay que validar con `isBlank()`, igual que con el RFC.

### 5. Los XML sin RFC se omiten sin avisar
Cuando el XML no tiene el atributo `Rfc` (por ejemplo, `F635730_0fd6fa6e-f1b3-48c9-eeca-8a98fae22750.xml`), solo se imprime `RFC: ` vacío. El mensaje "No se encontró RFC" solo aparece si no existe el nodo `cfdi:Emisor`. Además, el nombre del archivo queda registrado en `nombres_archivos_xml` como si se hubiera procesado.

### 6. Detalles menores
- La validación de `RUTA_NOMBRES_ARCHIVOS_XML_TXT` en `main` imprime `RUTA_DIR_ARCHIVOS_XML` en lugar de la ruta del archivo de texto.
- Las validaciones `NOMBRES_ARCHIVOS_XML_HASH == null` y `RFCS_PROVEEDORES_HASH == null` nunca se cumplen, porque los sets son `final` y se crean vacíos; deberían usar `.isEmpty()`.
- `rutaXmlDestino`, `UUIDS_LIST` y los imports `Optional` y `ArrayList` no se usan.
- En `copyPdfToDirectory()`, el `replaceAll` de `.xml` a `.pdf` no tiene efecto, porque ya recibe el nombre del PDF.
- `factory.setNamespaceAware(true)` se llama después de `newDocumentBuilder()`, por lo que no tiene efecto.
- Las rutas son absolutas (`/Users/martin/...`), así que el proyecto no funciona en otra máquina sin modificarlas.

## Pendientes
- Obtener el UUID del Timbre Fiscal Digital (`tfd:TimbreFiscalDigital`); el código está comentado al final de `main`.
- NodeList tfdNodes = doc.getElementsByTagName("tfd:TimbreFiscalDigital");
  if (tfdNodes.getLength() > 0) {
  Element tfd = (Element) tfdNodes.item(0);
  String uuid = tfd.getAttribute("UUID");
  System.out.println("UUID: " + uuid);
  }
