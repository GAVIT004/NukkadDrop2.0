
package nukkaddrop_backend.service;

import nukkaddrop_backend.entity.User;
import nukkaddrop_backend.repository.UserRepository;
import nukkaddrop_backend.security.JwtService;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    // AUTHENTICATE USER
    public User authenticate(String email, String password) {

        if (email == null || email.isBlank()
                || password == null || password.isBlank()) {
            return null;
        }

        String normalizedEmail =
                email.trim().toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmail(normalizedEmail)
                .orElse(null);

        if (user == null || !user.isActive()) {
            return null;
        }

        if (user.getPassword() == null || user.getRole() == null) {
            return null;
        }

        if (!passwordEncoder.matches(
                password,
                user.getPassword())) {

            return null;
        }

        return user;
    }

    // GENERATE JWT TOKEN
    public String generateToken(User user) {

        if (user == null) {
            throw new IllegalArgumentException(
                    "User cannot be null"
            );
        }

        if (user.getEmail() == null || user.getEmail().isBlank()) {
            throw new IllegalArgumentException(
                    "User email cannot be empty"
            );
        }

        if (user.getRole() == null) {
            throw new IllegalArgumentException(
                    "User role cannot be null"
            );
        }

        return jwtService.generateToken(
                user.getEmail().trim().toLowerCase(Locale.ROOT),
                user.getRole().name(),
                user.getTokenVersion()
        );
    }
}
