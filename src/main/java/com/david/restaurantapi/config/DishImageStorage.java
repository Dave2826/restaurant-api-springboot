package com.david.restaurantapi.config;

import com.david.restaurantapi.exception.ImageStorageException;
import com.david.restaurantapi.exception.InvalidImageException;
import org.springframework.web.multipart.MultipartFile;

/** Abstracción común para el almacenamiento de imágenes de platillos. */
public interface DishImageStorage {

    /** Guarda una imagen multipart y devuelve el nombre/paths del archivo almacenado. */
    String store(MultipartFile file) throws InvalidImageException, ImageStorageException;

    /** Devuelve la URL pública para un archivo almacenado. */
    String publicUrl(String filename);

    /** Elimina un archivo por su URL pública si pertenece a este almacen. */
    boolean deleteByPublicUrl(String publicUrl);

    /** Elimina un archivo sin propagar errores (útil para rollback). */
    default void deleteQuietly(String publicUrl) {
        deleteByPublicUrl(publicUrl);
    }
}