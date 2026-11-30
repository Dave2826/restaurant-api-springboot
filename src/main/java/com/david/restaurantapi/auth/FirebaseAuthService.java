package com.david.restaurantapi.auth;

import com.david.restaurantapi.auth.FirebaseTokenVerifier.FirebaseIdentity;
import com.david.restaurantapi.auth.FirebaseTokenVerifier.Reason;
import com.david.restaurantapi.auth.FirebaseTokenVerifier.TokenRejectedException;
import com.david.restaurantapi.entity.Usuario;
import com.david.restaurantapi.repository.UsuarioRepository;
import com.david.restaurantapi.security.JwtUtil;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Orquesta el inicio de sesion con Firebase Authentication.
 *
 * La identidad se obtiene exclusivamente del ID Token verificado por
 * {@link FirebaseTokenVerifier}. La verificacion remota ocurre fuera de la
 * transaccion; solo la resolucion y persistencia del usuario local son
 * transaccionales.
 *
 * @author David Morales Guerrero
 */
@Service
public class FirebaseAuthService {

    private static final String ROLE_USER = "USER";
    private static final int USERNAME_MAX_LENGTH = 50;
    private static final String GENERATED_USERNAME_PREFIX = "fb_";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final ObjectProvider<FirebaseTokenVerifier> verifierProvider;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final TransactionTemplate transactionTemplate;

    public FirebaseAuthService(ObjectProvider<FirebaseTokenVerifier> verifierProvider,
                               UsuarioRepository usuarioRepository,
                               PasswordEncoder passwordEncoder,
                               JwtUtil jwtUtil,
                               PlatformTransactionManager transactionManager) {
        this.verifierProvider = verifierProvider;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    /**
     * Verifica el ID Token, resuelve el usuario local y devuelve un JWT de ADA.
     *
     * @param idToken ID Token recibido del cliente
     * @return token JWT firmado por ADA
     */
    public String loginWithFirebase(String idToken) {
        FirebaseTokenVerifier verifier = verifierProvider.getIfAvailable();
        if (verifier == null) {
            throw new FirebaseUnavailableException(
                    "La autenticación con Firebase no está disponible en este momento.");
        }

        if (idToken == null || idToken.isBlank()) {
            throw new TokenRejectedException(Reason.INVALID_TOKEN, "Token de Firebase inválido");
        }

        // La llamada remota a Firebase se hace fuera de la transacción JPA.
        FirebaseIdentity identity = verifier.verify(idToken);

        Usuario usuario = transactionTemplate.execute(status -> resolveLocalUser(identity));
        return jwtUtil.generateToken(usuario.getUsername());
    }

    private Usuario resolveLocalUser(FirebaseIdentity identity) {
        String uid = identity.uid();

        Usuario linked = usuarioRepository.findByFirebaseUid(uid).orElse(null);
        if (linked != null) {
            return linked;
        }

        // El correo proviene del token verificado. Solo se vincula
        // automáticamente una cuenta local con rol USER; nunca una privilegiada.
        Usuario byEmail = usuarioRepository.findByUsername(identity.email()).orElse(null);
        if (byEmail != null) {
            return link(uid, byEmail);
        }

        // No existe fallback por coincidencia UID ↔ username. Si el username
        // calculado ya está ocupado, la restricción UNIQUE produce un 409
        // controlado y no se reclama ni duplica la cuenta local.
        return create(uid, usernameFor(uid));
    }

    private Usuario link(String uid, Usuario usuario) {
        String currentUid = usuario.getFirebaseUid();

        if (currentUid != null && !currentUid.equals(uid)) {
            throw new FirebaseLinkConflictException(
                    "Esta cuenta ya está vinculada a otra identidad de Firebase.");
        }

        // Un vínculo ya establecido se conserva tal cual, sin revisar ni alterar
        // el rol local.
        if (currentUid != null) {
            return usuario;
        }

        if (!ROLE_USER.equalsIgnoreCase(usuario.getRole())) {
            throw new FirebaseLinkConflictException(
                    "La cuenta local existente requiere vinculación manual.");
        }

        usuario.setFirebaseUid(uid);
        return usuarioRepository.save(usuario);
    }

    private Usuario create(String uid, String username) {
        Usuario usuario = new Usuario();
        usuario.setFirebaseUid(uid);
        usuario.setUsername(username);
        usuario.setPassword(randomPasswordHash());
        usuario.setRole(ROLE_USER);
        return usuarioRepository.save(usuario);
    }

    private String randomPasswordHash() {
        byte[] random = new byte[32];
        SECURE_RANDOM.nextBytes(random);
        String rawPassword = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
        return passwordEncoder.encode(rawPassword);
    }

    /**
     * Genera un username determinista y compatible con varchar(50). Los UID de
     * Firebase suelen caber en la columna; si no, se usa un hash SHA-256.
     */
    private static String usernameFor(String uid) {
        if (uid != null && !uid.isBlank() && uid.length() <= USERNAME_MAX_LENGTH) {
            return uid;
        }

        byte[] digest;
        try {
            digest = MessageDigest.getInstance("SHA-256")
                    .digest((uid == null ? "" : uid).getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 no está disponible en esta JVM", exception);
        }

        String hash = HexFormat.of().formatHex(digest);
        int hashLength = USERNAME_MAX_LENGTH - GENERATED_USERNAME_PREFIX.length();
        return GENERATED_USERNAME_PREFIX + hash.substring(0, hashLength);
    }

    /** Firebase no está habilitado en la configuración activa. */
    public static class FirebaseUnavailableException extends RuntimeException {

        public FirebaseUnavailableException(String message) {
            super(message);
        }
    }

    /** La cuenta local ya pertenece a otra identidad o no puede vincularse. */
    public static class FirebaseLinkConflictException extends RuntimeException {

        public FirebaseLinkConflictException(String message) {
            super(message);
        }
    }
}
