package com.david.restaurantapi.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Imagen predeterminada que puede asociarse a un platillo.
 *
 * <p>La URL es relativa al host del backend y se sirve como recurso estatico
 * publico. El campo {@code disponible} indica si el archivo ya fue incorporado
 * al proyecto; mientras sea {@code false}, la URL existe en el catalogo pero
 * todavia no responde.</p>
 *
 * @param id identificador estable de la imagen
 * @param nombre nombre legible para la galeria
 * @param categoria categoria del platillo a la que pertenece
 * @param url URL publica relativa de la imagen
 * @param disponible indica si el archivo esta presente en el classpath
 * @author David Morales Guerrero
 */
@Schema(description = "Imagen predeterminada para platillos")
public record DefaultImageResponse(
        @Schema(example = "hamburguesa-clasica")
        String id,
        @Schema(example = "Hamburguesa clasica")
        String nombre,
        @Schema(example = "Hamburguesas")
        String categoria,
        @Schema(example = "/images/default/hamburguesas/hamburguesa-clasica.jpg")
        String url,
        @Schema(example = "true")
        boolean disponible) {
}
