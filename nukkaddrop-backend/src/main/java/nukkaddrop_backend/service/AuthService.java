
package nukkaddrop_backend.service;

import nukkaddrop_backend.entity.User;
import nukkaddrop_backend.repository.UserRepository;
import nukkaddrop_backend.security.JwtService;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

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

        // Validate input.
        if (email == null || email.isBlank()
                || password == null || password.isBlank()) {
            return null;
        }

        // Normalize email.
        String normalizedEmail = email.trim();

        // Find user by email.
        User user = userRepository.findByEmail(normalizedEmail)
                .orElse(null);

        // Reject missing or inactive accounts.
        if (user == null || !user.isActive()) {
            return null;
        }

        // Reject accounts without a password hash or role.
        if (user.getPassword() == null || user.getRole() == null) {
            return null;
        }

        // Verify password using BCrypt.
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
                user.getEmail(),
                user.getRole().name()
        );
    }
}
