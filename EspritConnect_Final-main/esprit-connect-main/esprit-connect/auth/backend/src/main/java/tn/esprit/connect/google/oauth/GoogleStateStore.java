package tn.esprit.connect.google.oauth;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class GoogleStateStore {

    private static final int TTL_SECONDS = 600;

    public record StateEntry(Instant expiry, String intent) {}

    private final Map<String, StateEntry> store = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    public String generateState(String intent) {
        byte[] bytes = new byte[24];
        random.nextBytes(bytes);
        String state = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        purgeExpired();
        store.put(state, new StateEntry(Instant.now().plusSeconds(TTL_SECONDS), intent != null ? intent : ""));
        return state;
    }

    public String consumeState(String state) {
        if (state == null) return null;
        StateEntry entry = store.remove(state);
        if (entry == null || Instant.now().isAfter(entry.expiry())) return null;
        return entry.intent();
    }

    private void purgeExpired() {
        Instant now = Instant.now();
        store.entrySet().removeIf(e -> now.isAfter(e.getValue().expiry()));
    }
}
