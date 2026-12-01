package com.david.restaurantapi.exception;

/**
 * Se lanza cuando el archivo recibido no es una imagen valida o esta vacio.
 *
 * Se traduce a una respuesta HTTP 400 con un mensaje claro para el cliente.
 */
public class InvalidImageException extends IllegalArgumentException {

    public InvalidImageException(String message) {
        super(message);
    }
}
