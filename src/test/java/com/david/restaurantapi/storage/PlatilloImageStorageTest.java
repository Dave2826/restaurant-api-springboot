package com.david.restaurantapi.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.david.restaurantapi.exception.InvalidImageException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

class PlatilloImageStorageTest {

    @TempDir
    Path tempDir;

    private static byte[] pngBytes() {
        return new byte[]{
                (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A,
                0x00, 0x00, 0x00, 0x0D
        };
    }

    private static byte[] jpegBytes() {
        return new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00};
    }

    @Test
    @DisplayName("guarda la imagen con un nombre generado y conserva la extension")
    void storesImageWithSafeName() {
        PlatilloImageStorage storage = new PlatilloImageStorage(tempDir.toString());
        MockMultipartFile file = new MockMultipartFile(
                "file", "foto de la abuela.PNG", "image/png", pngBytes());

        String filename = storage.store(file);

        assertThat(filename).endsWith(".png");
        assertThat(filename).doesNotContain("foto");
        assertThat(filename).doesNotContain(" ");
        assertThat(Files.exists(tempDir.resolve(filename))).isTrue();
        assertThat(storage.publicUrl(filename))
                .isEqualTo("/images/platillos/" + filename);
    }

    @Test
    @DisplayName("crea el directorio configurado si no existe")
    void createsConfiguredDirectory() {
        Path nested = tempDir.resolve("a").resolve("b").resolve("platillos");

        PlatilloImageStorage storage = new PlatilloImageStorage(nested.toString());

        assertThat(storage.getDirectory()).isEqualTo(nested.toAbsolutePath().normalize());
        assertThat(Files.isDirectory(nested)).isTrue();
    }

    @Test
    @DisplayName("acepta application/octet-stream y detecta el tipo por la firma")
    void acceptsOctetStreamAndDetectsPng() {
        PlatilloImageStorage storage = new PlatilloImageStorage(tempDir.toString());
        MockMultipartFile file = new MockMultipartFile(
                "file", "foto-sin-tipo", "application/octet-stream", pngBytes());

        String filename = storage.store(file);

        assertThat(filename).endsWith(".png");
        assertThat(Files.exists(tempDir.resolve(filename))).isTrue();
    }

    @Test
    @DisplayName("la firma real manda sobre una extension enganosa")
    void signatureWinsOverMisleadingExtension() {
        PlatilloImageStorage storage = new PlatilloImageStorage(tempDir.toString());
        MockMultipartFile file = new MockMultipartFile(
                "file", "foto.jpg", "image/jpeg", pngBytes());

        String filename = storage.store(file);

        assertThat(filename).endsWith(".png");
    }

    @Test
    @DisplayName("detecta JPEG aunque el nombre no traiga extension")
    void detectsJpegWithoutExtension() {
        PlatilloImageStorage storage = new PlatilloImageStorage(tempDir.toString());
        MockMultipartFile file = new MockMultipartFile(
                "file", "sin-extension", "image/jpeg", jpegBytes());

        String filename = storage.store(file);

        assertThat(filename).endsWith(".jpg");
    }

    @Test
    @DisplayName("rechaza un archivo que no es imagen")
    void rejectsNonImageContentType() {
        PlatilloImageStorage storage = new PlatilloImageStorage(tempDir.toString());
        MockMultipartFile file = new MockMultipartFile(
                "file", "nota.txt", "text/plain", new byte[]{1, 2, 3});

        assertThatThrownBy(() -> storage.store(file))
                .isInstanceOf(InvalidImageException.class)
                .hasMessageContaining("imagen");
    }

    @Test
    @DisplayName("rechaza un tipo de imagen no soportado")
    void rejectsUnsupportedImageType() {
        PlatilloImageStorage storage = new PlatilloImageStorage(tempDir.toString());
        MockMultipartFile file = new MockMultipartFile(
                "file", "dibujo.svg", "image/svg+xml", new byte[]{'<', 's', 'v', 'g'});

        assertThatThrownBy(() -> storage.store(file))
                .isInstanceOf(InvalidImageException.class)
                .hasMessageContaining("JPG");
    }

    @Test
    @DisplayName("rechaza contenido que no es imagen aunque se declare como PNG")
    void rejectsContentThatIsNotAnImage() {
        PlatilloImageStorage storage = new PlatilloImageStorage(tempDir.toString());
        MockMultipartFile file = new MockMultipartFile(
                "file", "falsa.png", "image/png", "no soy una imagen".getBytes());

        assertThatThrownBy(() -> storage.store(file))
                .isInstanceOf(InvalidImageException.class)
                .hasMessageContaining("no es una imagen");
    }

    @Test
    @DisplayName("rechaza un archivo vacio")
    void rejectsEmptyFile() {
        PlatilloImageStorage storage = new PlatilloImageStorage(tempDir.toString());
        MockMultipartFile file = new MockMultipartFile(
                "file", "vacia.png", "image/png", new byte[0]);

        assertThatThrownBy(() -> storage.store(file))
                .isInstanceOf(InvalidImageException.class)
                .hasMessageContaining("vacio");
    }

    @Test
    @DisplayName("elimina solo archivos que pertenecen al directorio de imagenes")
    void deleteQuietlyOnlyRemovesOwnFiles() {
        PlatilloImageStorage storage = new PlatilloImageStorage(tempDir.toString());
        MockMultipartFile file = new MockMultipartFile(
                "file", "foto.png", "image/png", pngBytes());

        String filename = storage.store(file);
        Path stored = tempDir.resolve(filename);
        assertThat(Files.exists(stored)).isTrue();

        storage.deleteQuietly(storage.publicUrl(filename));
        assertThat(Files.exists(stored)).isFalse();

        // No debe lanzar ni tocar rutas fuera del directorio.
        storage.deleteQuietly("/images/platillos/../fuera.txt");
        storage.deleteQuietly("https://ejemplo.com/foto.png");
    }

    @Test
    @DisplayName("reconoce solo URLs de imagenes personales validas")
    void identifiesPersonalImageUrls() {
        assertThat(PlatilloImageStorage.isPersonalImageUrl("/images/platillos/abc123.png")).isTrue();

        assertThat(PlatilloImageStorage.isPersonalImageUrl(null)).isFalse();
        assertThat(PlatilloImageStorage.isPersonalImageUrl("")).isFalse();
        assertThat(PlatilloImageStorage.isPersonalImageUrl(
                "/images/default/hamburguesas/hamburguesa-clasica.jpg")).isFalse();
        assertThat(PlatilloImageStorage.isPersonalImageUrl("https://ejemplo.com/foto.png")).isFalse();
        assertThat(PlatilloImageStorage.isPersonalImageUrl("/images/platillos/../fuera.txt")).isFalse();
        assertThat(PlatilloImageStorage.isPersonalImageUrl("/images/platillos/a/b.png")).isFalse();
        assertThat(PlatilloImageStorage.isPersonalImageUrl("/images/platillos/a\\b.png")).isFalse();
    }

    @Test
    @DisplayName("no elimina imagenes predeterminadas ni URLs externas")
    void neverDeletesDefaultOrExternalUrls() throws IOException {
        PlatilloImageStorage storage = new PlatilloImageStorage(tempDir.toString());
        Path archivo = tempDir.resolve("hamburguesa-clasica.jpg");
        Files.write(archivo, jpegBytes());

        assertThat(storage.deleteByPublicUrl(
                "/images/default/hamburguesas/hamburguesa-clasica.jpg")).isFalse();
        assertThat(storage.deleteByPublicUrl("https://ejemplo.com/foto.png")).isFalse();

        assertThat(Files.exists(archivo)).isTrue();
    }
}
