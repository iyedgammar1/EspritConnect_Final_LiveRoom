package tn.esprit.connect.linkedin;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.connect.linkedin.dto.*;
import tn.esprit.connect.mail.MailNotificationService;

import java.time.Instant;
import java.util.Optional;

@Service
public class LinkedInAuthService {

    private static final Logger log = LoggerFactory.getLogger(LinkedInAuthService.class);

    private final LinkedInAccountRepository accountRepository;
    private final LinkedInResetCodeStore resetCodeStore;
    private final PasswordEncoder passwordEncoder;
    private final MailNotificationService mailNotificationService;

    @Value("${app.linkedin.reset-code-ttl-minutes:15}")
    private int resetCodeTtlMinutes;

    public LinkedInAuthService(
            LinkedInAccountRepository accountRepository,
            LinkedInResetCodeStore resetCodeStore,
            PasswordEncoder passwordEncoder,
            MailNotificationService mailNotificationService
    ) {
        this.accountRepository = accountRepository;
        this.resetCodeStore = resetCodeStore;
        this.passwordEncoder = passwordEncoder;
        this.mailNotificationService = mailNotificationService;
    }

    @Transactional
    public LinkedInLoginResponse login(LinkedInLoginRequest request) {
        String email = normalize(request.email());
        LinkedInAccountEntity account = accountRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Identifiants LinkedIn incorrects. Utilisez « Mot de passe oublié » pour définir un mot de passe."));

        if (!passwordEncoder.matches(request.password(), account.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identifiants LinkedIn incorrects.");
        }

        // Backfill the simulated profile for legacy accounts created before this feature.
        if (account.getFirstName() == null || account.getFirstName().isBlank()) {
            populateSimulatedProfile(account);
            account.setUpdatedAt(Instant.now());
            accountRepository.save(account);
        }

        return new LinkedInLoginResponse(
                "Connexion LinkedIn réussie.",
                account.getFirstName(),
                account.getLastName(),
                account.getPictureUrl(),
                account.getDateOfBirth()
        );
    }

    public LinkedInForgotPasswordResponse requestResetCode(LinkedInEmailRequest request) {
        String email = normalize(request.email());
        String code = resetCodeStore.issueCode(email, resetCodeTtlMinutes);

        boolean emailSent = mailNotificationService.sendLinkedInResetCode(email, code, resetCodeTtlMinutes);

        if (emailSent) {
            return new LinkedInForgotPasswordResponse(
                    "Un code de vérification a été envoyé à votre adresse e-mail.",
                    maskEmail(email),
                    true,
                    null,
                    null
            );
        }

        log.info("=== Code LinkedIn (e-mail non configuré) pour {} : {} (valide {} min) ===",
                email, code, resetCodeTtlMinutes);

        return new LinkedInForgotPasswordResponse(
                "Code généré. Consultez le code affiché ci-dessous (e-mail non configuré).",
                maskEmail(email),
                false,
                "Aucun e-mail n'est envoyé tant que le serveur SMTP n'est pas configuré "
                        + "(app.mail.enabled=true + identifiants SMTP).",
                code
        );
    }

    public LinkedInVerifyCodeResponse verifyCode(LinkedInVerifyCodeRequest request) {
        String email = normalize(request.email());
        Optional<String> resetToken = resetCodeStore.verifyCode(email, request.code().trim());
        if (resetToken.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "Code invalide ou expiré. Demandez un nouveau code.");
        }
        return new LinkedInVerifyCodeResponse(
                "Code vérifié. Choisissez un nouveau mot de passe.",
                resetToken.get()
        );
    }

    @Transactional
    public LinkedInMessageResponse resetPassword(LinkedInResetPasswordRequest request) {
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Les mots de passe ne correspondent pas.");
        }

        String email = normalize(request.email());
        if (!resetCodeStore.consumeResetToken(email, request.resetToken())) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "Session de réinitialisation invalide ou expirée.");
        }

        LinkedInAccountEntity account = accountRepository.findByEmailIgnoreCase(email)
                .orElseGet(() -> {
                    LinkedInAccountEntity created = new LinkedInAccountEntity();
                    created.setEmail(email);
                    return created;
                });

        account.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        if (account.getFirstName() == null || account.getFirstName().isBlank()) {
            populateSimulatedProfile(account);
        }
        account.setUpdatedAt(Instant.now());
        accountRepository.save(account);

        return new LinkedInMessageResponse("Votre mot de passe LinkedIn a été mis à jour.");
    }

    /**
     * Builds a deterministic, simulated LinkedIn profile from the e-mail address.
     * (Real LinkedIn profile APIs require partner-level OAuth scopes that are not
     * available here, so we derive demo data — name from the address, a stable
     * avatar and a plausible date of birth.)
     */
    private void populateSimulatedProfile(LinkedInAccountEntity account) {
        String email = account.getEmail();
        String local = email.contains("@") ? email.substring(0, email.indexOf('@')) : email;
        String[] parts = local.replaceAll("[._-]+", " ").trim().split("\\s+");

        String first = capitalize(parts.length > 0 ? parts[0] : "Member");
        String last = parts.length > 1 ? capitalize(parts[parts.length - 1]) : "";
        account.setFirstName(first);
        account.setLastName(last);

        account.setPictureUrl("https://i.pravatar.cc/300?u=" + email);

        // Stable date of birth derived from the e-mail hash (between 1996 and 2003).
        int h = Math.abs(email.hashCode());
        int year = 1996 + (h % 8);
        int month = 1 + (h / 8 % 12);
        int day = 1 + (h / 96 % 28);
        account.setDateOfBirth(String.format("%04d-%02d-%02d", year, month, day));
    }

    private static String capitalize(String value) {
        if (value == null || value.isBlank()) return "";
        return value.substring(0, 1).toUpperCase() + value.substring(1).toLowerCase();
    }

    static String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 1) {
            return email;
        }
        String local = email.substring(0, at);
        String domain = email.substring(at);
        String visible = local.substring(0, 1);
        return visible + "*".repeat(Math.max(1, local.length() - 1)) + domain;
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase();
    }
}
