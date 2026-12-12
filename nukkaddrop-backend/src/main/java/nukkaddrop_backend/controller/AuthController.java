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

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestBody LoginRequest request) {

        if (request.getEmail() == null ||
                request.getPassword() == null) {
            return ResponseEntity.badRequest()
                    .body("Email and password are required");
        }

        User user = authService.authenticate(
                request.getEmail(),
                request.getPassword()
        );

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Invalid email or password");
        }

        String token = authService.generateToken(user);

        return ResponseEntity.ok(
                new LoginResponse(token, new UserResponse(user))
        );
    }
}