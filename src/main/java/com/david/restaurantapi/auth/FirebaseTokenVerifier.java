package com.david.restaurantapi.auth;

import com.google.firebase.ErrorCode;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Verifica ID Tokens emitidos por Firebase Authentication y aplica la politica
 * de dominios permitidos (institucionales y personales habilitados).
 *
 * La identidad del usuario (uid, correo) se obtiene exclusivamente del token
 * ya verificado por el SDK oficial; nunca de datos enviados por el cliente.
 * El rol tampoco viaja en el token de Firebase: se decide en el backend.
 *
 * @author David Morales Guerrero
 */
@Component
@ConditionalOnProperty(name = "firebase.enabled", havingValue = "true")
public class FirebaseTokenVerifier {

    private final FirebaseAuth firebaseAuth;
    private final Set<String> allowedDomains;
    private final boolean requireVerifiedEmail;

    /**
     * @param firebaseAuth         servicio de Firebase Auth
     * @param allowedDomains       lista de dominios permitidos separados por
     *                             comas (con o sin @)
     * @param requireVerifiedEmail exige que el correo este verificado
     */
    public FirebaseTokenVerifier(FirebaseAuth firebaseAuth,
            @Value("${firebase.allowed-domain}") String allowedDomains,
            @Value("${firebase.require-verified-email:true}") boolean requireVerifiedEmail) {
        this.firebaseAuth = firebaseAuth;
        this.allowedDomains = parseAllowedDomains(allowedDomains);
        this.requireVerifiedEmail = requireVerifiedEmail;
    }

    /**
     * Valida criptograficamente el ID Token y su politica de acceso.
     *
     * @param idToken token recibido del cliente
     * @return identidad verificada, lista para emitir el JWT propio
     * @throws TokenRejectedException si el token es invalido o no cumple la
     *                                politica de dominios permitidos
     */
    public FirebaseIdentity verify(String idToken) {
        if (idToken == null || idToken.isBlank()) {
            throw new TokenRejectedException(Reason.INVALID_TOKEN,
                    "Token de Firebase ausente");
        }

        FirebaseToken token;
        try {
            // checkRevoked = true: rechaza ademas los tokens revocados, no solo
            // los expirados o mal firmados.
            token = firebaseAuth.verifyIdToken(idToken, true);
        } catch (FirebaseAuthException exception) {
            // Solo códigos de infraestructura verificables se consideran 503.
            // El resto de errores de Firebase Auth se tratan como token inválido.
            if (isInfrastructureFailure(exception)) {
                throw new TokenRejectedException(Reason.UNAVAILABLE,
                        "Firebase no está disponible en este momento");
            }
            throw new TokenRejectedException(Reason.INVALID_TOKEN,
                    "Token de Firebase invalido");
        } catch (IllegalArgumentException exception) {
            throw new TokenRejectedException(Reason.INVALID_TOKEN,
                    "Token de Firebase invalido");
        }

        String email = normalizeEmail(token.getEmail());
        boolean emailVerified = token.isEmailVerified();

        if (!belongsToAllowedDomain(email)) {
            throw new TokenRejectedException(Reason.DOMAIN_NOT_ALLOWED,
                    domainNotAllowedMessage());
        }

        if (requireVerifiedEmail && !emailVerified) {
            throw new TokenRejectedException(Reason.EMAIL_NOT_VERIFIED,
                    "El correo de la cuenta no esta verificado");
        }

        return new FirebaseIdentity(token.getUid(), email, emailVerified);
    }

    private static boolean isInfrastructureFailure(FirebaseAuthException exception) {
        ErrorCode code = exception.getErrorCode();
        return code == ErrorCode.UNAVAILABLE
                || code == ErrorCode.DEADLINE_EXCEEDED
                || code == ErrorCode.INTERNAL;
    }

    private boolean belongsToAllowedDomain(String email) {
        int at = email.indexOf('@');

        // Exactamente una @, con parte local y dominio no vacios.
        if (at <= 0 || at != email.lastIndexOf('@') || at == email.length() - 1) {
            return false;
        }

        // Comparacion exacta del dominio completo: no acepta subdominios ni
        // direcciones que solo contengan el texto del dominio permitido.
        return allowedDomains.contains(email.substring(at + 1));
    }

    private String domainNotAllowedMessage() {
        if (allowedDomains.isEmpty()) {
            return "El correo no pertenece a un dominio permitido";
        }

        String domains = allowedDomains.stream()
                .map(domain -> "@" + domain)
                .collect(Collectors.joining(", "));

        return "El correo no pertenece a un dominio permitido (" + domains + ")";
    }

    /**
     * Convierte la lista separada por comas en un conjunto inmutable de
     * dominios normalizados. Una configuracion vacia deja la lista sin
     * elementos y la politica falla cerrada (todo correo se rechaza).
     */
    private static Set<String> parseAllowedDomains(String raw) {
        if (raw == null) {
            return Collections.emptySet();
        }

        Set<String> domains = new LinkedHashSet<>();

        for (String part : raw.split(",")) {
            String domain = normalizeDomain(part);

            if (!domain.isEmpty()) {
                domains.add(domain);
            }
        }

        return Collections.unmodifiableSet(domains);
    }

    private static String normalizeDomain(String domain) {
        if (domain == null) {
            return "";
        }
        String trimmed = domain.trim().toLowerCase(Locale.ROOT);
        return trimmed.startsWith("@") ? trimmed.substring(1) : trimmed;
    }

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Datos de identidad derivados del token verificado.
     *
     * @param uid           identificador estable de Firebase
     * @param email         correo normalizado en minusculas
     * @param emailVerified indica si Firebase considera el correo verificado
     */
    public record FirebaseIdentity(String uid, String email, boolean emailVerified) {
    }

    /** Motivos por los que se rechaza un token. */
    public enum Reason {
        INVALID_TOKEN,
        DOMAIN_NOT_ALLOWED,
        EMAIL_NOT_VERIFIED,
        UNAVAILABLE
    }

    /**
     * Rechazo de un ID Token. El mensaje es apto para el cliente: no incluye
     * el token ni detalles internos de la verificacion.
     */
    public static class TokenRejectedException extends RuntimeException {

        private final Reason reason;

        public TokenRejectedException(Reason reason, String message) {
            super(message);
            this.reason = reason;
        }

        public Reason getReason() {
            return reason;
        }
    }
}
