
package nukkaddrop_backend.config;

import nukkaddrop_backend.entity.User;
import nukkaddrop_backend.repository.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.Locale;

@Configuration
public class AdminAccountInitializer {

    @Bean
    public CommandLineRunner initializeAdmin(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.name:}") String name,
            @Value("${app.admin.email:}") String email,
            @Value("${app.admin.password:}") String password) {

        return args -> {

            if (name.isBlank() && email.isBlank() && password.isBlank()) {
                System.out.println(
                        "Admin bootstrap skipped: credentials not configured."
                );
                return;
            }

            if (name.isBlank() || email.isBlank() || password.isBlank()) {
                throw new IllegalStateException(
                        "Admin bootstrap requires name, email and password."
                );
            }

            String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

            Optional<User> existingUser =
                    userRepository.findByEmail(normalizedEmail);

            if (existingUser.isPresent()) {
                if (existingUser.get().getRole() != User.Role.ADMIN) {
                    throw new IllegalStateException(
                            "Configured admin email already belongs to a non-admin user."
                    );
                }

                System.out.println("Admin account already exists. No changes made.");
                return;
            }

            if (password.length() < 12) {
                throw new IllegalStateException(
                        "Admin password must contain at least 12 characters."
                );
            }

            User admin = new User();
            admin.setName(name.trim());
            admin.setEmail(normalizedEmail);
            admin.setPassword(passwordEncoder.encode(password));
            admin.setRole(User.Role.ADMIN);

            userRepository.save(admin);

            System.out.println("Admin account created successfully.");
        };
    }
}
