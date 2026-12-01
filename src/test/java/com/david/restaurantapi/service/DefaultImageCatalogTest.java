package com.david.restaurantapi.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.david.restaurantapi.dto.DefaultImageResponse;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

class DefaultImageCatalogTest {

    private final DefaultImageCatalog catalog = new DefaultImageCatalog();

    @Test
    @DisplayName("devuelve las diecinueve imagenes previstas")
    void returnsExpectedCatalogSize() {
        assertThat(catalog.findAll()).hasSize(19);
    }

    @Test
    @DisplayName("los identificadores y las URLs son unicos")
    void idsAndUrlsAreUnique() {
        List<DefaultImageResponse> images = catalog.findAll();

        assertThat(images).extracting(DefaultImageResponse::id).doesNotHaveDuplicates();
        assertThat(images).extracting(DefaultImageResponse::url).doesNotHaveDuplicates();
    }

    @Test
    @DisplayName("todas las URLs usan el prefijo publico y terminan en .jpg")
    void urlsFollowPublicPrefixAndJpegExtension() {
        for (DefaultImageResponse image : catalog.findAll()) {
            assertThat(image.url())
                    .startsWith(DefaultImageCatalog.PUBLIC_URL_PREFIX)
                    .endsWith(".jpg");
            assertThat(image.url().substring(DefaultImageCatalog.PUBLIC_URL_PREFIX.length()))
                    .contains("/");
        }
    }

    @Test
    @DisplayName("el identificador coincide con el nombre del archivo sin extension")
    void idMatchesFilename() {
        for (DefaultImageResponse image : catalog.findAll()) {
            String path = image.url().substring(DefaultImageCatalog.PUBLIC_URL_PREFIX.length());
            String filename = path.substring(path.lastIndexOf('/') + 1);
            String expectedId = filename.substring(0, filename.length() - ".jpg".length());

            assertThat(image.id()).isEqualTo(expectedId);
        }
    }

    @Test
    @DisplayName("cubre las categorias iniciales de la biblioteca")
    void coversInitialCategories() {
        assertThat(catalog.findAll())
                .extracting(DefaultImageResponse::categoria)
                .contains(
                        "Hamburguesas",
                        "Pizzas",
                        "Tacos",
                        "Ensaladas",
                        "Bebidas",
                        "Postres",
                        "Pasta",
                        "Otros");
    }

    @Test
    @DisplayName("todos los metadatos obligatorios estan presentes")
    void everyEntryHasRequiredMetadata() {
        for (DefaultImageResponse image : catalog.findAll()) {
            assertThat(image.id()).isNotBlank();
            assertThat(image.nombre()).isNotBlank();
            assertThat(image.categoria()).isNotBlank();
            assertThat(image.url()).isNotBlank();
        }
    }

    @Test
    @DisplayName("la disponibilidad refleja la existencia real del archivo en el classpath")
    void availabilityMatchesClasspathResource() {
        for (DefaultImageResponse image : catalog.findAll()) {
            String path = image.url().substring(DefaultImageCatalog.PUBLIC_URL_PREFIX.length());
            boolean exists = new ClassPathResource(DefaultImageCatalog.RESOURCE_ROOT + path).exists();

            assertThat(image.disponible())
                    .as("disponibilidad de %s", image.id())
                    .isEqualTo(exists);
        }
    }

    @Test
    @DisplayName("dieciocho imagenes estan disponibles y solo platillo-generico queda pendiente")
    void onlyGenericImageIsPending() {
        assertThat(catalog.findAll())
                .filteredOn(DefaultImageResponse::disponible)
                .hasSize(18);

        assertThat(catalog.findAll())
                .filteredOn(image -> !image.disponible())
                .extracting(DefaultImageResponse::id)
                .containsExactly("platillo-generico");
    }

    @Test
    @DisplayName("los recursos disponibles son JPEG legibles de 800x800")
    void availableAssetsAreReadableJpegAt800x800() throws Exception {
        for (DefaultImageResponse image : catalog.findAll()) {
            if (!image.disponible()) {
                continue;
            }
            String path = image.url().substring(DefaultImageCatalog.PUBLIC_URL_PREFIX.length());
            ClassPathResource resource =
                    new ClassPathResource(DefaultImageCatalog.RESOURCE_ROOT + path);
            BufferedImage bufferedImage;
            try (InputStream input = resource.getInputStream()) {
                bufferedImage = ImageIO.read(input);
            }

            assertThat(bufferedImage).as("JPEG legible de %s", image.id()).isNotNull();
            assertThat(bufferedImage.getWidth()).as("ancho de %s", image.id()).isEqualTo(800);
            assertThat(bufferedImage.getHeight()).as("alto de %s", image.id()).isEqualTo(800);
        }
    }
}
