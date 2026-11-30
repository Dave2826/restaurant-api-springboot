package com.david.restaurantapi.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @Mock
    private FirebaseAuthService firebaseAuthService;

    private AuthController controller;

    @BeforeEach
    void setUp() {
        controller = new AuthController(authService, firebaseAuthService);
    }

    @Test
    @DisplayName("POST /auth/firebase devuelve la estructura esperada por Flutter")
    void firebaseLoginReturnsToken() {
        FirebaseLoginRequest request = new FirebaseLoginRequest();
        request.setIdToken("id-token");
        when(firebaseAuthService.loginWithFirebase("id-token")).thenReturn("jwt-ada");

        ResponseEntity<Map<String, String>> response = controller.firebaseLogin(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsEntry("token", "jwt-ada");
        verify(firebaseAuthService).loginWithFirebase("id-token");
    }

    @Test
    @DisplayName("POST /auth/login permanece intacto")
    void legacyLoginStillDelegatesToAuthService() {
        LoginRequest request = new LoginRequest();
        request.setUsername("admin");
        request.setPassword("1234");
        when(authService.login(request)).thenReturn(Map.of("token", "jwt-legacy"));

        ResponseEntity<Map<String, String>> response = controller.login(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsEntry("token", "jwt-legacy");
        verify(authService).login(request);
    }
}
