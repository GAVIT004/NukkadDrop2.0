package nukkaddrop_backend.controller;

import nukkaddrop_backend.dto.RegistrationRequest;
import nukkaddrop_backend.dto.UserResponse;
import nukkaddrop_backend.dto.UserUpdateRequest;
import nukkaddrop_backend.entity.User;
import nukkaddrop_backend.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserController(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // Public registration for non-admin users
    @PostMapping
    public ResponseEntity<?> registerUser(
            @RequestBody RegistrationRequest request) {

        if (request.getName() == null ||
                request.getName().isBlank() ||
                request.getEmail() == null ||
                request.getEmail().isBlank() ||
                request.getPassword() == null ||
                request.getPassword().length() < 8 ||
                request.getRole() == null) {

            return ResponseEntity.badRequest()
                    .body("Valid name, email, role and password of at least 8 characters are required");
        }

        if (request.getRole() == User.Role.ADMIN) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("Public ADMIN registration is not allowed");
        }

        String email = request.getEmail().trim().toLowerCase();

        if (userRepository.findByEmail(email).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("Email is already registered");
        }

        User user = new User();
        user.setName(request.getName().trim());
        user.setEmail(email);
        user.setPassword(
                passwordEncoder.encode(request.getPassword())
        );
        user.setRole(request.getRole());

        User savedUser = userRepository.save(user);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new UserResponse(savedUser));
    }

    // Admin can list all users
    @GetMapping
    public List<UserResponse> getAllUsers() {

        return userRepository.findAll()
                .stream()
                .map(UserResponse::new)
                .toList();
    }

    // Admin or the account owner can view a user
    @GetMapping("/{id}")
    public ResponseEntity<?> getUserById(
            @PathVariable Long id,
            Authentication authentication) {

        return userRepository.findById(id)
                .map(user -> {

                    boolean isAdmin = authentication.getAuthorities()
                            .stream()
                            .anyMatch(authority ->
                                    authority.getAuthority()
                                            .equals("ROLE_ADMIN"));

                    boolean isOwner = user.getEmail()
                            .equalsIgnoreCase(authentication.getName());

                    if (!isAdmin && !isOwner) {
                        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                                .body("You cannot access this user");
                    }

                    return ResponseEntity.ok(new UserResponse(user));
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // Users can update their own profile, not their role
    @PutMapping("/{id}")
    public ResponseEntity<?> updateUser(
            @PathVariable Long id,
            @RequestBody UserUpdateRequest request,
            Authentication authentication) {

        return userRepository.findById(id)
                .map(user -> {

                    if (!user.getEmail().equalsIgnoreCase(
                            authentication.getName())) {

                        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                                .body("You can only update your own profile");
                    }

                    if (request.getName() != null) {
                        if (request.getName().isBlank()) {
                            return ResponseEntity.badRequest()
                                    .body("Name cannot be blank");
                        }

                        user.setName(request.getName().trim());
                    }

                    if (request.getEmail() != null) {
                        if (request.getEmail().isBlank()) {
                            return ResponseEntity.badRequest()
                                    .body("Email cannot be blank");
                        }

                        String newEmail = request.getEmail()
                                .trim().toLowerCase();

                        if (!newEmail.equalsIgnoreCase(user.getEmail()) &&
                                userRepository.findByEmail(newEmail).isPresent()) {

                            return ResponseEntity.status(HttpStatus.CONFLICT)
                                    .body("Email is already registered");
                        }

                        user.setEmail(newEmail);
                    }

                    if (request.getPassword() != null &&
                            !request.getPassword().isBlank()) {

                        if (request.getPassword().length() < 8) {
                            return ResponseEntity.badRequest()
                                    .body("Password must contain at least 8 characters");
                        }

                        user.setPassword(
                                passwordEncoder.encode(request.getPassword())
                        );
                    }

                    User updatedUser = userRepository.save(user);

                    return ResponseEntity.ok(new UserResponse(updatedUser));
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // Only Admin can delete users
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable Long id) {

        if (!userRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        userRepository.deleteById(id);

        return ResponseEntity.ok("User deleted successfully");
    }
}