package com.david.restaurantapi.controller;

import com.david.restaurantapi.entity.Platillo;
import com.david.restaurantapi.exception.ResourceNotFoundException;
import com.david.restaurantapi.service.PlatilloService;
import com.david.restaurantapi.storage.PlatilloImageStorage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Controlador encargado de administrar
 * las operaciones relacionadas con los platillos.
 *
 * @author David Morales Guerrero
 */
@RestController
@RequestMapping("/api/platillos")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Platillos", description = "Operaciones CRUD para platillos del menú")
public class PlatilloController {

    private final PlatilloService platilloService;
    private final PlatilloImageStorage imageStorage;

    public PlatilloController(PlatilloService platilloService,
                              PlatilloImageStorage imageStorage) {
        this.platilloService = platilloService;
        this.imageStorage = imageStorage;
    }

    /**
     * Obtiene todos los platillos del sistema.
     *
     * @return lista de todos los platillos
     */
    @Operation(summary = "Obtener todos los platillos", description = "Devuelve la lista completa de platillos disponibles en el menu del restaurante, incluyendo nombre, descripcion, precio y categoria.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista de platillos obtenida correctamente",
                     content = @Content(mediaType = "application/json",
                                        array = @ArraySchema(schema = @Schema(implementation = Platillo.class))))
    })
    @GetMapping
    public ResponseEntity<Iterable<Platillo>> findAll() {
        return ResponseEntity.ok(platilloService.findAll());
    }

    /**
     * Busca un platillo por su identificador.
     *
     * @param id identificador del platillo
     * @return el platillo encontrado o 404 si no existe
     */
    @Operation(summary = "Buscar platillo por ID", description = "Devuelve un platillo especifico utilizando su identificador unico interno.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Platillo encontrado"),
        @ApiResponse(responseCode = "404", description = "Platillo no encontrado")
    })
    @GetMapping("/{id}")
    public ResponseEntity<Platillo> findById(@Parameter(example = "3") @PathVariable Integer id) {
        Platillo platillo = platilloService.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Platillo no encontrado"));
        return ResponseEntity.ok(platillo);
    }

    /**
     * Busca platillos por su categoria.
     *
     * @param categoria categoria de los platillos a buscar
     * @return lista de platillos de la categoria indicada
     */
    @Operation(summary = "Buscar platillos por categoria", description = "Devuelve todos los platillos que pertenecen a una categoria especifica, por ejemplo: 'Hamburguesas', 'Pizzas', 'Tacos', 'Ensaladas' o 'Bebidas'.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista de platillos obtenida correctamente")
    })
    @GetMapping("/categoria/{categoria}")
    public ResponseEntity<List<Platillo>> findByCategoria(@Parameter(example = "Hamburguesas") @PathVariable String categoria) {
        List<Platillo> platillos = platilloService.findByCategoria(categoria);
        return ResponseEntity.ok(platillos);
    }

    /**
     * Guarda un nuevo platillo en el sistema.
     *
     * @param platillo el platillo a guardar
     * @return el platillo guardado
     */
    @Operation(summary = "Guardar nuevo platillo", description = "Registra un nuevo platillo en el menu del restaurante. El identificador (id) se genera automaticamente por la base de datos, por lo que no debe enviarse en la solicitud.")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Platillo creado correctamente"),
        @ApiResponse(responseCode = "400", description = "Solicitud invalida, verifique los datos enviados")
    })
    @PostMapping
    public ResponseEntity<Platillo> save(@RequestBody Platillo platillo) {
        platillo.setId(null);
        Platillo saved = platilloService.save(platillo);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    /**
     * Elimina un platillo por su identificador.
     *
     * @param id identificador del platillo a eliminar
     * @return 204 si se elimino correctamente, 404 si no existe
     */
    @Operation(summary = "Eliminar platillo por ID", description = "Elimina un platillo del menu del restaurante utilizando su identificador unico. No se puede eliminar si esta incluido en algun pedido.")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Platillo eliminado correctamente"),
        @ApiResponse(responseCode = "404", description = "Platillo no encontrado")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteById(@Parameter(example = "7") @PathVariable Integer id) {
        Platillo platillo = platilloService.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Platillo no encontrado"));
        String imageUrl = platillo.getImageUrl();

        platilloService.deleteById(id);

        // Solo se elimina el archivo si ningun otro platillo lo referencia.
        if (imageUrl != null && platilloService.countByImageUrl(imageUrl) == 0) {
            imageStorage.deleteByPublicUrl(imageUrl);
        }

        return ResponseEntity.noContent().build();
    }

    /**
     * Sube una imagen para un platillo existente.
     *
     * @param id identificador del platillo
     * @param file archivo de imagen multipart
     * @return platillo actualizado con la nueva imageUrl
     */
    @Operation(summary = "Subir imagen de un platillo", description = "Sube una imagen y la asocia al platillo especificado. La imagen se guarda en el servidor y se retorna la URL.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Imagen subida correctamente",
                     content = @Content(mediaType = "application/json",
                                        schema = @Schema(implementation = Platillo.class))),
        @ApiResponse(responseCode = "400", description = "Archivo inválido o tipo no compatible"),
        @ApiResponse(responseCode = "401", description = "Token inválido o sesión expirada"),
        @ApiResponse(responseCode = "404", description = "Platillo no encontrado"),
    })
    @PostMapping("/{id}/imagen")
    public ResponseEntity<Platillo> uploadImage(@Parameter(example = "3") @PathVariable Integer id,
                                                @RequestParam("file") MultipartFile file) {
        Platillo platillo = platilloService.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Platillo no encontrado"));

        String previousImageUrl = platillo.getImageUrl();

        // El almacenamiento valida el archivo y genera un nombre seguro.
        String filename = imageStorage.store(file);
        String imageUrl = imageStorage.publicUrl(filename);
        platillo.setImageUrl(imageUrl);

        try {
            Platillo updated = platilloService.save(platillo);

            // La imagen anterior deja de estar en uso: se elimina el archivo si
            // ningun otro platillo la referencia.
            if (previousImageUrl != null
                    && !previousImageUrl.equals(imageUrl)
                    && platilloService.countByImageUrl(previousImageUrl) == 0) {
                imageStorage.deleteByPublicUrl(previousImageUrl);
            }

            return ResponseEntity.ok(updated);
        } catch (RuntimeException e) {
            // La base de datos no confirmo la asociacion: no dejar un archivo
            // huerfano y conservar la imagen anterior del platillo.
            imageStorage.deleteQuietly(imageUrl);
            throw e;
        }
    }

    /**
     * Elimina la imagen de un platillo.
     *
     * @param id identificador del platillo
     * @return respuesta vacía 204 si éxito, 404 si no existe
     */
    @Operation(summary = "Eliminar imagen de un platillo", description = "Elimina la imagen asociada al platillo y limpia la URL.")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Imagen eliminada correctamente"),
        @ApiResponse(responseCode = "404", description = "Platillo no encontrado"),
    })
    @DeleteMapping("/{id}/imagen")
    public ResponseEntity<Void> deleteImage(@Parameter(example = "3") @PathVariable Integer id) {
        Platillo platillo = platilloService.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Platillo no encontrado"));

        String previousImageUrl = platillo.getImageUrl();
        platillo.setImageUrl(null);
        platilloService.save(platillo);

        // Solo se elimina el archivo si ningun otro platillo lo referencia.
        if (previousImageUrl != null && platilloService.countByImageUrl(previousImageUrl) == 0) {
            imageStorage.deleteByPublicUrl(previousImageUrl);
        }

        return ResponseEntity.noContent().build();
    }

    /**
     * Actualiza un platillo existente.
     *
     * @param id identificador del platillo
     * @param platillo datos actualizados del platillo
     * @return platillo actualizado
     */
    @Operation(summary = "Actualizar platillo", description = "Actualiza los datos de un platillo existente incluyendo posible cambio de imagen.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Platillo actualizado correctamente"),
        @ApiResponse(responseCode = "400", description = "Datos inválidos"),
        @ApiResponse(responseCode = "401", description = "Token inválido o sesión expirada"),
        @ApiResponse(responseCode = "404", description = "Platillo no encontrado"),
    })
    @PutMapping("/{id}")
    public ResponseEntity<Platillo> updatePlatillo(@Parameter(example = "3") @PathVariable Integer id,
                                                   @RequestBody Platillo platilloDetails) {
        Platillo platillo = platilloService.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Platillo no encontrado"));

        String previousImageUrl = platillo.getImageUrl();

        platillo.setNombre(platilloDetails.getNombre());
        platillo.setDescripcion(platilloDetails.getDescripcion());
        platillo.setPrecio(platilloDetails.getPrecio());
        platillo.setCategoria(platilloDetails.getCategoria());
        platillo.setDisponible(platilloDetails.getDisponible());
        // Solo actualizar imageUrl si viene distinto de null
        if (platilloDetails.getImageUrl() != null) {
            platillo.setImageUrl(platilloDetails.getImageUrl());
        }

        Platillo updated = platilloService.save(platillo);

        // Si la referencia cambio, liberar solo una imagen personal que ya no
        // este referenciada. Las URLs predeterminadas y externas se ignoran.
        if (previousImageUrl != null
                && !previousImageUrl.equals(updated.getImageUrl())
                && PlatilloImageStorage.isPersonalImageUrl(previousImageUrl)
                && platilloService.countByImageUrl(previousImageUrl) == 0) {
            imageStorage.deleteByPublicUrl(previousImageUrl);
        }

        return ResponseEntity.ok(updated);
    }
}
