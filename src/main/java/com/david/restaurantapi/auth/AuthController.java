package com.david.restaurantapi.auth;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador encargado de la autenticacion
 * de usuarios en el sistema.
 *
 * @author David Morales Guerrero
 */
@RestController
@RequestMapping("/auth")
@Tag(name = "Autenticación", description = "Operaciones de autenticación y generación de tokens JWT")
public class AuthController {

    private final AuthService authService;
    private final FirebaseAuthService firebaseAuthService;

    public AuthController(AuthService authService, FirebaseAuthService firebaseAuthService) {
        this.authService = authService;
        this.firebaseAuthService = firebaseAuthService;
    }

    /**
     * Inicia sesion y devuelve un token JWT.
     *
     * @param request credenciales del usuario
     * @return token JWT si las credenciales son correctas
     */
    @Operation(summary = "Iniciar sesión", description = "Autentica un usuario mediante sus credenciales y genera un token JWT para acceder a recursos protegidos.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Autenticación exitosa, token JWT generado"),
        @ApiResponse(responseCode = "401", description = "Credenciales inválidas")
    })
    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@RequestBody LoginRequest request) {
        Map<String, String> response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    /**
     * Inicia sesión con un ID Token de Firebase y devuelve el JWT de ADA.
     *
     * @param request ID Token emitido por Firebase Authentication
     * @return token JWT de la sesión ADA
     */
    @Operation(
            summary = "Iniciar sesión con Firebase",
            description = "Verifica un ID Token de Firebase, aprovisiona al usuario si es necesario y genera un token JWT de ADA.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Autenticación exitosa, token JWT generado"),
        @ApiResponse(responseCode = "401", description = "ID Token inválido, expirado o revocado"),
        @ApiResponse(responseCode = "403", description = "Dominio o correo no permitido, o cuenta ya vinculada"),
        @ApiResponse(responseCode = "503", description = "Integración con Firebase no disponible")
    })
    @PostMapping("/firebase")
    public ResponseEntity<Map<String, String>> firebaseLogin(@RequestBody FirebaseLoginRequest request) {
        String token = firebaseAuthService.loginWithFirebase(request.getIdToken());
        return ResponseEntity.ok(Map.of("token", token));
    }
}