package com.david.restaurantapi.service;

import com.david.restaurantapi.dto.DefaultImageResponse;
import java.util.List;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

/**
 * Catalogo de imagenes predeterminadas para platillos.
 *
 * <p>Los metadatos viven en esta clase y los archivos se sirven desde
 * {@code classpath:/static/images/default/}. La disponibilidad se calcula en
 * cada consulta, de modo que basta con incorporar el archivo para que la
 * entrada deje de aparecer como pendiente, sin cambiar el catalogo.</p>
 *
 * <p>Este catalogo no participa en la subida ni en la eliminacion de imagenes
 * personales: las predeterminadas se guardan en {@code dishes.image_url} con el
 * prefijo {@link #PUBLIC_URL_PREFIX} y nunca se copian a {@code uploads/}.</p>
 *
 * @author David Morales Guerrero
 */
@Service
public class DefaultImageCatalog {

    /** Prefijo publico de las imagenes predeterminadas. */
    public static final String PUBLIC_URL_PREFIX = "/images/default/";

    /** Raiz de los archivos dentro del classpath. */
    public static final String RESOURCE_ROOT = "static/images/default/";

    /**
     * Orden estable del catalogo: por categoria y luego por nombre.
     *
     * <p>Las categorias coinciden con las usadas en la base de datos
     * ({@code Hamburguesas}, {@code Pizzas}, {@code Tacos}, {@code Ensaladas},
     * {@code Bebidas}, {@code Postres}) y se agregan {@code Pasta} y
     * {@code Otros} como categorias de la biblioteca.</p>
     */
    private static final List<Definition> DEFINITIONS = List.of(
            new Definition("hamburguesa-clasica", "Hamburguesa clasica", "Hamburguesas",
                    "hamburguesas/hamburguesa-clasica.jpg"),
            new Definition("hamburguesa-doble", "Hamburguesa doble", "Hamburguesas",
                    "hamburguesas/hamburguesa-doble.jpg"),
            new Definition("hamburguesa-pollo", "Hamburguesa de pollo crujiente", "Hamburguesas",
                    "hamburguesas/hamburguesa-pollo.jpg"),

            new Definition("pizza-pepperoni", "Pizza pepperoni", "Pizzas",
                    "pizzas/pizza-pepperoni.jpg"),
            new Definition("pizza-margarita", "Pizza margarita", "Pizzas",
                    "pizzas/pizza-margarita.jpg"),
            new Definition("pizza-hawaiana", "Pizza hawaiana", "Pizzas",
                    "pizzas/pizza-hawaiana.jpg"),

            new Definition("tacos-asada", "Tacos asada", "Tacos",
                    "tacos/tacos-asada.jpg"),
            new Definition("tacos-al-pastor", "Tacos al pastor", "Tacos",
                    "tacos/tacos-al-pastor.jpg"),
            new Definition("tacos-pollo", "Tacos de pollo", "Tacos",
                    "tacos/tacos-pollo.jpg"),
            new Definition("tacos-pollo-salsa-verde", "Tacos de pollo con salsa verde y limon", "Tacos",
                    "tacos/tacos-pollo-salsa-verde.jpg"),

            new Definition("ensalada-cesar", "Ensalada Cesar", "Ensaladas",
                    "ensaladas/ensalada-cesar.jpg"),
            new Definition("ensalada-fresca", "Ensalada fresca", "Ensaladas",
                    "ensaladas/ensalada-fresca.jpg"),

            new Definition("refresco", "Refresco de cola", "Bebidas",
                    "bebidas/refresco.jpg"),
            new Definition("limonada", "Limonada de lima", "Bebidas",
                    "bebidas/limonada.jpg"),
            new Definition("jugo-naranja", "Jugo de naranja", "Bebidas",
                    "bebidas/jugo-naranja.jpg"),

            new Definition("pastel-chocolate", "Pastel de chocolate", "Postres",
                    "postres/pastel-chocolate.jpg"),
            new Definition("sundae", "Sundae de tres sabores", "Postres",
                    "postres/sundae.jpg"),

            new Definition("pasta-bolonesa", "Pasta bolonesa", "Pasta",
                    "pasta/pasta-bolonesa.jpg"),

            new Definition("platillo-generico", "Platillo generico", "Otros",
                    "otros/platillo-generico.jpg")
    );

    /**
     * Devuelve el catalogo completo con la disponibilidad actual.
     *
     * @return imagenes predeterminadas en orden estable
     */
    public List<DefaultImageResponse> findAll() {
        return DEFINITIONS.stream()
                .map(this::toResponse)
                .toList();
    }

    private DefaultImageResponse toResponse(Definition definition) {
        String url = PUBLIC_URL_PREFIX + definition.path();
        boolean disponible = new ClassPathResource(RESOURCE_ROOT + definition.path()).exists();

        return new DefaultImageResponse(
                definition.id(),
                definition.nombre(),
                definition.categoria(),
                url,
                disponible);
    }

    /** Metadatos internos de una imagen predeterminada. */
    private record Definition(String id, String nombre, String categoria, String path) {
    }
}
