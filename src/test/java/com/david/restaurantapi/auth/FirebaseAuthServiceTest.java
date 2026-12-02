package com.david.restaurantapi.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.david.restaurantapi.auth.FirebaseAuthService.FirebaseLinkConflictException;
import com.david.restaurantapi.auth.FirebaseAuthService.FirebaseUnavailableException;
import com.david.restaurantapi.auth.FirebaseTokenVerifier.FirebaseIdentity;
import com.david.restaurantapi.auth.FirebaseTokenVerifier.TokenRejectedException;
import com.david.restaurantapi.entity.Usuario;
import com.david.restaurantapi.repository.UsuarioRepository;
import com.david.restaurantapi.security.JwtUtil;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

@ExtendWith(MockitoExtension.class)
class FirebaseAuthServiceTest {

    private static final String EMAIL = "ana@tecdesoftware.edu.mx";

    @Mock
    private ObjectProvider<FirebaseTokenVerifier> verifierProvider;

    @Mock
    private FirebaseTokenVerifier verifier;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private PlatformTransactionManager transactionManager;

    private FirebaseAuthService service;

    @BeforeEach
    void setUp() {
        service = new FirebaseAuthService(
                verifierProvider, usuarioRepository, passwordEncoder, jwtUtil, transactionManager);
        lenient().when(transactionManager.getTransaction(any()))
                .thenReturn(new SimpleTransactionStatus());
    }

    private void givenVerifiedIdentity(String uid, String email) {
        when(verifierProvider.getIfAvailable()).thenReturn(verifier);
        when(verifier.verify("id-token")).thenReturn(new FirebaseIdentity(uid, email, true));
    }

    private static Usuario usuario(String username, String role, String firebaseUid) {
        Usuario usuario = new Usuario();
        usuario.setUsername(username);
        usuario.setPassword("hash-local");
        usuario.setRole(role);
        usuario.setFirebaseUid(firebaseUid);
        return usuario;
    }

    @Test
    @DisplayName("Firebase deshabilitado responde con excepción controlada")
    void firebaseDisabled() {
        when(verifierProvider.getIfAvailable()).thenReturn(null);

        assertThatThrownBy(() -> service.loginWithFirebase("id-token"))
                .isInstanceOf(FirebaseUnavailableException.class)
                .hasMessageContaining("no está disponible");

        verifyNoInteractions(usuarioRepository, passwordEncoder, jwtUtil, transactionManager);
    }

    @Test
    @DisplayName("token vacío se rechaza sin consultar Firebase")
    void blankTokenIsRejected() {
        when(verifierProvider.getIfAvailable()).thenReturn(verifier);

        assertThatThrownBy(() -> service.loginWithFirebase("   "))
                .isInstanceOf(TokenRejectedException.class);

        verifyNoInteractions(verifier, transactionManager);
    }

    @Test
    @DisplayName("usuario ya vinculado por UID reutiliza su JWT sin cambiar su rol")
    void linkedUserReusesSession() {
        Usuario usuario = usuario(EMAIL, "ADMIN", "uid-1");
        givenVerifiedIdentity("uid-1", EMAIL);
        when(usuarioRepository.findByFirebaseUid("uid-1")).thenReturn(Optional.of(usuario));
        when(jwtUtil.generateToken(EMAIL)).thenReturn("jwt-ada");

        assertThat(service.loginWithFirebase("id-token")).isEqualTo("jwt-ada");

        assertThat(usuario.getRole()).isEqualTo("ADMIN");
        assertThat(usuario.getFirebaseUid()).isEqualTo("uid-1");
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("la verificación remota ocurre antes de abrir la transacción JPA")
    void remoteVerificationHappensBeforeTransaction() {
        Usuario usuario = usuario(EMAIL, "USER", "uid-1");
        givenVerifiedIdentity("uid-1", EMAIL);
        when(usuarioRepository.findByFirebaseUid("uid-1")).thenReturn(Optional.of(usuario));
        when(jwtUtil.generateToken(EMAIL)).thenReturn("jwt-ada");

        assertThat(service.loginWithFirebase("id-token")).isEqualTo("jwt-ada");

        InOrder order = inOrder(verifier, transactionManager, usuarioRepository, jwtUtil);
        order.verify(verifier).verify("id-token");
        order.verify(transactionManager).getTransaction(any());
        order.verify(usuarioRepository).findByFirebaseUid("uid-1");
        order.verify(transactionManager).commit(any());
        order.verify(jwtUtil).generateToken(EMAIL);
    }

    @Test
    @DisplayName("vinculación por correo verificado se permite solo para rol USER")
    void linksByVerifiedEmailForUserRole() {
        Usuario usuario = usuario(EMAIL, "USER", null);
        givenVerifiedIdentity("uid-1", EMAIL);
        when(usuarioRepository.findByFirebaseUid("uid-1")).thenReturn(Optional.empty());
        when(usuarioRepository.findByUsername(EMAIL)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.save(usuario)).thenReturn(usuario);
        when(jwtUtil.generateToken(EMAIL)).thenReturn("jwt-ada");

        assertThat(service.loginWithFirebase("id-token")).isEqualTo("jwt-ada");
        assertThat(usuario.getFirebaseUid()).isEqualTo("uid-1");
        assertThat(usuario.getUsername()).isEqualTo(EMAIL);
        assertThat(usuario.getPassword()).isEqualTo("hash-local");
        assertThat(usuario.getRole()).isEqualTo("USER");
    }

    @Test
    @DisplayName("vinculación por correo de rol privilegiado es rechazada sin alterar datos")
    void privilegedEmailAccountIsNotLinked() {
        Usuario usuario = usuario(EMAIL, "ADMIN", null);
        givenVerifiedIdentity("uid-1", EMAIL);
        when(usuarioRepository.findByFirebaseUid("uid-1")).thenReturn(Optional.empty());
        when(usuarioRepository.findByUsername(EMAIL)).thenReturn(Optional.of(usuario));

        assertThatThrownBy(() -> service.loginWithFirebase("id-token"))
                .isInstanceOf(FirebaseLinkConflictException.class)
                .hasMessageContaining("vinculación manual");

        assertThat(usuario.getFirebaseUid()).isNull();
        assertThat(usuario.getUsername()).isEqualTo(EMAIL);
        assertThat(usuario.getPassword()).isEqualTo("hash-local");
        assertThat(usuario.getRole()).isEqualTo("ADMIN");
        verify(usuarioRepository, never()).save(any());
        verifyNoInteractions(jwtUtil);
    }

    @Test
    @DisplayName("cuenta vinculada a otro UID es rechazada")
    void rejectsDifferentFirebaseUid() {
        Usuario usuario = usuario(EMAIL, "USER", "otro-uid");
        givenVerifiedIdentity("uid-1", EMAIL);
        when(usuarioRepository.findByFirebaseUid("uid-1")).thenReturn(Optional.empty());
        when(usuarioRepository.findByUsername(EMAIL)).thenReturn(Optional.of(usuario));

        assertThatThrownBy(() -> service.loginWithFirebase("id-token"))
                .isInstanceOf(FirebaseLinkConflictException.class)
                .hasMessageContaining("otra identidad");

        verify(usuarioRepository, never()).save(any());
        verifyNoInteractions(jwtUtil);
    }

    @Test
    @DisplayName("no existe fallback UID-derivado; colisión de username termina en conflicto controlado")
    void uidUsernameFallbackWasRemoved() {
        givenVerifiedIdentity("uid-legacy", EMAIL);
        when(usuarioRepository.findByFirebaseUid("uid-legacy")).thenReturn(Optional.empty());
        when(usuarioRepository.findByUsername(EMAIL)).thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("hash-aleatorio");
        when(usuarioRepository.save(any(Usuario.class)))
                .thenThrow(new DataIntegrityViolationException("username duplicado"));

        assertThatThrownBy(() -> service.loginWithFirebase("id-token"))
                .isInstanceOf(DataIntegrityViolationException.class);

        verify(usuarioRepository, never()).findByUsername("uid-legacy");
    }

    @Test
    @DisplayName("usuario nuevo se crea con rol USER y contraseña aleatoria hasheada")
    void createsNewUserWithUserRole() {
        givenVerifiedIdentity("uid-nuevo", EMAIL);
        when(usuarioRepository.findByFirebaseUid("uid-nuevo")).thenReturn(Optional.empty());
        when(usuarioRepository.findByUsername(EMAIL)).thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("hash-aleatorio");
        when(usuarioRepository.save(any(Usuario.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtUtil.generateToken("uid-nuevo")).thenReturn("jwt-ada");

        assertThat(service.loginWithFirebase("id-token")).isEqualTo("jwt-ada");

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        Usuario guardado = captor.getValue();
        assertThat(guardado.getUsername()).isEqualTo("uid-nuevo");
        assertThat(guardado.getFirebaseUid()).isEqualTo("uid-nuevo");
        assertThat(guardado.getRole()).isEqualTo("USER");
        assertThat(guardado.getPassword()).isEqualTo("hash-aleatorio");
        verify(passwordEncoder).encode(anyString());
    }

    @Test
    @DisplayName("correo Gmail verificado crea un usuario local con rol USER")
    void createsGmailUserWithUserRole() {
        String gmail = "ana@gmail.com";
        givenVerifiedIdentity("uid-gmail", gmail);
        when(usuarioRepository.findByFirebaseUid("uid-gmail")).thenReturn(Optional.empty());
        when(usuarioRepository.findByUsername(gmail)).thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("hash-aleatorio");
        when(usuarioRepository.save(any(Usuario.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtUtil.generateToken("uid-gmail")).thenReturn("jwt-ada");

        assertThat(service.loginWithFirebase("id-token")).isEqualTo("jwt-ada");

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        Usuario guardado = captor.getValue();
        assertThat(guardado.getUsername()).isEqualTo("uid-gmail");
        assertThat(guardado.getFirebaseUid()).isEqualTo("uid-gmail");
        assertThat(guardado.getRole()).isEqualTo("USER");
    }

    @Test
    @DisplayName("UID largo genera username determinista dentro de varchar(50)")
    void longUidProducesBoundedUsername() {
        String longUid = "u".repeat(120);
        givenVerifiedIdentity(longUid, EMAIL);
        when(usuarioRepository.findByFirebaseUid(longUid)).thenReturn(Optional.empty());
        when(usuarioRepository.findByUsername(EMAIL)).thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("hash-aleatorio");
        when(usuarioRepository.save(any(Usuario.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtUtil.generateToken(anyString())).thenReturn("jwt-ada");

        assertThat(service.loginWithFirebase("id-token")).isEqualTo("jwt-ada");

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        assertThat(captor.getValue().getUsername())
                .startsWith("fb_")
                .hasSizeLessThanOrEqualTo(50);
    }
}
