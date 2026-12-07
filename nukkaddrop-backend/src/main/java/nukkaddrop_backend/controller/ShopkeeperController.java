package nukkaddrop_backend.controller;

import nukkaddrop_backend.dto.OrderRequest;
import nukkaddrop_backend.entity.Business;
import nukkaddrop_backend.entity.Order;
import nukkaddrop_backend.entity.Product;
import nukkaddrop_backend.entity.User;
import nukkaddrop_backend.repository.ProductRepository;
import nukkaddrop_backend.repository.UserRepository;
import nukkaddrop_backend.service.OrderService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/shopkeeper")
public class ShopkeeperController {

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final OrderService orderService;

    public ShopkeeperController(
            UserRepository userRepository,
            ProductRepository productRepository,
            OrderService orderService) {

        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.orderService = orderService;
    }

    // GET MY BUSINESSES
    @GetMapping("/businesses")
    public ResponseEntity<?> getMyBusinesses(
            Authentication authentication) {

        String email = authentication.getName();

        User shopkeeper = userRepository
                .findByEmail(email)
                .orElse(null);

        if (shopkeeper == null) {
            return ResponseEntity.status(401)
                    .body("Unauthorized");
        }

        if (shopkeeper.getRole() != User.Role.SHOPKEEPER) {
            return ResponseEntity.status(403)
                    .body(
                            "Forbidden - only SHOPKEEPER can access this endpoint"
                    );
        }

        List<Business> businesses =
                shopkeeper.getBusinesses();

        return ResponseEntity.ok(businesses);
    }

    // GET PRODUCTS OF MY BUSINESS
    @GetMapping("/businesses/{businessId}/products")
    public ResponseEntity<?> getBusinessProducts(
            @PathVariable Long businessId,
            Authentication authentication) {

        String email = authentication.getName();

        User shopkeeper = userRepository
                .findByEmail(email)
                .orElse(null);

        if (shopkeeper == null) {
            return ResponseEntity.status(401)
                    .body("Unauthorized");
        }

        if (shopkeeper.getRole() != User.Role.SHOPKEEPER) {
            return ResponseEntity.status(403)
                    .body(
                            "Forbidden - only SHOPKEEPER can access business products"
                    );
        }

        boolean associatedWithBusiness =
                shopkeeper.getBusinesses()
                        .stream()
                        .anyMatch(
                                business ->
                                        business.getId()
                                                .equals(businessId)
                        );

        if (!associatedWithBusiness) {
            return ResponseEntity.status(403)
                    .body(
                            "Forbidden - you are not associated with this business"
                    );
        }

        List<Product> products =
                productRepository.findByBusinessId(businessId);

        return ResponseEntity.ok(products);
    }

    // CREATE ORDER
    @PostMapping("/orders")
    public ResponseEntity<?> createOrder(
            @RequestBody OrderRequest request,
            Authentication authentication) {

        String email = authentication.getName();

        User shopkeeper = userRepository
                .findByEmail(email)
                .orElse(null);

        if (shopkeeper == null) {
            return ResponseEntity.status(401)
                    .body("Unauthorized");
        }

        if (shopkeeper.getRole() != User.Role.SHOPKEEPER) {
            return ResponseEntity.status(403)
                    .body(
                            "Forbidden - only SHOPKEEPER can create orders"
                    );
        }

        Order order =
                orderService.createOrder(
                        request,
                        shopkeeper
                );

        if (order == null) {
            return ResponseEntity.status(400)
                    .body(
                            "Unable to create order - verify business, shopkeeper association, products, quantities and stock"
                    );
        }

        return ResponseEntity.ok(order);
    }
}