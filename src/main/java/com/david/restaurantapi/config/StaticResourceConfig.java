package com.david.restaurantapi.config;

import java.nio.file.Path;
import java.nio.file.Paths;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Publica por HTTP las imagenes de platillos almacenadas en disco.
 *
 * Las imagenes se guardan en {@code uploads/platillos} (ver
 * {@code PlatilloController#uploadImage}) y la entidad persiste la URL relativa
 * {@code /images/platillos/<archivo>}. Este handler es el que hace que esa URL
 * sea accesible desde el cliente.
 */
@Configuration
public class StaticResourceConfig implements WebMvcConfigurer {

    private static final String IMAGE_URL_PATTERN = "/images/platillos/**";
    private static final String IMAGE_UPLOAD_DIR = "uploads/platillos";

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path uploadDir = Paths.get(IMAGE_UPLOAD_DIR).toAbsolutePath().normalize();
        registry.addResourceHandler(IMAGE_URL_PATTERN)
                .addResourceLocations(uploadDir.toUri().toString());
    }
}
