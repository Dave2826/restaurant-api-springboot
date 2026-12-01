# Almacenamiento de imagenes personales

Este documento describe donde se guardan las fotografias subidas desde la
camara o la galeria personal de Flutter, como configurar la ruta y como
respaldarlas junto con la base de datos.

Las imagenes **predeterminadas** de la biblioteca no se tratan aqui: viven en
el classpath (`src/main/resources/static/images/default/`) y se documentan en
[default-images.md](default-images.md).

## Ruta recomendada

La ruta local recomendada para desarrollo es:

```text
C:\Dev\ADA_DATA\uploads\platillos
```

Esta fuera del repositorio, de modo que un `git clean`, un rebuild o un cambio
de rama no afecta a las fotos. En Linux se recomienda un volumen persistente,
por ejemplo:

```text
/var/lib/ada/uploads/platillos
```

## Variables de entorno

| Variable | Uso | Estado |
|---|---|---|
| `ADA_UPLOAD_DIR` | Variable preferida, especifica de ADA | Nueva |
| `APP_UPLOADS_DIR` | Compatibilidad con configuraciones anteriores | Legacy |
| *(ninguna)* | Valor por defecto `uploads/platillos`, solo para desarrollo | Default |

La configuracion efectiva se define en `application.yml`:

```yaml
app:
  uploads:
    dir: ${ADA_UPLOAD_DIR:${APP_UPLOADS_DIR:uploads/platillos}}
```

### Orden de resolucion

1. `ADA_UPLOAD_DIR`
2. Si no esta definida, `APP_UPLOADS_DIR`
3. Si ninguna esta definida, `uploads/platillos` (relativa al directorio de
   trabajo del proceso)

`PlatilloImageStorage` convierte el valor a ruta absoluta al arrancar, crea el
directorio si no existe y lo comparte con `StaticResourceConfig`. Por eso la
escritura y la lectura HTTP siempre apuntan al mismo sitio.

Cuando la ruta efectiva es **relativa**, el backend emite un `WARN` en el log:
el almacenamiento pasa a depender del directorio desde el que se inicio el
proceso. En cualquier entorno persistente debe fijarse una ruta absoluta.

## Configuracion de desarrollo

En PowerShell, antes de arrancar el backend:

```powershell
$env:ADA_UPLOAD_DIR = 'C:\Dev\ADA_DATA\uploads\platillos'
.\gradlew.bat bootRun
```

Si solo se define la variable legacy, la aplicacion sigue funcionando:

```powershell
$env:APP_UPLOADS_DIR = 'C:\Dev\ADA_DATA\uploads\platillos'
.\gradlew.bat bootRun
```

Al arrancar debe aparecer en el log:

```text
Directorio de imagenes de platillos: C:\Dev\ADA_DATA\uploads\platillos
```

## Configuracion de despliegue

- Fijar `ADA_UPLOAD_DIR` con una ruta absoluta.
- En Windows, asegurar que la cuenta del servicio tiene permisos de lectura y
  escritura sobre el directorio.
- En Linux o contenedores, montar un volumen persistente en la ruta indicada;
  el directorio debe sobrevivir al reinicio y a la recreacion del contenedor.
- Si hay varias instancias detras de un balanceador, deben compartir el mismo
  volumen: `dishes.image_url` guarda solo el nombre del archivo y una instancia
  no puede ver lo que escribio otra con un directorio local distinto.
- No es necesario modificar `SecurityConfig`: `/images/**` ya es publico y
  `Image.network` de Flutter no envia cabecera `Authorization`.
- No se han anadido dependencias: se usa el mismo `java.nio.file` de siempre.

## Backup conjunto de base de datos e imagenes

La base de datos guarda URLs relativas como
`/images/platillos/<uuid>.png`. El archivo esta en el directorio configurado.
Un backup de solo una de las dos partes deja imagenes rotas o archivos
huerfanos: **hay que respaldar ambos con la misma ventana de tiempo**.

Procedimiento recomendado:

1. Detener las escrituras (o hacer el backup en una ventana sin cambios).
2. Exportar la base de datos con `pg_dump`.
3. Copiar el directorio de uploads completo a la ubicacion de backup.
4. Registrar la fecha/hora de ambos artefactos en el mismo nombre o manifest.
5. Conservar varias copias con retencion y verificar que se pueden restaurar.

Ejemplo en Windows:

```powershell
$fecha = Get-Date -Format 'yyyyMMdd_HHmmss'
pg_dump -h localhost -U <usuario> restaurant_db > "C:\Dev\ADA_DATA\backups\db_$fecha.sql"
robocopy 'C:\Dev\ADA_DATA\uploads\platillos' "C:\Dev\ADA_DATA\backups\uploads_$fecha" /E /COPY:DAT
```

Sustituir `<usuario>` por el usuario real; no guardar contrasenas en el
script.

## Recuperacion

1. Definir `ADA_UPLOAD_DIR` apuntando al directorio restaurado.
2. Restaurar el dump de la base de datos.
3. Restaurar la copia de uploads en esa misma ruta, conservando los nombres de
   archivo exactos.
4. Arrancar el backend y comprobar en el log la ruta efectiva.
5. Verificar varias URLs `/images/platillos/<archivo>` con `200` y que las
   imagenes se ven en Flutter.
6. No borrar los archivos originales hasta que la verificacion termine.

No hay migraciones ni cambios de esquema: las URLs no codifican la ruta fisica,
por lo que restaurar en otra ruta no obliga a actualizar la base de datos.

## Rollback

- Si `ADA_UPLOAD_DIR` causa problemas, retirarla y usar `APP_UPLOADS_DIR` o
  dejar el valor por defecto.
- Si se migro a una ruta nueva, conservar la ruta anterior como origen de
  respaldo hasta aceptar el resultado; no eliminarla prematuramente.
- Como `dishes.image_url` no cambio, el rollback no requiere SQL ni
  migraciones: basta con apuntar el backend al directorio que contiene esos
  archivos y reiniciar.

## Consideraciones de persistencia

- El directorio por defecto `uploads/platillos` esta ignorado por Git
  (`.gitignore`). Es comodo para desarrollo, pero **no es persistente** frente
  a un clone limpio, un `git clean -fdx` o un despliegue nuevo.
- Las rutas relativas dependen del directorio de trabajo del proceso: el mismo
  JAR arrancado desde otro directorio de trabajo usara otra carpeta.
- Las imagenes se sirven con cache de 1 hora
  (`StaticResourceConfig`). Los nombres son UUID, por lo que no se reutilizan.
- La eliminacion sigue siendo segura: `deleteByPublicUrl` solo actua sobre URLs
  `/images/platillos/` validas, nunca sobre `/images/default/` ni URLs
  externas, y los controladores comprueban `countByImageUrl() == 0` antes de
  borrar, incluido el cambio de imagen mediante `PUT`.
- Las imagenes personales y las predeterminadas estan separadas por prefijo,
  directorio y ciclo de vida. No se copian entre ellas.
- Ambas son publicas por URL; los nombres UUID hacen que adivinar una imagen
  personal sea dificil, pero no sustituyen a un control de acceso. Si en el
  futuro se requiere privacidad, ese diseno se evaluaria por separado.
