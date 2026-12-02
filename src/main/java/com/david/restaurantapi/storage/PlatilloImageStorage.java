package com.david.restaurantapi.storage;

import com.david.restaurantapi.config.DishImageStorage;
import com.david.restaurantapi.exception.ImageStorageException;
import com.david.restaurantapi.exception.InvalidImageException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/**
 * Almacenamiento en disco de las imagenes de platillos.
 *
 * <p>El directorio se resuelve una sola vez a una ruta absoluta y se comparte
 * con {@code StaticResourceConfig}, de modo que la escritura y la lectura por
 * HTTP siempre apuntan al mismo lugar sin depender del directorio de trabajo
 * en cada peticion. El directorio se crea al arrancar si no existe.</p>
 *
 * <p>La ruta se configura con {@code app.uploads.dir}, que se resuelve desde
 * {@code ADA_UPLOAD_DIR}, luego {@code APP_UPLOADS_DIR} y finalmente el valor
 * relativo {@code uploads/platillos}. Las rutas relativas dependen del
 * directorio de trabajo del proceso y se advierte en el log al arrancar.</p>
 *
 * <p>El tipo real se determina por la firma binaria del archivo, no por el
 * nombre ni por el Content-Type declarado. Esto permite aceptar clientes que
 * envian {@code application/octet-stream} (como el paquete http de Flutter)
 * y rechaza archivos que solo dicen ser imagenes.</p>
 */
@Component
public class PlatilloImageStorage implements DishImageStorage {

    private static final Logger log = LoggerFactory.getLogger(PlatilloImageStorage.class);

    /** Prefijo publico con el que la API expone cada imagen. */
    public static final String PUBLIC_URL_PREFIX = "/images/platillos/";

    /**
     * Tipos declarados que se aceptan. El tipo real se confirma despues con la
     * firma del archivo. {@code application/octet-stream} es el valor por
     * defecto de {@code MultipartFile.fromPath} en el paquete http de Dart.
     */
    private static final Set<String> ALLOWED_DECLARED_TYPES = Set.of(
            "image/jpeg",
            "image/jpg",
            "image/png",
            "image/webp",
            "image/gif",
            "application/octet-stream");

    private static final byte[] PNG_SIGNATURE = {
            (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A
    };

    private static final byte[] JPEG_SIGNATURE = {
            (byte) 0xFF, (byte) 0xD8, (byte) 0xFF
    };

    private static final byte[] GIF87_SIGNATURE = {'G', 'I', 'F', '8', '7', 'a'};
    private static final byte[] GIF89_SIGNATURE = {'G', 'I', 'F', '8', '9', 'a'};
    private static final byte[] RIFF_SIGNATURE = {'R', 'I', 'F', 'F'};
    private static final byte[] WEBP_SIGNATURE = {'W', 'E', 'B', 'P'};

    private final Path directory;

    public PlatilloImageStorage(
            @Value("${app.uploads.dir:uploads/platillos}") String uploadDir) {

        this.directory = Paths.get(uploadDir).toAbsolutePath().normalize();

        try {
            Files.createDirectories(directory);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "No se pudo crear el directorio de imagenes: " + directory, e);
        }

        if (!directory.isAbsolute()) {
            log.warn("La ruta de imagenes es relativa ({}); el almacenamiento depende "
                    + "del directorio de trabajo. Defina ADA_UPLOAD_DIR con una ruta "
                    + "absoluta en entornos persistentes.", directory);
        }

        log.info("Directorio de imagenes de platillos: {}", directory);
    }

    /** Directorio absoluto donde se guardan las imagenes. */
    public Path getDirectory() {
        return directory;
    }

    /**
     * Guarda la imagen con un nombre generado por el servidor y devuelve el
     * nombre del archivo creado.
     *
     * <p>No se usa el nombre original para evitar colisiones, caracteres
     * invalidos y rutas relativas maliciosas. La extension se toma de la
     * firma binaria real.</p>
     */
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidImageException("El archivo de imagen esta vacio.");
        }

        String declaredType = normalizeContentType(file.getContentType());
        if (declaredType != null && !ALLOWED_DECLARED_TYPES.contains(declaredType)) {
            throw new InvalidImageException(
                    "El archivo debe ser una imagen JPG, PNG, WEBP o GIF.");
        }

        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException e) {
            throw new ImageStorageException(
                    "No se pudo leer el archivo de imagen.", e);
        }

        String extension = detectExtension(content);

        String filename = UUID.randomUUID().toString().replace("-", "") + extension;
        Path target = directory.resolve(filename).normalize();
        if (!target.startsWith(directory)) {
            throw new InvalidImageException("Nombre de archivo invalido.");
        }

        try {
            Files.write(target, content);
        } catch (IOException e) {
            throw new ImageStorageException(
                    "No se pudo guardar la imagen en el servidor.", e);
        }

        log.info("Imagen guardada: {} ({} bytes)", target, content.length);
        return filename;
    }

    /** URL relativa publica para un archivo almacenado. */
    public String publicUrl(String filename) {
        return PUBLIC_URL_PREFIX + filename;
    }

    /**
     * Indica si una URL publica corresponde a una imagen personal almacenada
     * en disco. Las URLs predeterminadas, externas o con segmentos de ruta no
     * validos devuelven {@code false}.
     *
     * @param publicUrl URL a comprobar
     * @return {@code true} solo si es una URL personal segura de este almacen
     */
    public static boolean isPersonalImageUrl(String publicUrl) {
        if (publicUrl == null || !publicUrl.startsWith(PUBLIC_URL_PREFIX)) {
            return false;
        }

        String filename = publicUrl.substring(PUBLIC_URL_PREFIX.length());
        return !filename.isBlank()
                && !filename.contains("/")
                && !filename.contains("\\")
                && !filename.contains("..");
    }

    /**
     * Elimina un archivo solo si pertenece al directorio de imagenes.
     *
     * @param publicUrl URL publica de la imagen
     * @return {@code true} si el archivo existia y se elimino
     */
    public boolean deleteByPublicUrl(String publicUrl) {
        if (!isPersonalImageUrl(publicUrl)) {
            return false;
        }

        String filename = publicUrl.substring(PUBLIC_URL_PREFIX.length());

        try {
            return Files.deleteIfExists(directory.resolve(filename));
        } catch (IOException e) {
            log.warn("No se pudo eliminar la imagen {}", publicUrl, e);
            return false;
        }
    }

    /**
     * Elimina un archivo sin propagar errores. Se usa para limpiar el archivo
     * recien escrito cuando la base de datos no pudo confirmar la actualizacion
     * del platillo.
     */
    public void deleteQuietly(String publicUrl) {
        deleteByPublicUrl(publicUrl);
    }

    /**
     * Devuelve la extension correspondiente a la firma binaria del archivo.
     *
     * @throws InvalidImageException si el contenido no es una imagen soportada
     */
    private String detectExtension(byte[] content) {
        if (startsWith(content, PNG_SIGNATURE)) {
            return ".png";
        }
        if (startsWith(content, JPEG_SIGNATURE)) {
            return ".jpg";
        }
        if (startsWith(content, GIF87_SIGNATURE)
                || startsWith(content, GIF89_SIGNATURE)) {
            return ".gif";
        }
        if (content.length >= 12
                && startsWith(content, RIFF_SIGNATURE)
                && matchesAt(content, 8, WEBP_SIGNATURE)) {
            return ".webp";
        }

        throw new InvalidImageException(
                "El archivo no es una imagen valida (JPG, PNG, WEBP o GIF).");
    }

    private String normalizeContentType(String contentType) {
        if (contentType == null) {
            return null;
        }

        int semicolon = contentType.indexOf(';');
        String value = (semicolon >= 0
                ? contentType.substring(0, semicolon)
                : contentType).trim().toLowerCase(Locale.ROOT);

        return value.isEmpty() ? null : value;
    }

    private boolean startsWith(byte[] content, byte[] signature) {
        return matchesAt(content, 0, signature);
    }

    private boolean matchesAt(byte[] content, int offset, byte[] signature) {
        if (content.length < offset + signature.length) {
            return false;
        }

        for (int i = 0; i < signature.length; i++) {
            if (content[offset + i] != signature[i]) {
                return false;
            }
        }

        return true;
    }
}
