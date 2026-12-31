
package nukkaddrop_backend.controller;

import nukkaddrop_backend.dto.RegistrationRequest;
import nukkaddrop_backend.dto.UserResponse;
import nukkaddrop_backend.dto.UserUpdateRequest;
import nukkaddrop_backend.entity.User;
import nukkaddrop_backend.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Locale;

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

    // Check whether the authenticated user is an Admin.
    private boolean isAdmin(Authentication authentication) {

        return authentication != null &&
                authentication.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                authority.getAuthority()
                                        .equals("ROLE_ADMIN"));
    }

    // Public registration for non-admin users.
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

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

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
        user.setActive(true);

        User savedUser = userRepository.save(user);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new UserResponse(savedUser));
    }

    // Admin can list all users, including inactive accounts.
    @GetMapping
    public ResponseEntity<?> getAllUsers(
            Authentication authentication) {

        if (!isAdmin(authentication)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("Only Admin can view all users");
        }

        List<UserResponse> users = userRepository.findAll()
                .stream()
                .map(UserResponse::new)
                .toList();

        return ResponseEntity.ok(users);
    }

    // Admin or account owner can view a user.
    @GetMapping("/{id}")
    public ResponseEntity<?> getUserById(
            @PathVariable Long id,
            Authentication authentication) {

        return userRepository.findById(id)
                .map(user -> {

                    boolean admin = isAdmin(authentication);

                    boolean owner = authentication != null &&
                            user.getEmail().equalsIgnoreCase(
                                    authentication.getName());

                    if (!admin && !owner) {
                        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                                .body("You cannot access this user");
                    }

                    return ResponseEntity.ok(
                            new UserResponse(user));
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // Users can update their own profile.
    @PutMapping("/{id}")
    public ResponseEntity<?> updateUser(
            @PathVariable Long id,
            @RequestBody UserUpdateRequest request,
            Authentication authentication) {

        return userRepository.findByIdAndActiveTrue(id)
                .map(user -> {

                    if (authentication == null ||
                            !user.getEmail().equalsIgnoreCase(
                                    authentication.getName())) {

                        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                                .body("You can only update your own profile");
                    }

                    boolean invalidateTokens = false;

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
                                .trim()
                                .toLowerCase(Locale.ROOT);

                        if (!newEmail.equalsIgnoreCase(user.getEmail())) {

                            if (userRepository.findByEmail(newEmail).isPresent()) {
                                return ResponseEntity.status(HttpStatus.CONFLICT)
                                        .body("Email is already registered");
                            }

                            user.setEmail(newEmail);
                            invalidateTokens = true;
                        }
                    }

                    if (request.getPassword() != null &&
                            !request.getPassword().isBlank()) {

                        if (request.getPassword().length() < 8) {
                            return ResponseEntity.badRequest()
                                    .body("Password must contain at least 8 characters");
                        }

                        user.setPassword(
                                passwordEncoder.encode(
                                        request.getPassword())
                        );

                        invalidateTokens = true;
                    }

                    if (invalidateTokens) {
                        user.setTokenVersion(user.getTokenVersion() + 1);
                    }

                    User updatedUser = userRepository.save(user);

                    return ResponseEntity.ok(
                            new UserResponse(updatedUser));
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // Admin-only account deactivation.
    @PutMapping("/{id}/deactivate")
    public ResponseEntity<?> deactivateUser(
            @PathVariable Long id,
            Authentication authentication) {

        if (!isAdmin(authentication)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("Only Admin can deactivate users");
        }

        User user = userRepository.findById(id).orElse(null);

        if (user == null) {
            return ResponseEntity.notFound().build();
        }

        if (!user.isActive()) {
            return ResponseEntity.badRequest()
                    .body("User is already inactive");
        }

        if (user.getEmail().equalsIgnoreCase(
                authentication.getName())) {

            return ResponseEntity.badRequest()
                    .body("You cannot deactivate your own account");
        }

        if (user.getRole() == User.Role.ADMIN &&
                userRepository.countByRoleAndActiveTrue(
                        User.Role.ADMIN) <= 1) {

            return ResponseEntity.badRequest()
                    .body("Cannot deactivate the last active Admin");
        }

        // Revoke all previously issued tokens.
        user.setTokenVersion(user.getTokenVersion() + 1);
        user.setActive(false);

        User savedUser = userRepository.save(user);

        return ResponseEntity.ok(new UserResponse(savedUser));
    }

    // Admin-only account reactivation.
    @PutMapping("/{id}/reactivate")
    public ResponseEntity<?> reactivateUser(
            @PathVariable Long id,
            Authentication authentication) {

        if (!isAdmin(authentication)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("Only Admin can reactivate users");
        }

        User user = userRepository.findById(id).orElse(null);

        if (user == null) {
            return ResponseEntity.notFound().build();
        }

        if (user.isActive()) {
            return ResponseEntity.badRequest()
                    .body("User is already active");
        }

        user.setActive(true);

        User savedUser = userRepository.save(user);

        return ResponseEntity.ok(new UserResponse(savedUser));
    }

    // Keep the old DELETE endpoint for compatibility.
    // It performs soft deactivation instead of physical deletion.
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteUser(
            @PathVariable Long id,
            Authentication authentication) {

        return deactivateUser(id, authentication);
    }
}
