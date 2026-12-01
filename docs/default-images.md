# Biblioteca de imagenes predeterminadas

Biblioteca de imagenes reutilizables para los platillos de ADA. El backend las
sirve como recursos estaticos y expone sus metadatos mediante un endpoint
autenticado.

## Endpoint

```http
GET /api/imagenes-predeterminadas
Authorization: Bearer <JWT>
Accept: application/json
```

Respuesta:

```json
[
  {
    "id": "hamburguesa-clasica",
    "nombre": "Hamburguesa clasica",
    "categoria": "Hamburguesas",
    "url": "/images/default/hamburguesas/hamburguesa-clasica.jpg",
    "disponible": true
  }
]
```

- `id`: identificador estable (nombre del archivo sin extension).
- `nombre`: texto legible para la galeria.
- `categoria`: categoria del platillo a la que pertenece.
- `url`: ruta publica relativa al backend.
- `disponible`: `true` cuando el archivo ya existe en el classpath; `false`
  mientras sea un asset pendiente. Flutter filtra los pendientes.

Las imagenes se sirven sin autenticacion en `/images/default/**`, porque
`Image.network` de Flutter no envia el header `Authorization`. El catalogo si
requiere JWT por vivir bajo `/api/**`.

## Especificaciones de los assets

- Formato: **JPEG** real (`.jpg`), firma `FF D8 FF`.
- Resolucion: **800 x 800 px** (relacion 1:1).
- Perfil de color: sRGB (sin perfil ICC incrustado; el codificador usa RGB estandar).
- Calidad de compresion: 80-82 segun el archivo.
- Peso objetivo: **<= 120 KB**. Se priorizo la legibilidad sobre el peso; los
  archivos que superan el objetivo se documentan en la tabla siguiente.
- Sin texto, logotipos, marcas ni marcos.
- Las dos imagenes de tacos originales no eran cuadradas (886x890 y 883x887);
  se recortaron 4 px de altura de forma centrada antes de redimensionar. El
  resto ya era cuadrado (1254x1254) y solo se redimensiono.

## Catalogo definitivo

19 entradas: 18 disponibles y `platillo-generico` pendiente (`disponible=false`,
sin asset). Raiz fisica: `src/main/resources/static/images/default/`.

| ID | Nombre | Categoria | URL | Estado |
|---|---|---|---|---|
| `hamburguesa-clasica` | Hamburguesa clasica | Hamburguesas | `/images/default/hamburguesas/hamburguesa-clasica.jpg` | Disponible |
| `hamburguesa-doble` | Hamburguesa doble | Hamburguesas | `/images/default/hamburguesas/hamburguesa-doble.jpg` | Disponible |
| `hamburguesa-pollo` | Hamburguesa de pollo crujiente | Hamburguesas | `/images/default/hamburguesas/hamburguesa-pollo.jpg` | Disponible |
| `pizza-pepperoni` | Pizza pepperoni | Pizzas | `/images/default/pizzas/pizza-pepperoni.jpg` | Disponible |
| `pizza-margarita` | Pizza margarita | Pizzas | `/images/default/pizzas/pizza-margarita.jpg` | Disponible |
| `pizza-hawaiana` | Pizza hawaiana | Pizzas | `/images/default/pizzas/pizza-hawaiana.jpg` | Disponible |
| `tacos-asada` | Tacos asada | Tacos | `/images/default/tacos/tacos-asada.jpg` | Disponible |
| `tacos-al-pastor` | Tacos al pastor | Tacos | `/images/default/tacos/tacos-al-pastor.jpg` | Disponible |
| `tacos-pollo` | Tacos de pollo | Tacos | `/images/default/tacos/tacos-pollo.jpg` | Disponible |
| `tacos-pollo-salsa-verde` | Tacos de pollo con salsa verde y limon | Tacos | `/images/default/tacos/tacos-pollo-salsa-verde.jpg` | Disponible |
| `ensalada-cesar` | Ensalada Cesar | Ensaladas | `/images/default/ensaladas/ensalada-cesar.jpg` | Disponible |
| `ensalada-fresca` | Ensalada fresca | Ensaladas | `/images/default/ensaladas/ensalada-fresca.jpg` | Disponible |
| `refresco` | Refresco de cola | Bebidas | `/images/default/bebidas/refresco.jpg` | Disponible |
| `limonada` | Limonada de lima | Bebidas | `/images/default/bebidas/limonada.jpg` | Disponible |
| `jugo-naranja` | Jugo de naranja | Bebidas | `/images/default/bebidas/jugo-naranja.jpg` | Disponible |
| `pastel-chocolate` | Pastel de chocolate | Postres | `/images/default/postres/pastel-chocolate.jpg` | Disponible |
| `sundae` | Sundae de tres sabores | Postres | `/images/default/postres/sundae.jpg` | Disponible |
| `pasta-bolonesa` | Pasta bolonesa | Pasta | `/images/default/pasta/pasta-bolonesa.jpg` | Disponible |
| `platillo-generico` | Platillo generico | Otros | `/images/default/otros/platillo-generico.jpg` | **Pendiente** |

Las categorias coinciden con las de la base de datos (`Hamburguesas`, `Pizzas`,
`Tacos`, `Ensaladas`, `Bebidas`, `Postres`) y se agregaron `Pasta` y `Otros`.

## Correspondencia de las 18 imagenes incorporadas

Los originales en `Downloads` no se modificaron. El hash original se registra
para trazabilidad; el hash final corresponde al JPEG generado.

| ID | Archivo de origen | Hash original (12) | Bytes finales | Calidad | Hash final (12) |
|---|---|---|---:|---:|---|
| `hamburguesa-clasica` | `Hamburguesa tropical al atardecer.png` | `78356CA47026` | 115,637 | 82 | `A080F8ED6EB5` |
| `hamburguesa-doble` | `Hamburguesa doble al atardecer tropical.png` | `F32375DEA18C` | 122,613 | 82 | `88D755505898` |
| `hamburguesa-pollo` | `Hamburguesa de pollo crujiente al atardecer.png` | `B6B58A6D5D27` | 119,958 | 82 | `81C9C189E3E7` |
| `pizza-pepperoni` | `Pizza de pepperoni al atardecer tropical.png` | `E559F83B2596` | 144,804 | 80 | `D9A1C6E550AC` |
| `pizza-margarita` | `Pizza Margherita al atardecer tropical.png` | `57E8020BC5DE` | 141,647 | 80 | `45C6B31DB20D` |
| `pizza-hawaiana` | `Pizza hawaiana al atardecer tropical.png` | `296C7791CC15` | 138,650 | 80 | `32F6A38D2FB1` |
| `tacos-asada` | `tacos_asada.png` | `FD1C9143B815` | 129,327 | 80 | `324174341FDE` |
| `tacos-al-pastor` | `tacos_al_pastor.png` | `96C7118009BC` | 124,079 | 80 | `84F4D837241F` |
| `tacos-pollo` | `Tacos de pollo al atardecer tropical.png` | `FCFA86A2BB20` | 124,112 | 80 | `EDEF9E78D545` |
| `tacos-pollo-salsa-verde` | `Tacos de pollo con salsa verde y limón.png` | `A8BDE7A48881` | 128,134 | 80 | `FA06261D796F` |
| `ensalada-cesar` | `Ensalada César tropical al atardecer.png` | `495F560A7F95` | 142,693 | 80 | `689BD3E040C4` |
| `ensalada-fresca` | `Ensalada fresca frente al atardecer tropical.png` | `C5A0D25A7578` | 143,601 | 80 | `273DBF7142BE` |
| `refresco` | `Refresco de cola tropical al atardecer.png` | `AAE7C96D34EB` | 136,313 | 80 | `AE56D115BF3E` |
| `limonada` | `Limonada de lima al atardecer.png` | `8446EF5417CC` | 115,323 | 80 | `65F50530C7F9` |
| `jugo-naranja` | `Jugo de naranja al atardecer tropical.png` | `E06BCA51108C` | 120,784 | 82 | `4E4D4CE58ADB` |
| `pastel-chocolate` | `Rebanada de chocolate al atardecer.png` | `73FF4149FD3F` | 147,053 | 80 | `E733E2289D38` |
| `sundae` | `Sundae de tres sabores al atardecer.png` | `D39B4F3839BB` | 140,780 | 80 | `C1EBDDF91869` |
| `pasta-bolonesa` | `Espaguetis boloñesa al atardecer.png` | `CCA494C1AF3F` | 151,428 | 80 | `B675E37FAAF8` |

Doce archivos superan 120 KB a calidad 80 (entre 122,6 KB y 151,4 KB). No se
redujo mas la compresion para evitar una degradacion excesiva.

## Procedimiento de incorporacion aplicado

1. Verificar repositorio, rama, HEAD y `git status`; preservar cambios previos.
2. Consultar en la BD operativa:
   `SELECT id, image_url FROM dishes WHERE image_url LIKE '/images/default/%';`
   Devuelve 0 filas, por lo que no habia URLs predeterminadas persistidas.
3. Localizar los 18 originales por nombre y hash SHA-256; copiar solo las copias
   a un directorio temporal fuera del repositorio y de `Downloads`.
4. Recortar al cuadrado solo si es necesario, redimensionar a 800x800 con
   interpolacion bicubica de alta calidad y codificar como JPEG (calidad 85, 84,
   82 u 80 segun cumpla el objetivo de peso).
5. Verificar firma `FF D8 FF`, formato JPEG legible, 800x800, peso y hash.
6. Copiar cada JPEG a su carpeta de categoria con el ID como nombre de archivo.
7. Actualizar el catalogo Java, los tests y este documento.

## Como agregar una imagen nueva

1. Agregar el archivo en la carpeta de la categoria correspondiente.
2. Registrar una entrada `Definition` en
   `src/main/java/com/david/restaurantapi/service/DefaultImageCatalog.java`
   con `id` unico, nombre legible, categoria y ruta relativa.
3. Mantener el orden por categoria y el ID igual al nombre del archivo.
4. Ejecutar `.\gradlew.bat test`; las pruebas validan unicidad de IDs y URLs,
   prefijo publico, extension `.jpg`, disponibilidad real, formato JPEG y 800x800.

## Como agregar una categoria nueva

1. Crear la carpeta bajo `src/main/resources/static/images/default/`.
2. Registrar al menos una imagen con esa `categoria` en el catalogo.
3. Si la categoria corresponde a una categoria real de platillos, usar
   exactamente el mismo texto que `dishes.categoria` para facilitar el filtrado
   en Flutter.
4. Actualizar la tabla de este documento.

## Notas de mantenimiento

- Las imagenes predeterminadas **no** se copian a `uploads/platillos` ni se
  eliminan al borrar un platillo: `PlatilloImageStorage.deleteByPublicUrl` solo
  actua sobre el prefijo `/images/platillos/`.
- Se sirven con cache de 1 dia. Si se reemplaza el contenido de un archivo
  conservando el nombre, los clientes podrian ver la version anterior; en ese
  caso es preferible agregar una nueva entrada con otro `id`.
- `platillo-generico` permanece pendiente:Flutter lo oculta porque filtra
  `disponible == true`. No crear el archivo hasta tener una imagen adecuada.
- La documentacion de almacenamiento personal esta en
  [image-storage.md](image-storage.md).
