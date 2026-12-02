package com.david.restaurantapi.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.david.restaurantapi.auth.FirebaseTokenVerifier.FirebaseIdentity;
import com.david.restaurantapi.auth.FirebaseTokenVerifier.Reason;
import com.david.restaurantapi.auth.FirebaseTokenVerifier.TokenRejectedException;
import com.google.firebase.ErrorCode;
import com.google.firebase.auth.AuthErrorCode;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas unitarias de la politica de {@link FirebaseTokenVerifier}.
 *
 * Estas pruebas usan FirebaseAuth y FirebaseToken simulados: validan la
 * politica de dominio, la exigencia de correo verificado, el rechazo de
 * tokens y el uso de la comprobacion de revocacion. No demuestran la
 * verificacion criptografica real de Firebase, que solo se puede comprobar
 * contra el SDK con credenciales reales.
 */
class FirebaseTokenVerifierTest {

    private static final String DOMAIN = "tecdesoftware.edu.mx";
    private static final String GMAIL = "gmail.com";
    private static final String ALLOWED_DOMAINS = DOMAIN + "," + GMAIL;
    private static final String TOKEN = "id-token-de-prueba";

    private FirebaseAuth firebaseAuth;
    private FirebaseTokenVerifier verifier;

    @BeforeEach
    void setUp() {
        firebaseAuth = mock(FirebaseAuth.class);
        verifier = new FirebaseTokenVerifier(firebaseAuth, ALLOWED_DOMAINS, true);
    }

    private FirebaseToken token(String uid, String email, boolean emailVerified) {
        FirebaseToken token = mock(FirebaseToken.class);
        when(token.getUid()).thenReturn(uid);
        when(token.getEmail()).thenReturn(email);
        when(token.isEmailVerified()).thenReturn(emailVerified);
        return token;
    }

    private TokenRejectedException rejection(String idToken) {
        return catchThrowableOfType(
                () -> verifier.verify(idToken), TokenRejectedException.class);
    }

    @Test
    @DisplayName("acepta un token del dominio institucional con correo verificado")
    void acceptsInstitutionalVerifiedUser() throws Exception {
        FirebaseToken firebaseToken =
                token("uid-123", "david.morales@tecdesoftware.edu.mx", true);
        when(firebaseAuth.verifyIdToken(TOKEN, true)).thenReturn(firebaseToken);

        FirebaseIdentity identity = verifier.verify(TOKEN);

        assertThat(identity.uid()).isEqualTo("uid-123");
        assertThat(identity.email()).isEqualTo("david.morales@tecdesoftware.edu.mx");
        assertThat(identity.emailVerified()).isTrue();
    }

    @Test
    @DisplayName("verifica el token con comprobacion de revocacion activa")
    void verifiesTokenWithRevocationCheck() throws Exception {
        FirebaseToken firebaseToken =
                token("uid-123", "david.morales@tecdesoftware.edu.mx", true);
        when(firebaseAuth.verifyIdToken(TOKEN, true)).thenReturn(firebaseToken);

        verifier.verify(TOKEN);

        verify(firebaseAuth).verifyIdToken(TOKEN, true);
    }

    @Test
    @DisplayName("normaliza el correo a minusculas antes de evaluar el dominio")
    void normalizesEmailBeforeDomainCheck() throws Exception {
        FirebaseToken firebaseToken =
                token("uid-123", "  David.Morales@TecDeSoftware.edu.MX ", true);
        when(firebaseAuth.verifyIdToken(TOKEN, true)).thenReturn(firebaseToken);

        FirebaseIdentity identity = verifier.verify(TOKEN);

        assertThat(identity.email()).isEqualTo("david.morales@tecdesoftware.edu.mx");
    }

    @Test
    @DisplayName("rechaza un correo de un dominio no permitido")
    void rejectsForeignDomain() throws Exception {
        FirebaseToken firebaseToken = token("uid-1", "alguien@outlook.com", true);
        when(firebaseAuth.verifyIdToken(TOKEN, true)).thenReturn(firebaseToken);

        TokenRejectedException exception = rejection(TOKEN);

        assertThat(exception.getReason()).isEqualTo(Reason.DOMAIN_NOT_ALLOWED);
        assertThat(exception.getMessage())
                .contains("@tecdesoftware.edu.mx", "@gmail.com");
    }

    @Test
    @DisplayName("acepta una cuenta Gmail con correo verificado")
    void acceptsGmailVerifiedUser() throws Exception {
        FirebaseToken firebaseToken = token("uid-gmail", "ana@gmail.com", true);
        when(firebaseAuth.verifyIdToken(TOKEN, true)).thenReturn(firebaseToken);

        FirebaseIdentity identity = verifier.verify(TOKEN);

        assertThat(identity.uid()).isEqualTo("uid-gmail");
        assertThat(identity.email()).isEqualTo("ana@gmail.com");
        assertThat(identity.emailVerified()).isTrue();
    }

    @Test
    @DisplayName("rechaza una cuenta Gmail sin verificar")
    void rejectsUnverifiedGmail() throws Exception {
        FirebaseToken firebaseToken = token("uid-gmail", "ana@gmail.com", false);
        when(firebaseAuth.verifyIdToken(TOKEN, true)).thenReturn(firebaseToken);

        TokenRejectedException exception = rejection(TOKEN);

        assertThat(exception.getReason()).isEqualTo(Reason.EMAIL_NOT_VERIFIED);
    }

    @Test
    @DisplayName("rechaza Hotmail y Outlook aunque esten verificados")
    void rejectsOtherProviders() throws Exception {
        for (String email : new String[] {"ana@hotmail.com", "ana@outlook.com"}) {
            FirebaseToken firebaseToken = token("uid-1", email, true);
            when(firebaseAuth.verifyIdToken(TOKEN, true)).thenReturn(firebaseToken);

            TokenRejectedException exception = rejection(TOKEN);

            assertThat(exception.getReason()).isEqualTo(Reason.DOMAIN_NOT_ALLOWED);
        }
    }

    @Test
    @DisplayName("rechaza dominios parecidos y subdominios")
    void rejectsLookalikeDomains() throws Exception {
        String[] emails = {
            "ana@notgmail.com",
            "ana@gmail.com.evil.com",
            "ana@mail.gmail.com",
            "ana@sub.tecdesoftware.edu.mx"
        };

        for (String email : emails) {
            FirebaseToken firebaseToken = token("uid-1", email, true);
            when(firebaseAuth.verifyIdToken(TOKEN, true)).thenReturn(firebaseToken);

            TokenRejectedException exception = rejection(TOKEN);

            assertThat(exception.getReason())
                    .as("dominio %s", email)
                    .isEqualTo(Reason.DOMAIN_NOT_ALLOWED);
        }
    }

    @Test
    @DisplayName("normaliza mayusculas y espacios de la lista de dominios")
    void acceptsNormalizedDomainList() throws Exception {
        FirebaseTokenVerifier normalized = new FirebaseTokenVerifier(
                firebaseAuth, " @TecDeSoftware.edu.MX , @GMAIL.com ", true);
        FirebaseToken firebaseToken = token("uid-gmail", "Ana@Gmail.COM", true);
        when(firebaseAuth.verifyIdToken(TOKEN, true)).thenReturn(firebaseToken);

        FirebaseIdentity identity = normalized.verify(TOKEN);

        assertThat(identity.email()).isEqualTo("ana@gmail.com");
    }

    @Test
    @DisplayName("rechaza correos sin @ o con mas de una @")
    void rejectsMalformedEmails() throws Exception {
        String[] emails = {"ana", "ana@@gmail.com", "ana@dependiente@gmail.com"};

        for (String email : emails) {
            FirebaseToken firebaseToken = token("uid-1", email, true);
            when(firebaseAuth.verifyIdToken(TOKEN, true)).thenReturn(firebaseToken);

            TokenRejectedException exception = rejection(TOKEN);

            assertThat(exception.getReason()).isEqualTo(Reason.DOMAIN_NOT_ALLOWED);
        }
    }

    @Test
    @DisplayName("una lista de dominios vacia rechaza todo (fail-closed)")
    void rejectsAllWhenAllowlistIsEmpty() throws Exception {
        FirebaseTokenVerifier closed = new FirebaseTokenVerifier(firebaseAuth, " , ", true);
        FirebaseToken firebaseToken =
                token("uid-1", "david.morales@tecdesoftware.edu.mx", true);
        when(firebaseAuth.verifyIdToken(TOKEN, true)).thenReturn(firebaseToken);

        TokenRejectedException exception = catchThrowableOfType(
                () -> closed.verify(TOKEN), TokenRejectedException.class);

        assertThat(exception.getReason()).isEqualTo(Reason.DOMAIN_NOT_ALLOWED);
        assertThat(exception.getMessage())
                .isEqualTo("El correo no pertenece a un dominio permitido");
    }

    @Test
    @DisplayName("rechaza un token sin correo asociado")
    void rejectsTokenWithoutEmail() throws Exception {
        FirebaseToken firebaseToken = token("uid-1", null, true);
        when(firebaseAuth.verifyIdToken(TOKEN, true)).thenReturn(firebaseToken);

        TokenRejectedException exception = rejection(TOKEN);

        assertThat(exception.getReason()).isEqualTo(Reason.DOMAIN_NOT_ALLOWED);
    }

    @Test
    @DisplayName("rechaza un correo institucional sin verificar")
    void rejectsUnverifiedEmail() throws Exception {
        FirebaseToken firebaseToken =
                token("uid-1", "david.morales@tecdesoftware.edu.mx", false);
        when(firebaseAuth.verifyIdToken(TOKEN, true)).thenReturn(firebaseToken);

        TokenRejectedException exception = rejection(TOKEN);

        assertThat(exception.getReason()).isEqualTo(Reason.EMAIL_NOT_VERIFIED);
    }

    @Test
    @DisplayName("rechaza el token cuando Firebase Auth lanza una excepcion de token")
    void rejectsTokenWhenFirebaseRejectsIt() throws Exception {
        FirebaseAuthException invalid = new FirebaseAuthException(
                ErrorCode.INVALID_ARGUMENT, "invalid token", null, null, null);
        when(firebaseAuth.verifyIdToken(anyString(), anyBoolean()))
                .thenThrow(invalid);

        TokenRejectedException exception = rejection(TOKEN);

        assertThat(exception.getReason()).isEqualTo(Reason.INVALID_TOKEN);
    }

    @Test
    @DisplayName("rechaza un token revocado como inválido")
    void rejectsRevokedTokenAsInvalid() throws Exception {
        FirebaseAuthException revoked = new FirebaseAuthException(
                ErrorCode.INVALID_ARGUMENT, "revoked", null, null,
                AuthErrorCode.REVOKED_ID_TOKEN);
        when(firebaseAuth.verifyIdToken(anyString(), anyBoolean()))
                .thenThrow(revoked);

        TokenRejectedException exception = rejection(TOKEN);

        assertThat(exception.getReason()).isEqualTo(Reason.INVALID_TOKEN);
    }

    @Test
    @DisplayName("rechaza un token expirado como inválido")
    void rejectsExpiredTokenAsInvalid() throws Exception {
        FirebaseAuthException expired = new FirebaseAuthException(
                ErrorCode.INVALID_ARGUMENT, "expired", null, null,
                AuthErrorCode.EXPIRED_ID_TOKEN);
        when(firebaseAuth.verifyIdToken(anyString(), anyBoolean()))
                .thenThrow(expired);

        TokenRejectedException exception = rejection(TOKEN);

        assertThat(exception.getReason()).isEqualTo(Reason.INVALID_TOKEN);
    }

    @Test
    @DisplayName("clasifica UNAVAILABLE como infraestructura")
    void classifiesUnavailableAsInfrastructure() throws Exception {
        FirebaseAuthException unavailable = new FirebaseAuthException(
                ErrorCode.UNAVAILABLE, "unavailable", null, null, null);
        when(firebaseAuth.verifyIdToken(anyString(), anyBoolean()))
                .thenThrow(unavailable);

        TokenRejectedException exception = rejection(TOKEN);

        assertThat(exception.getReason()).isEqualTo(Reason.UNAVAILABLE);
    }

    @Test
    @DisplayName("clasifica DEADLINE_EXCEEDED como infraestructura")
    void classifiesDeadlineExceededAsInfrastructure() throws Exception {
        FirebaseAuthException timeout = new FirebaseAuthException(
                ErrorCode.DEADLINE_EXCEEDED, "timeout", null, null, null);
        when(firebaseAuth.verifyIdToken(anyString(), anyBoolean()))
                .thenThrow(timeout);

        TokenRejectedException exception = rejection(TOKEN);

        assertThat(exception.getReason()).isEqualTo(Reason.UNAVAILABLE);
    }

    @Test
    @DisplayName("clasifica INTERNAL como infraestructura")
    void classifiesInternalAsInfrastructure() throws Exception {
        FirebaseAuthException internal = new FirebaseAuthException(
                ErrorCode.INTERNAL, "internal", null, null, null);
        when(firebaseAuth.verifyIdToken(anyString(), anyBoolean()))
                .thenThrow(internal);

        TokenRejectedException exception = rejection(TOKEN);

        assertThat(exception.getReason()).isEqualTo(Reason.UNAVAILABLE);
    }

    @Test
    @DisplayName("no clasifica UNKNOWN como infraestructura de forma indiscriminada")
    void doesNotClassifyUnknownAsInfrastructure() throws Exception {
        FirebaseAuthException unknown = new FirebaseAuthException(
                ErrorCode.UNKNOWN, "unknown", null, null, null);
        when(firebaseAuth.verifyIdToken(anyString(), anyBoolean()))
                .thenThrow(unknown);

        TokenRejectedException exception = rejection(TOKEN);

        assertThat(exception.getReason()).isEqualTo(Reason.INVALID_TOKEN);
    }

    @Test
    @DisplayName("rechaza un token vacio sin consultar Firebase")
    void rejectsBlankTokenWithoutCallingFirebase() {
        TokenRejectedException exception = rejection("   ");

        assertThat(exception.getReason()).isEqualTo(Reason.INVALID_TOKEN);
        verifyNoInteractions(firebaseAuth);
    }

    @Test
    @DisplayName("permite correo sin verificar cuando la politica lo desactiva")
    void allowsUnverifiedEmailWhenPolicyDisabled() throws Exception {
        FirebaseTokenVerifier permissive =
                new FirebaseTokenVerifier(firebaseAuth, "@tecdesoftware.edu.mx", false);
        FirebaseToken firebaseToken =
                token("uid-1", "david.morales@tecdesoftware.edu.mx", false);
        when(firebaseAuth.verifyIdToken(TOKEN, true)).thenReturn(firebaseToken);

        FirebaseIdentity identity = permissive.verify(TOKEN);

        assertThat(identity.emailVerified()).isFalse();
    }
}
