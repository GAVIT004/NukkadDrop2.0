
package nukkaddrop_backend.controller;

import nukkaddrop_backend.dto.OrderRequest;
import nukkaddrop_backend.dto.OrderResponse;
import nukkaddrop_backend.dto.ProductResponse;
import nukkaddrop_backend.entity.Business;
import nukkaddrop_backend.entity.Order;
import nukkaddrop_backend.entity.Product;
import nukkaddrop_backend.entity.User;
import nukkaddrop_backend.repository.ProductRepository;
import nukkaddrop_backend.repository.UserRepository;
import nukkaddrop_backend.service.OrderService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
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

    // GET MY ACTIVE BUSINESSES
    @Transactional(readOnly = true)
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
                    .body("Forbidden - only SHOPKEEPER can access this endpoint");
        }

        List<Business> businesses = shopkeeper.getBusinesses()
                .stream()
                .filter(Business::isActive)
                .toList();

        return ResponseEntity.ok(businesses);
    }

    // GET ACTIVE PRODUCTS OF MY ACTIVE BUSINESS
    @Transactional(readOnly = true)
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
                    .body("Forbidden - only SHOPKEEPER can access business products");
        }

        Business business = shopkeeper.getBusinesses()
                .stream()
                .filter(item -> item.getId().equals(businessId))
                .findFirst()
                .orElse(null);

        if (business == null) {
            return ResponseEntity.status(403)
                    .body("Forbidden - you are not associated with this business");
        }

        if (!business.isActive()) {
            return ResponseEntity.badRequest()
                    .body("This business is currently inactive");
        }

        List<Product> products =
                productRepository.findByBusinessIdAndActiveTrue(businessId);

        List<ProductResponse> response = products.stream()
                .map(ProductResponse::new)
                .toList();

        return ResponseEntity.ok(response);
    }

    // CREATE ORDER
    @Transactional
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
                    .body("Forbidden - only SHOPKEEPER can create orders");
        }

        Order order = orderService.createOrder(
                request,
                shopkeeper
        );

        if (order == null) {
            return ResponseEntity.badRequest()
                    .body("Unable to create order - verify business, shopkeeper association, products, quantities and stock");
        }

        return ResponseEntity.ok(new OrderResponse(order));
    }
}
