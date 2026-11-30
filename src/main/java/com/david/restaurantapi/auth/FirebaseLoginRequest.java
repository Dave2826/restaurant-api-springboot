package com.david.restaurantapi.auth;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * DTO que contiene el ID Token emitido por Firebase Authentication.
 *
 * El cliente envía únicamente el token. La identidad se valida
 * criptográficamente en el backend antes de confiar en sus datos.
 *
 * @author David Morales Guerrero
 */
public class FirebaseLoginRequest {

    @Schema(
            description = "ID Token de Firebase Authentication obtenido tras el inicio de sesión",
            example = "eyJhbGciOiJSUzI1NiIsImtpZCI6...")
    private String idToken;

    public FirebaseLoginRequest() {
    }

    public FirebaseLoginRequest(String idToken) {
        this.idToken = idToken;
    }

    public String getIdToken() {
        return idToken;
    }

    public void setIdToken(String idToken) {
        this.idToken = idToken;
    }
}