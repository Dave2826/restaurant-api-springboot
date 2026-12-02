package com.david.restaurantapi.auth;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.david.restaurantapi.auth.FirebaseAuthService.FirebaseUnavailableException;
import com.david.restaurantapi.auth.FirebaseTokenVerifier.Reason;
import com.david.restaurantapi.auth.FirebaseTokenVerifier.TokenRejectedException;
import com.david.restaurantapi.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class AuthControllerFirebaseTest {

    private FirebaseAuthService firebaseAuthService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        firebaseAuthService = mock(FirebaseAuthService.class);

        mockMvc = MockMvcBuilders
                .standaloneSetup(
                        new AuthController(
                                mock(AuthService.class),
                                firebaseAuthService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("POST /auth/firebase devuelve el JWT del backend")
    void returnsBackendJwt() throws Exception {
        when(firebaseAuthService.loginWithFirebase("id-token"))
                .thenReturn("jwt-backend");

        mockMvc.perform(post("/auth/firebase")
                        .accept(MediaType.APPLICATION_JSON)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"id-token\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-backend"));
    }

    @Test
    @DisplayName("POST /auth/firebase responde 503 si Firebase no está habilitado")
    void returnsServiceUnavailable() throws Exception {
        when(firebaseAuthService.loginWithFirebase("id-token"))
                .thenThrow(new FirebaseUnavailableException(
                        "Firebase Authentication no está disponible"));

        mockMvc.perform(post("/auth/firebase")
                        .accept(MediaType.APPLICATION_JSON)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"id-token\"}"))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    @DisplayName("POST /auth/firebase responde 403 ante un correo sin verificar")
    void returnsForbiddenOnPolicyRejection() throws Exception {
        when(firebaseAuthService.loginWithFirebase("id-token"))
                .thenThrow(new TokenRejectedException(
                        Reason.EMAIL_NOT_VERIFIED,
                        "El correo de la cuenta no está verificado"));

        mockMvc.perform(post("/auth/firebase")
                        .accept(MediaType.APPLICATION_JSON)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"id-token\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message")
                        .value("El correo de la cuenta no está verificado"));
    }

    @Test
    @DisplayName("POST /auth/firebase responde 403 con los dominios permitidos")
    void returnsForbiddenOnForeignDomain() throws Exception {
        when(firebaseAuthService.loginWithFirebase("id-token"))
                .thenThrow(new TokenRejectedException(
                        Reason.DOMAIN_NOT_ALLOWED,
                        "El correo no pertenece a un dominio permitido"
                                + " (@tecdesoftware.edu.mx, @gmail.com)"));

        mockMvc.perform(post("/auth/firebase")
                        .accept(MediaType.APPLICATION_JSON)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"id-token\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message")
                        .value("El correo no pertenece a un dominio permitido"
                                + " (@tecdesoftware.edu.mx, @gmail.com)"));
    }

    @Test
    @DisplayName("POST /auth/firebase responde 401 ante un token inválido")
    void returnsUnauthorizedOnInvalidToken() throws Exception {
        when(firebaseAuthService.loginWithFirebase("id-token"))
                .thenThrow(new TokenRejectedException(
                        Reason.INVALID_TOKEN,
                        "Token de Firebase invalido"));

        mockMvc.perform(post("/auth/firebase")
                        .accept(MediaType.APPLICATION_JSON)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"id-token\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message")
                        .value("Token de Firebase invalido"));
    }
}