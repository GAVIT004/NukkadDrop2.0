
package nukkaddrop_backend.controller;

import jakarta.validation.Valid;
import nukkaddrop_backend.dto.ProductRequest;
import nukkaddrop_backend.dto.ProductResponse;
import nukkaddrop_backend.entity.Business;
import nukkaddrop_backend.entity.Product;
import nukkaddrop_backend.entity.User;
import nukkaddrop_backend.repository.BusinessRepository;
import nukkaddrop_backend.repository.ProductRepository;
import nukkaddrop_backend.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductRepository productRepository;
    private final BusinessRepository businessRepository;
    private final UserRepository userRepository;

    public ProductController(
            ProductRepository productRepository,
            BusinessRepository businessRepository,
            UserRepository userRepository) {

        this.productRepository = productRepository;
        this.businessRepository = businessRepository;
        this.userRepository = userRepository;
    }

    // GET ALL ACTIVE PRODUCTS FROM ACTIVE BUSINESSES
    @GetMapping
    public List<ProductResponse> getAllProducts() {

        return productRepository
                .findByActiveTrueAndBusiness_ActiveTrue()
                .stream()
                .map(ProductResponse::new)
                .toList();
    }

    // GET ACTIVE PRODUCT BY ID
    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> getProductById(
            @PathVariable Long id) {

        return productRepository.findById(id)
                .filter(Product::isActive)
                .filter(product ->
                        product.getBusiness() != null &&
                                product.getBusiness().isActive())
                .map(ProductResponse::new)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // CREATE PRODUCT
    @PostMapping
    public ResponseEntity<?> createProduct(
            @RequestParam Long businessId,
            @Valid @RequestBody ProductRequest request,
            Authentication authentication) {

        User loggedInUser = getAuthenticatedUser(authentication);

        if (loggedInUser == null) {
            return ResponseEntity.status(401).body("Unauthorized");
        }

        if (loggedInUser.getRole() != User.Role.BUSINESS_OWNER) {
            return ResponseEntity.status(403)
                    .body("Forbidden - only BUSINESS_OWNER can create products");
        }

        if (!isValidPrice(request.getProductPrice())) {
            return ResponseEntity.badRequest()
                    .body("Product price must be a finite number greater than zero");
        }

        Business business = businessRepository.findById(businessId)
                .orElse(null);

        if (business == null) {
            return ResponseEntity.notFound().build();
        }

        if (!ownsBusiness(business, loggedInUser)) {
            return ResponseEntity.status(403)
                    .body("Forbidden - you can only create products for your own businesses");
        }

        if (!business.isActive()) {
            return ResponseEntity.badRequest()
                    .body("Cannot create products for an inactive business");
        }

        Product product = new Product();

        product.setProductName(request.getProductName());
        product.setProductDescription(request.getProductDescription());
        product.setProductPrice(request.getProductPrice());
        product.setProductStock(request.getProductStock());
        product.setProductCategory(request.getProductCategory());
        product.setBusiness(business);
        product.setActive(true);

        Product savedProduct = productRepository.save(product);

        return ResponseEntity.ok(new ProductResponse(savedProduct));
    }

    // UPDATE PRODUCT
    @PutMapping("/{id}")
    public ResponseEntity<?> updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody ProductRequest request,
            Authentication authentication) {

        User loggedInUser = getAuthenticatedUser(authentication);

        if (loggedInUser == null) {
            return ResponseEntity.status(401).body("Unauthorized");
        }

        if (loggedInUser.getRole() != User.Role.BUSINESS_OWNER) {
            return ResponseEntity.status(403)
                    .body("Forbidden - only BUSINESS_OWNER can update products");
        }

        if (!isValidPrice(request.getProductPrice())) {
            return ResponseEntity.badRequest()
                    .body("Product price must be a finite number greater than zero");
        }

        Product product = productRepository.findById(id)
                .orElse(null);

        if (product == null) {
            return ResponseEntity.notFound().build();
        }

        Business business = product.getBusiness();

        if (!ownsBusiness(business, loggedInUser)) {
            return ResponseEntity.status(403)
                    .body("Forbidden - you can only update products from your own businesses");
        }

        if (!business.isActive()) {
            return ResponseEntity.badRequest()
                    .body("Cannot update products of an inactive business");
        }

        if (!product.isActive()) {
            return ResponseEntity.badRequest()
                    .body("Cannot update an inactive product");
        }

        product.setProductName(request.getProductName());
        product.setProductDescription(request.getProductDescription());
        product.setProductPrice(request.getProductPrice());
        product.setProductStock(request.getProductStock());
        product.setProductCategory(request.getProductCategory());

        Product savedProduct = productRepository.save(product);

        return ResponseEntity.ok(new ProductResponse(savedProduct));
    }

    // REACTIVATE PRODUCT
    @PutMapping("/{id}/reactivate")
    public ResponseEntity<?> reactivateProduct(
            @PathVariable Long id,
            Authentication authentication) {

        User loggedInUser = getAuthenticatedUser(authentication);

        if (loggedInUser == null) {
            return ResponseEntity.status(401).body("Unauthorized");
        }

        if (loggedInUser.getRole() != User.Role.BUSINESS_OWNER) {
            return ResponseEntity.status(403)
                    .body("Forbidden - only BUSINESS_OWNER can reactivate products");
        }

        Product product = productRepository.findById(id)
                .orElse(null);

        if (product == null) {
            return ResponseEntity.notFound().build();
        }

        Business business = product.getBusiness();

        if (!ownsBusiness(business, loggedInUser)) {
            return ResponseEntity.status(403)
                    .body("Forbidden - you can only reactivate products from your own businesses");
        }

        if (!business.isActive()) {
            return ResponseEntity.badRequest()
                    .body("Cannot reactivate a product belonging to an inactive business");
        }

        if (product.isActive()) {
            return ResponseEntity.ok("Product is already active");
        }

        product.setActive(true);

        Product savedProduct = productRepository.save(product);

        return ResponseEntity.ok(new ProductResponse(savedProduct));
    }

    // SOFT DELETE PRODUCT
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteProduct(
            @PathVariable Long id,
            Authentication authentication) {

        User loggedInUser = getAuthenticatedUser(authentication);

        if (loggedInUser == null) {
            return ResponseEntity.status(401).body("Unauthorized");
        }

        if (loggedInUser.getRole() != User.Role.BUSINESS_OWNER) {
            return ResponseEntity.status(403)
                    .body("Forbidden - only BUSINESS_OWNER can delete products");
        }

        Product product = productRepository.findById(id)
                .orElse(null);

        if (product == null) {
            return ResponseEntity.notFound().build();
        }

        if (!ownsBusiness(product.getBusiness(), loggedInUser)) {
            return ResponseEntity.status(403)
                    .body("Forbidden - you can only delete products from your own businesses");
        }

        if (!product.isActive()) {
            return ResponseEntity.ok("Product is already inactive");
        }

        product.setActive(false);
        productRepository.save(product);

        return ResponseEntity.ok("Product deactivated successfully");
    }

    // GET AUTHENTICATED ACTIVE USER
    private User getAuthenticatedUser(Authentication authentication) {

        if (authentication == null ||
                authentication.getName() == null) {
            return null;
        }

        return userRepository.findByEmail(authentication.getName())
                .filter(User::isActive)
                .orElse(null);
    }

    // CHECK BUSINESS OWNERSHIP
    private boolean ownsBusiness(Business business, User user) {

        return business != null &&
                business.getOwner() != null &&
                business.getOwner().getId() != null &&
                user.getId() != null &&
                business.getOwner().getId().equals(user.getId());
    }

    // VALIDATE PRODUCT PRICE
    private boolean isValidPrice(Double price) {

        return price != null &&
                Double.isFinite(price) &&
                price > 0;
    }
}
