package com.david.restaurantapi.exception;

/**
 * Se lanza cuando la imagen no pudo escribirse en el almacenamiento del
 * servidor. El mensaje es apto para mostrarse al cliente y la causa original
 * se conserva para los logs.
 */
public class ImageStorageException extends RuntimeException {

    public ImageStorageException(String message) {
        super(message);
    }

    public ImageStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
