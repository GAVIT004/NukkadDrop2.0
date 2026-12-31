
package nukkaddrop_backend.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import nukkaddrop_backend.entity.User;
import nukkaddrop_backend.repository.UserRepository;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            UserRepository userRepository) {

        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);

        // Continue without authentication if no token is provided.
        if (authHeader == null || authHeader.isBlank()) {
            filterChain.doFilter(request, response);
            return;
        }

        // Validate Bearer token format.
        if (!authHeader.regionMatches(
                true, 0, "Bearer ", 0, 7)) {

            sendUnauthorized(response);
            return;
        }

        String token = authHeader.substring(7).trim();

        if (token.isEmpty()) {
            sendUnauthorized(response);
            return;
        }

        try {

            // Validate JWT signature and expiration.
            if (!jwtService.isTokenValid(token)) {
                sendUnauthorized(response);
                return;
            }

            // Avoid replacing existing authentication.
            if (SecurityContextHolder.getContext()
                    .getAuthentication() == null) {

                // Extract email from JWT.
                String email = jwtService.extractEmail(token);

                if (email == null || email.isBlank()) {
                    sendUnauthorized(response);
                    return;
                }

                // Fetch active user from database.
                User user = userRepository.findByEmail(email)
                        .filter(User::isActive)
                        .orElse(null);

                // Reject inactive or deleted accounts.
                if (user == null || user.getRole() == null) {
                    sendUnauthorized(response);
                    return;
                }

                // Use current database role.
                SimpleGrantedAuthority authority =
                        new SimpleGrantedAuthority(
                                "ROLE_" + user.getRole().name()
                        );

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                email,
                                null,
                                Collections.singletonList(authority)
                        );

                authentication.setDetails(
                        new WebAuthenticationDetailsSource()
                                .buildDetails(request)
                );

                SecurityContext context =
                        SecurityContextHolder.createEmptyContext();

                context.setAuthentication(authentication);

                SecurityContextHolder.setContext(context);
            }

        } catch (RuntimeException e) {

            SecurityContextHolder.clearContext();

            sendUnauthorized(response);
            return;
        }

        filterChain.doFilter(request, response);
    }

    // SEND UNAUTHORIZED RESPONSE
    private void sendUnauthorized(
            HttpServletResponse response) throws IOException {

        SecurityContextHolder.clearContext();

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

        response.setContentType(MediaType.APPLICATION_JSON_VALUE);

        response.getWriter().write(
                "{\"error\":\"Unauthorized - Invalid or expired JWT token\"}"
        );
    }
}
