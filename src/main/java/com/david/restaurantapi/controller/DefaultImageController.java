package com.david.restaurantapi.controller;

import com.david.restaurantapi.dto.DefaultImageResponse;
import com.david.restaurantapi.service.DefaultImageCatalog;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Expone la biblioteca de imagenes predeterminadas para platillos.
 *
 * <p>El endpoint requiere el JWT habitual de la API porque vive bajo
 * {@code /api/**}; las imagenes en si se sirven publicamente desde
 * {@code /images/default/**} para que {@code Image.network} de Flutter pueda
 * cargarlas sin cabecera de autorizacion.</p>
 *
 * @author David Morales Guerrero
 */
@RestController
@RequestMapping("/api/imagenes-predeterminadas")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Imagenes predeterminadas",
        description = "Biblioteca de imagenes reutilizables para platillos")
public class DefaultImageController {

    private final DefaultImageCatalog defaultImageCatalog;

    public DefaultImageController(DefaultImageCatalog defaultImageCatalog) {
        this.defaultImageCatalog = defaultImageCatalog;
    }

    /**
     * Devuelve el catalogo completo de imagenes predeterminadas.
     *
     * @return imagenes con identificador, nombre, categoria, URL y disponibilidad
     */
    @Operation(summary = "Listar imagenes predeterminadas",
            description = "Devuelve la biblioteca de imagenes predeterminadas agrupable por categoria. "
                    + "El campo disponible indica si el archivo ya fue incorporado al backend.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Catalogo obtenido correctamente",
                     content = @Content(mediaType = "application/json",
                                        array = @ArraySchema(
                                                schema = @Schema(implementation = DefaultImageResponse.class)))),
        @ApiResponse(responseCode = "401", description = "Token invalido o sesion expirada")
    })
    @GetMapping
    public ResponseEntity<List<DefaultImageResponse>> findAll() {
        return ResponseEntity.ok(defaultImageCatalog.findAll());
    }
}
