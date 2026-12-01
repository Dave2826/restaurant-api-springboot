package com.david.restaurantapi.exception;

import static org.assertj.core.api.Assertions.assertThat;

import com.david.restaurantapi.auth.FirebaseAuthService.FirebaseLinkConflictException;
import com.david.restaurantapi.auth.FirebaseAuthService.FirebaseUnavailableException;
import com.david.restaurantapi.auth.FirebaseTokenVerifier.Reason;
import com.david.restaurantapi.auth.FirebaseTokenVerifier.TokenRejectedException;
import com.david.restaurantapi.dto.ErrorResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    private static MockHttpServletRequest request() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/auth/firebase");
        return request;
    }

    private static void assertStatus(ResponseEntity<ErrorResponse> response, HttpStatus status) {
        assertThat(response.getStatusCode()).isEqualTo(status);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(status.value());
        assertThat(response.getBody().getPath()).isEqualTo("/auth/firebase");
    }

    @Test
    @DisplayName("token inválido responde 401")
    void invalidTokenRespondsUnauthorized() {
        ResponseEntity<ErrorResponse> response = handler.handleTokenRejectedException(
                new TokenRejectedException(Reason.INVALID_TOKEN, "Token de Firebase invalido"),
                request());

        assertStatus(response, HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody().getMessage()).isEqualTo("Token de Firebase invalido");
    }

    @Test
    @DisplayName("dominio no permitido responde 403")
    void forbiddenDomainRespondsForbidden() {
        ResponseEntity<ErrorResponse> response = handler.handleTokenRejectedException(
                new TokenRejectedException(Reason.DOMAIN_NOT_ALLOWED,
                        "El correo no pertenece al dominio institucional"),
                request());

        assertStatus(response, HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("correo no verificado responde 403")
    void unverifiedEmailRespondsForbidden() {
        ResponseEntity<ErrorResponse> response = handler.handleTokenRejectedException(
                new TokenRejectedException(Reason.EMAIL_NOT_VERIFIED,
                        "El correo de la cuenta no esta verificado"),
                request());

        assertStatus(response, HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("Firebase indisponible responde 503")
    void unavailableFirebaseRespondsServiceUnavailable() {
        ResponseEntity<ErrorResponse> response = handler.handleTokenRejectedException(
                new TokenRejectedException(Reason.UNAVAILABLE,
                        "Firebase no está disponible en este momento"),
                request());

        assertStatus(response, HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    @DisplayName("Firebase deshabilitado responde 503")
    void disabledFirebaseRespondsServiceUnavailable() {
        ResponseEntity<ErrorResponse> response = handler.handleFirebaseUnavailable(
                new FirebaseUnavailableException(
                        "La autenticación con Firebase no está disponible en este momento."),
                request());

        assertStatus(response, HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    @DisplayName("conflicto de vinculación responde 403")
    void linkConflictRespondsForbidden() {
        ResponseEntity<ErrorResponse> response = handler.handleFirebaseLinkConflict(
                new FirebaseLinkConflictException("La cuenta local existente requiere vinculación manual."),
                request());

        assertStatus(response, HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("colisión de datos responde 409 sin exponer detalles internos")
    void dataCollisionRespondsConflict() {
        ResponseEntity<ErrorResponse> response = handler.handleDataIntegrityViolation(
                new DataIntegrityViolationException("duplicate key value violates unique constraint"),
                request());

        assertStatus(response, HttpStatus.CONFLICT);
        assertThat(response.getBody().getMessage())
                .isEqualTo("La operación entra en conflicto con datos existentes")
                .doesNotContain("duplicate key value", "unique constraint");
    }

    @Test
    @DisplayName("imagen demasiado grande responde 413")
    void oversizedImageRespondsPayloadTooLarge() {
        ResponseEntity<ErrorResponse> response = handler.handleMaxUploadSize(
                new MaxUploadSizeExceededException(10 * 1024 * 1024), request());

        assertStatus(response, HttpStatus.PAYLOAD_TOO_LARGE);
        assertThat(response.getBody().getMessage())
                .contains("tamaño máximo");
    }

    @Test
    @DisplayName("solicitud que no es multipart responde 400")
    void nonMultipartRequestRespondsBadRequest() {
        ResponseEntity<ErrorResponse> response = handler.handleMissingImagePart(
                new MultipartException("Current request is not a multipart request"),
                request());

        assertStatus(response, HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().getMessage())
                .isEqualTo("Falta el archivo de imagen en la solicitud");
    }

    @Test
    @DisplayName("archivo que no es imagen responde 400 con mensaje claro")
    void invalidImageRespondsBadRequest() {
        ResponseEntity<ErrorResponse> response = handler.handleInvalidImage(
                new InvalidImageException("El archivo debe ser una imagen."), request());

        assertStatus(response, HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().getMessage())
                .isEqualTo("El archivo debe ser una imagen.");
    }

    @Test
    @DisplayName("fallo de almacenamiento responde 500 con mensaje del almacenamiento")
    void storageFailureRespondsInternalServerError() {
        ResponseEntity<ErrorResponse> response = handler.handleImageStorage(
                new ImageStorageException("No se pudo guardar la imagen en el servidor.",
                        new java.io.IOException("disco lleno")),
                request());

        assertStatus(response, HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().getMessage())
                .isEqualTo("No se pudo guardar la imagen en el servidor.")
                .doesNotContain("disco lleno");
    }
}
