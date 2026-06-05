package tn.esprit.espritconnect.auth.security;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * STUB TEMPORAIRE — sera remplacé par UserPrincipal du Membre 1.
 * Forme attendue : id (Long) + email + role pour @AuthenticationPrincipal.
 */
@Getter
@AllArgsConstructor
public class UserPrincipal {
    private final Long id;
    private final String email;
    private final String role;
}
