package tn.esprit.connect.linkedin.oauth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.connect.auth.AuthService;
import tn.esprit.connect.auth.dto.LoginResponse;
import tn.esprit.connect.linkedin.oauth.dto.LinkedInTokenResponse;
import tn.esprit.connect.linkedin.oauth.dto.LinkedInUserInfo;
import tn.esprit.connect.user.UserEntity;
import tn.esprit.connect.user.UserService;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Base64;
import java.util.Map;

@RestController
@RequestMapping("/auth/linkedin")
public class LinkedInOAuthController {

    private static final Logger log = LoggerFactory.getLogger(LinkedInOAuthController.class);

    private final LinkedInOAuthService oauthService;
    private final LinkedInStateStore stateStore;
    private final LinkedInRegistrationDraftStore draftStore;
    private final UserService userService;
    private final AuthService authService;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Value("${app.linkedin.client-id}")
    private String linkedInClientId;

    public LinkedInOAuthController(LinkedInOAuthService oauthService,
                                   LinkedInStateStore stateStore,
                                   LinkedInRegistrationDraftStore draftStore,
                                   UserService userService,
                                   AuthService authService) {
        this.oauthService = oauthService;
        this.stateStore = stateStore;
        this.draftStore = draftStore;
        this.userService = userService;
        this.authService = authService;
    }

    /**
     * Step 1 — redirect browser to LinkedIn authorization page.
     * Optional {@code intent=register} triggers the registration draft flow instead of login.
     * In dev mode (placeholder client-id), the OAuth flow is simulated locally.
     */
    @GetMapping
    public ResponseEntity<?> initiateLogin(
            @RequestParam(required = false) String intent) {
        if (isDevMode()) {
            return devLoginForm(intent);
        }
        String state = stateStore.generateState(intent);
        String authUrl = oauthService.buildAuthorizationUrl(state);
        return redirect(authUrl);
    }

    /**
     * Force re-authentication (switch account) before starting an OAuth flow.
     * Passes {@code prompt=login} to LinkedIn so the user can pick a different account.
     * In dev mode, behaves identically to initiateLogin.
     */
    @GetMapping("/switch-account")
    public ResponseEntity<?> switchAccount(
            @RequestParam(required = false) String intent) {
        if (isDevMode()) {
            return devLoginForm(intent);
        }
        String state = stateStore.generateState(intent);
        String authUrl = oauthService.buildAuthorizationUrl(state) + "&prompt=login";
        return redirect(authUrl);
    }

    /** Step 2 — LinkedIn redirects here after user grants permission */
    @GetMapping("/callback")
    public ResponseEntity<Void> callback(
            @RequestParam(required = false) String code,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String error) {

        if (error != null || code == null) {
            log.warn("LinkedIn OAuth error: {}", error);
            return redirect(frontendUrl + "/login?error=linkedin_denied");
        }

        String intent = stateStore.consumeState(state);
        if (intent == null) {
            log.warn("Invalid or expired OAuth state: {}", state);
            return redirect(frontendUrl + "/login?error=linkedin_invalid_state");
        }

        try {
            LinkedInTokenResponse tokenResponse = oauthService.exchangeCodeForToken(code);
            LinkedInUserInfo userInfo = oauthService.fetchUserInfo(tokenResponse.accessToken());

            if ("register".equals(intent)) {
                String embeddedPhoto = downloadPhotoAsBase64(userInfo.picture());
                String draftToken = draftStore.createDraft(
                        userInfo.sub(),
                        userInfo.email(),
                        userInfo.givenName() != null ? userInfo.givenName() : "",
                        userInfo.familyName() != null ? userInfo.familyName() : "",
                        embeddedPhoto != null ? embeddedPhoto : userInfo.picture()
                );
                return redirect(frontendUrl + "/register?linkedinDraft=" + draftToken);
            }

            UserEntity user = userService.findOrCreateFromLinkedIn(userInfo);
            LoginResponse loginResponse = authService.loginFromLinkedIn(user);

            String successUrl = frontendUrl + "/auth/success"
                    + "?token=" + loginResponse.accessToken()
                    + "&expiresIn=" + loginResponse.expiresInMs();
            return redirect(successUrl);

        } catch (Exception ex) {
            log.error("LinkedIn callback error", ex);
            return redirect(frontendUrl + "/login?error=linkedin_error");
        }
    }

    /**
     * Frontend calls this after being redirected to /register?linkedinDraft=TOKEN
     * to retrieve the pre-filled profile data from the OAuth session.
     */
    @GetMapping("/registration-draft")
    public ResponseEntity<?> getRegistrationDraft(@RequestParam String token) {
        LinkedInRegistrationDraftStore.DraftEntry draft = draftStore.getDraft(token);
        if (draft == null) {
            return ResponseEntity.status(HttpStatus.GONE)
                    .body(Map.of("message", "Session LinkedIn expirée. Reconnectez-vous avec LinkedIn."));
        }
        return ResponseEntity.ok(Map.of(
                "providerId", draft.providerId(),
                "email", draft.email(),
                "firstName", draft.firstName(),
                "lastName", draft.lastName(),
                "pictureUrl", draft.pictureUrl() != null ? draft.pictureUrl() : ""
        ));
    }

    private ResponseEntity<Void> redirect(String url) {
        return ResponseEntity.status(HttpStatus.FOUND)
                .header(HttpHeaders.LOCATION, url)
                .build();
    }

    /**
     * Downloads a remote image (e.g. LinkedIn CDN photo) and returns it as a
     * base64 data URL so it is stored permanently and never expires.
     * Returns null on any error (caller falls back to the original URL).
     */
    private String downloadPhotoAsBase64(String photoUrl) {
        if (photoUrl == null || photoUrl.isBlank()) return null;
        try {
            HttpClient client = HttpClient.newBuilder()
                    .followRedirects(HttpClient.Redirect.NORMAL)
                    .build();
            HttpRequest req = HttpRequest.newBuilder(URI.create(photoUrl))
                    .GET()
                    .build();
            HttpResponse<byte[]> resp = client.send(req, HttpResponse.BodyHandlers.ofByteArray());
            if (resp.statusCode() != 200) return null;
            String contentType = resp.headers().firstValue("content-type")
                    .orElse("image/jpeg")
                    .split(";")[0].trim();
            if (!contentType.startsWith("image/")) return null;
            String b64 = Base64.getEncoder().encodeToString(resp.body());
            return "data:" + contentType + ";base64," + b64;
        } catch (Exception e) {
            log.warn("Could not download LinkedIn photo: {}", e.getMessage());
            return null;
        }
    }

    /** True when real LinkedIn credentials have not been configured. */
    private boolean isDevMode() {
        return "YOUR_CLIENT_ID".equals(linkedInClientId) || linkedInClientId == null || linkedInClientId.isBlank();
    }

    /**
     * Dev-mode: instead of redirecting to LinkedIn, serve a local sign-in form so the
     * developer can type the email/name of the account to simulate. Real OAuth is used
     * automatically once a real client-id is configured (see isDevMode()).
     */
    private ResponseEntity<String> devLoginForm(String intent) {
        String safeIntent = (intent == null) ? "" : intent;
        String html = DEV_FORM_TEMPLATE.replace("__INTENT__", safeIntent);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "text/html; charset=utf-8")
                .body(html);
    }

    /**
     * Dev-mode form submission target. Builds a LinkedIn profile from the values the user
     * typed and continues exactly like a real OAuth callback would.
     */
    @GetMapping("/dev-complete")
    public ResponseEntity<Void> devComplete(
            @RequestParam(required = false, defaultValue = "") String intent,
            @RequestParam String email,
            @RequestParam(required = false, defaultValue = "") String firstName,
            @RequestParam(required = false, defaultValue = "") String lastName) {

        log.info("[DEV MODE] LinkedIn dev-complete for {} (intent={})", email, intent);
        String safeEmail = email.trim();
        String providerId = "linkedin-" + Integer.toHexString(safeEmail.toLowerCase().hashCode());
        LinkedInUserInfo userInfo = new LinkedInUserInfo(
                providerId, safeEmail, firstName.trim(), lastName.trim(), null, true);

        if ("register".equals(intent)) {
            String draftToken = draftStore.createDraft(
                    userInfo.sub(), userInfo.email(),
                    userInfo.givenName(), userInfo.familyName(), userInfo.picture());
            return redirect(frontendUrl + "/register?linkedinDraft=" + draftToken);
        }

        UserEntity user = userService.findOrCreateFromLinkedIn(userInfo);
        LoginResponse loginResponse = authService.loginFromLinkedIn(user);
        return redirect(frontendUrl + "/auth/success"
                + "?token=" + loginResponse.accessToken()
                + "&expiresIn=" + loginResponse.expiresInMs());
    }

    private static final String DEV_FORM_TEMPLATE = """
            <!DOCTYPE html>
            <html lang="fr"><head><meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <title>Sign in to LinkedIn</title>
            <style>
              body{font-family:-apple-system,Segoe UI,Roboto,Helvetica,Arial,sans-serif;background:#f3f2ef;display:flex;align-items:center;justify-content:center;min-height:100vh;margin:0}
              .card{background:#fff;padding:32px;border-radius:12px;box-shadow:0 4px 24px rgba(0,0,0,.12);width:340px}
              .logo{font-size:1.6rem;font-weight:700;color:#0a66c2;margin:0 0 2px}
              h1{font-size:1.05rem;margin:0 0 4px;color:#000}
              .sub{color:#b15c00;background:#fff4e5;border:1px solid #ffd591;border-radius:6px;padding:6px 10px;font-size:.72rem;margin:0 0 18px}
              label{display:block;font-size:.78rem;color:#444;margin:12px 0 4px;font-weight:600}
              input{width:100%;box-sizing:border-box;padding:11px 12px;border:1px solid #999;border-radius:6px;font-size:.95rem}
              button{width:100%;margin-top:22px;padding:12px;background:#0a66c2;color:#fff;border:none;border-radius:28px;font-size:1rem;font-weight:600;cursor:pointer}
              button:hover{background:#004182}
              .note{margin-top:16px;font-size:.7rem;color:#999;text-align:center}
            </style></head>
            <body><div class="card">
              <p class="logo">Linked<span style="background:#0a66c2;color:#fff;padding:0 4px;border-radius:3px">in</span></p>
              <h1>Connexion à votre compte</h1>
              <p class="sub">Mode développement — saisissez les informations du compte LinkedIn à utiliser.</p>
              <form method="get" action="/api/auth/linkedin/dev-complete">
                <input type="hidden" name="intent" value="__INTENT__">
                <label>Adresse e-mail</label>
                <input type="email" name="email" required autofocus placeholder="prenom.nom@esprit.tn">
                <label>Prénom</label>
                <input type="text" name="firstName" required placeholder="Prénom">
                <label>Nom</label>
                <input type="text" name="lastName" required placeholder="Nom">
                <button type="submit">Continuer</button>
              </form>
              <p class="note">Simulation locale — aucune connexion réelle à LinkedIn.</p>
            </div></body></html>
            """;
}
