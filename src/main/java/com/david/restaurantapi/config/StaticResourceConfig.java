package com.david.restaurantapi.config;

import com.david.restaurantapi.storage.PlatilloImageStorage;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Publica por HTTP las imagenes de platillos almacenadas en disco.
 *
 * Las imagenes se guardan con {@link PlatilloImageStorage} y la entidad persiste
 * la URL relativa {@code /images/platillos/<archivo>}. El handler usa
 * exactamente el mismo directorio absoluto que el almacenamiento, por lo que no
 * importa desde que directorio de trabajo se inicie la aplicacion.
 */
@Configuration
public class StaticResourceConfig implements WebMvcConfigurer {

    private static final String IMAGE_URL_PATTERN = "/images/platillos/**";
    private static final String DEFAULT_IMAGE_URL_PATTERN = "/images/default/**";
    private static final String DEFAULT_IMAGE_LOCATION = "classpath:/static/images/default/";

    private final PlatilloImageStorage imageStorage;

    public StaticResourceConfig(PlatilloImageStorage imageStorage) {
        this.imageStorage = imageStorage;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Spring exige que la ubicacion termine en '/' para resolver los
        // recursos como hijos del directorio.
        String location = imageStorage.getDirectory().toUri().toString();
        if (!location.endsWith("/")) {
            location = location + "/";
        }

        registry.addResourceHandler(IMAGE_URL_PATTERN)
                .addResourceLocations(location)
                .setCachePeriod(3600);

        // Biblioteca de imagenes predeterminadas incluida en el artefacto.
        // Son archivos inmutables: se pueden cachear mas tiempo que las subidas.
        registry.addResourceHandler(DEFAULT_IMAGE_URL_PATTERN)
                .addResourceLocations(DEFAULT_IMAGE_LOCATION)
                .setCachePeriod(86400);
    }
}
