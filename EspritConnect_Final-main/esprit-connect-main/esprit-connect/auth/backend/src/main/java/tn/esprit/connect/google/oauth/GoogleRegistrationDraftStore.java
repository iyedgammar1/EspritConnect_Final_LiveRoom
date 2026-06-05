package tn.esprit.connect.google.oauth;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class GoogleRegistrationDraftStore {

    private static final int TTL_SECONDS = 300;

    public record DraftEntry(
            Instant expiry,
            String providerId,
            String email,
            String firstName,
            String lastName,
            String pictureUrl
    ) {}

    private final Map<String, DraftEntry> store = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    public String createDraft(String providerId, String email, String firstName, String lastName, String pictureUrl) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        purgeExpired();
        store.put(token, new DraftEntry(
                Instant.now().plusSeconds(TTL_SECONDS),
                providerId, email, firstName, lastName, pictureUrl
        ));
        return token;
    }

    public DraftEntry getDraft(String token) {
        if (token == null) return null;
        DraftEntry entry = store.get(token);
        if (entry == null || Instant.now().isAfter(entry.expiry())) {
            store.remove(token);
            return null;
        }
        return entry;
    }

    public void consumeDraft(String token) {
        store.remove(token);
    }

    private void purgeExpired() {
        Instant now = Instant.now();
        store.entrySet().removeIf(e -> now.isAfter(e.getValue().expiry()));
    }
}
