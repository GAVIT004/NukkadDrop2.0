
package nukkaddrop_backend.controller;

import nukkaddrop_backend.dto.LoginRequest;
import nukkaddrop_backend.dto.LoginResponse;
import nukkaddrop_backend.dto.UserResponse;
import nukkaddrop_backend.entity.User;
import nukkaddrop_backend.service.AuthService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    // USER LOGIN
    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestBody(required = false) LoginRequest request) {

        // Validate request body.
        if (request == null
                || request.getEmail() == null
                || request.getEmail().isBlank()
                || request.getPassword() == null
                || request.getPassword().isBlank()) {

            return ResponseEntity.badRequest()
                    .body("Email and password are required");
        }

        // Authenticate user.
        User user = authService.authenticate(
                request.getEmail(),
                request.getPassword()
        );

        // Reject invalid credentials.
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Invalid email or password");
        }

        // Generate JWT token.
        String token = authService.generateToken(user);

        // Return login response.
        LoginResponse response = new LoginResponse(
                token,
                new UserResponse(user)
        );

        return ResponseEntity.ok(response);
    }
}
