package tn.esprit.connect.google.oauth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.connect.auth.AuthService;
import tn.esprit.connect.auth.dto.LoginResponse;
import tn.esprit.connect.google.oauth.dto.GoogleTokenResponse;
import tn.esprit.connect.google.oauth.dto.GoogleUserInfo;
import tn.esprit.connect.user.UserEntity;
import tn.esprit.connect.user.UserService;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Base64;
import java.util.Map;

@RestController
@RequestMapping("/auth/google")
public class GoogleOAuthController {

    private static final Logger log = LoggerFactory.getLogger(GoogleOAuthController.class);

    private final GoogleOAuthService oauthService;
    private final GoogleStateStore stateStore;
    private final GoogleRegistrationDraftStore draftStore;
    private final UserService userService;
    private final AuthService authService;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Value("${app.google.client-id}")
    private String googleClientId;

    public GoogleOAuthController(GoogleOAuthService oauthService,
                                 GoogleStateStore stateStore,
                                 GoogleRegistrationDraftStore draftStore,
                                 UserService userService,
                                 AuthService authService) {
        this.oauthService = oauthService;
        this.stateStore = stateStore;
        this.draftStore = draftStore;
        this.userService = userService;
        this.authService = authService;
    }

    /**
     * Step 1 — redirect browser to Google's account selection page.
     * Optional {@code intent=register} triggers the registration draft flow.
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

    /** Step 2 — Google redirects here after the user grants permission */
    @GetMapping("/callback")
    public ResponseEntity<Void> callback(
            @RequestParam(required = false) String code,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String error) {

        if (error != null || code == null) {
            log.warn("Google OAuth error: {}", error);
            return redirect(frontendUrl + "/login?error=google_denied");
        }

        String intent = stateStore.consumeState(state);
        if (intent == null) {
            log.warn("Invalid or expired Google OAuth state: {}", state);
            return redirect(frontendUrl + "/login?error=google_invalid_state");
        }

        try {
            GoogleTokenResponse tokenResponse = oauthService.exchangeCodeForToken(code);
            GoogleUserInfo userInfo = oauthService.fetchUserInfo(tokenResponse.accessToken());

            if ("register".equals(intent)) {
                String embeddedPhoto = downloadPhotoAsBase64(userInfo.picture());
                String draftToken = draftStore.createDraft(
                        userInfo.sub(),
                        userInfo.email(),
                        userInfo.givenName() != null ? userInfo.givenName() : "",
                        userInfo.familyName() != null ? userInfo.familyName() : "",
                        embeddedPhoto != null ? embeddedPhoto : userInfo.picture()
                );
                return redirect(frontendUrl + "/register?googleDraft=" + draftToken);
            }

            UserEntity user = userService.findOrCreateFromGoogle(userInfo);
            LoginResponse loginResponse = authService.loginFromGoogle(user);

            String successUrl = frontendUrl + "/auth/success"
                    + "?token=" + loginResponse.accessToken()
                    + "&expiresIn=" + loginResponse.expiresInMs();
            return redirect(successUrl);

        } catch (Exception ex) {
            log.error("Google callback error", ex);
            return redirect(frontendUrl + "/login?error=google_error");
        }
    }

    /**
     * Frontend calls this after being redirected to /register?googleDraft=TOKEN
     * to retrieve the pre-filled profile data from the OAuth session.
     */
    @GetMapping("/registration-draft")
    public ResponseEntity<?> getRegistrationDraft(@RequestParam String token) {
        GoogleRegistrationDraftStore.DraftEntry draft = draftStore.getDraft(token);
        if (draft == null) {
            return ResponseEntity.status(HttpStatus.GONE)
                    .body(Map.of("message", "Session Google expirée. Reconnectez-vous avec Google."));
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
            log.warn("Could not download Google profile photo: {}", e.getMessage());
            return null;
        }
    }

    private boolean isDevMode() {
        return "YOUR_GOOGLE_CLIENT_ID".equals(googleClientId)
                || googleClientId == null
                || googleClientId.isBlank();
    }

    /**
     * Dev-mode: serve a local sign-in form so the developer can type the email/name of the
     * Google account to simulate. Real OAuth is used once a real client-id is configured.
     */
    private ResponseEntity<String> devLoginForm(String intent) {
        String safeIntent = (intent == null) ? "" : intent;
        String html = DEV_FORM_TEMPLATE.replace("__INTENT__", safeIntent);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "text/html; charset=utf-8")
                .body(html);
    }

    /** Dev-mode form submission target — builds a Google profile from the typed values. */
    @GetMapping("/dev-complete")
    public ResponseEntity<Void> devComplete(
            @RequestParam(required = false, defaultValue = "") String intent,
            @RequestParam String email,
            @RequestParam(required = false, defaultValue = "") String firstName,
            @RequestParam(required = false, defaultValue = "") String lastName) {

        log.info("[DEV MODE] Google dev-complete for {} (intent={})", email, intent);
        String safeEmail = email.trim();
        String providerId = "google-" + Integer.toHexString(safeEmail.toLowerCase().hashCode());
        GoogleUserInfo userInfo = new GoogleUserInfo(
                providerId, safeEmail, true, firstName.trim(), lastName.trim(), null,
                (firstName.trim() + " " + lastName.trim()).trim());

        if ("register".equals(intent)) {
            String draftToken = draftStore.createDraft(
                    userInfo.sub(), userInfo.email(),
                    userInfo.givenName(), userInfo.familyName(), userInfo.picture());
            return redirect(frontendUrl + "/register?googleDraft=" + draftToken);
        }

        UserEntity user = userService.findOrCreateFromGoogle(userInfo);
        LoginResponse loginResponse = authService.loginFromGoogle(user);
        return redirect(frontendUrl + "/auth/success"
                + "?token=" + loginResponse.accessToken()
                + "&expiresIn=" + loginResponse.expiresInMs());
    }

    private static final String DEV_FORM_TEMPLATE = """
            <!DOCTYPE html>
            <html lang="fr"><head><meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <title>Sign in with Google</title>
            <style>
              body{font-family:-apple-system,Segoe UI,Roboto,Arial,sans-serif;background:#fff;display:flex;align-items:center;justify-content:center;min-height:100vh;margin:0}
              .card{border:1px solid #dadce0;padding:40px;border-radius:8px;width:340px}
              .g{font-size:1.5rem;font-weight:500;margin:0 0 6px}
              .g span:nth-child(1){color:#4285F4}.g span:nth-child(2){color:#EA4335}.g span:nth-child(3){color:#FBBC05}.g span:nth-child(4){color:#4285F4}.g span:nth-child(5){color:#34A853}.g span:nth-child(6){color:#EA4335}
              h1{font-size:1.3rem;font-weight:400;margin:8px 0 4px;color:#202124}
              .sub{color:#b15c00;background:#fff4e5;border:1px solid #ffd591;border-radius:6px;padding:6px 10px;font-size:.72rem;margin:10px 0 18px}
              label{display:block;font-size:.78rem;color:#5f6368;margin:14px 0 4px}
              input{width:100%;box-sizing:border-box;padding:12px;border:1px solid #dadce0;border-radius:4px;font-size:.95rem}
              input:focus{outline:none;border-color:#4285F4}
              button{width:100%;margin-top:24px;padding:11px;background:#1a73e8;color:#fff;border:none;border-radius:4px;font-size:.95rem;font-weight:500;cursor:pointer}
              button:hover{background:#1765cc}
              .note{margin-top:16px;font-size:.7rem;color:#999;text-align:center}
            </style></head>
            <body><div class="card">
              <p class="g"><span>G</span><span>o</span><span>o</span><span>g</span><span>l</span><span>e</span></p>
              <h1>Connexion</h1>
              <p class="sub">Mode développement — saisissez les informations du compte Google à utiliser.</p>
              <form method="get" action="/api/auth/google/dev-complete">
                <input type="hidden" name="intent" value="__INTENT__">
                <label>Adresse e-mail</label>
                <input type="email" name="email" required autofocus placeholder="prenom.nom@gmail.com">
                <label>Prénom</label>
                <input type="text" name="firstName" required placeholder="Prénom">
                <label>Nom</label>
                <input type="text" name="lastName" required placeholder="Nom">
                <button type="submit">Suivant</button>
              </form>
              <p class="note">Simulation locale — aucune connexion réelle à Google.</p>
            </div></body></html>
            """;
}
