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
}
