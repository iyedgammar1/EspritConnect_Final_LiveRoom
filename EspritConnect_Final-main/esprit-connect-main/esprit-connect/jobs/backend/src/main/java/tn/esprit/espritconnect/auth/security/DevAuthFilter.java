package tn.esprit.espritconnect.auth.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

// Ce filtre est désactivé (app.dev-auth-bypass n'est plus défini).
// Conservé pour compatibilité @ConditionalOnProperty — ne s'active jamais.
@ConditionalOnProperty(name = "app.dev-auth-bypass", havingValue = "true")
public class DevAuthFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        chain.doFilter(req, res);
    }
}
