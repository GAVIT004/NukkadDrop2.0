
package nukkaddrop_backend.controller;

import nukkaddrop_backend.dto.AdminDashboardResponse;
import nukkaddrop_backend.entity.Order;
import nukkaddrop_backend.repository.BusinessRepository;
import nukkaddrop_backend.repository.OrderRepository;
import nukkaddrop_backend.repository.ProductRepository;
import nukkaddrop_backend.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminDashboardController {

    private final UserRepository userRepository;
    private final BusinessRepository businessRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;

    public AdminDashboardController(
            UserRepository userRepository,
            BusinessRepository businessRepository,
            ProductRepository productRepository,
            OrderRepository orderRepository) {

        this.userRepository = userRepository;
        this.businessRepository = businessRepository;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<?> getDashboard(
            Authentication authentication) {

        boolean isAdmin = authentication != null &&
                authentication.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                authority.getAuthority()
                                        .equals("ROLE_ADMIN"));

        if (!isAdmin) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("Only Admin can access the dashboard");
        }

        long totalUsers = userRepository.count();
        long activeUsers = userRepository.countByActiveTrue();

        long totalBusinesses = businessRepository.count();
        long activeBusinesses =
                businessRepository.countByActiveTrue();

        long totalProducts = productRepository.count();
        long activeProducts =
                productRepository.countByActiveTrue();

        long totalOrders = orderRepository.count();

        Map<String, Long> orderStatusCounts =
                new LinkedHashMap<>();

        for (Order.OrderStatus status : Order.OrderStatus.values()) {

            orderStatusCounts.put(
                    status.name(),
                    orderRepository.countByStatus(status)
            );
        }

        AdminDashboardResponse response =
                new AdminDashboardResponse(
                        totalUsers,
                        activeUsers,
                        totalBusinesses,
                        activeBusinesses,
                        totalProducts,
                        activeProducts,
                        totalOrders,
                        orderStatusCounts
                );

        return ResponseEntity.ok(response);
    }
}
