
package nukkaddrop_backend.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import nukkaddrop_backend.entity.User;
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

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader =
                request.getHeader(HttpHeaders.AUTHORIZATION);

        // Continue if no token is provided.
        if (authHeader == null || authHeader.isBlank()) {
            System.out.println("JWT DEBUG: No token received.");
            filterChain.doFilter(request, response);
            return;
        }

        // Validate Bearer format.
        if (!authHeader.startsWith("Bearer ")) {
            System.out.println("JWT DEBUG: Invalid authorization format.");
            sendUnauthorized(response);
            return;
        }

        String token = authHeader.substring(7).trim();

        if (token.isEmpty()) {
            System.out.println("JWT DEBUG: Empty token.");
            sendUnauthorized(response);
            return;
        }

        try {
            boolean valid = jwtService.isTokenValid(token);

            System.out.println("JWT token valid: " + valid);

            if (!valid) {
                sendUnauthorized(response);
                return;
            }

            if (SecurityContextHolder.getContext()
                    .getAuthentication() == null) {

                String email = jwtService.extractEmail(token);
                String role = jwtService.extractRole(token);

                if (email == null || email.isBlank()
                        || role == null || role.isBlank()) {

                    System.out.println(
                            "JWT DEBUG: Email or role missing.");

                    sendUnauthorized(response);
                    return;
                }

                User.Role userRole = User.Role.valueOf(role);

                SimpleGrantedAuthority authority =
                        new SimpleGrantedAuthority(
                                "ROLE_" + userRole.name());

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                email,
                                null,
                                Collections.singletonList(authority));

                authentication.setDetails(
                        new WebAuthenticationDetailsSource()
                                .buildDetails(request));

                SecurityContext context =
                        SecurityContextHolder.createEmptyContext();

                context.setAuthentication(authentication);

                SecurityContextHolder.setContext(context);

                System.out.println(
                        "JWT DEBUG: Authentication successfully set.");
                System.out.println("Authenticated email: " + email);
                System.out.println("Authenticated role: "
                        + userRole.name());
            }

        } catch (Exception e) {

            System.out.println("JWT DEBUG: Authentication failed.");
            System.out.println("Exception: "
                    + e.getClass().getSimpleName());

            SecurityContextHolder.clearContext();

            sendUnauthorized(response);
            return;
        }

        System.out.println("========== JWT DEBUG END ==========\n");

        filterChain.doFilter(request, response);
    }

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
