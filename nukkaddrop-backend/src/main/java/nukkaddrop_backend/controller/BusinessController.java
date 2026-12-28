
package nukkaddrop_backend.controller;

import nukkaddrop_backend.entity.Business;
import nukkaddrop_backend.entity.User;
import nukkaddrop_backend.repository.BusinessRepository;
import nukkaddrop_backend.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/businesses")
public class BusinessController {

    private final BusinessRepository businessRepository;
    private final UserRepository userRepository;

    public BusinessController(
            BusinessRepository businessRepository,
            UserRepository userRepository) {

        this.businessRepository = businessRepository;
        this.userRepository = userRepository;
    }

    // Get all active businesses
    @GetMapping
    public List<Business> getAllBusinesses() {
        return businessRepository.findByActiveTrue();
    }

    // Create a new business
    @PostMapping
    public ResponseEntity<?> createBusiness(
            @RequestBody Business business,
            Authentication authentication) {

        String email = authentication.getName();

        User owner = userRepository
                .findByEmail(email)
                .orElse(null);

        if (owner == null) {
            return ResponseEntity.status(401)
                    .body("Unauthorized");
        }

        if (owner.getRole() != User.Role.BUSINESS_OWNER) {
            return ResponseEntity.status(403)
                    .body("Forbidden - only BUSINESS_OWNER can create businesses");
        }

        // Prevent client-controlled ID and shopkeeper associations
        business.setId(null);
        business.setOwner(owner);
        business.setShopkeepers(new ArrayList<>());
        business.setActive(true);

        Business savedBusiness =
                businessRepository.save(business);

        return ResponseEntity.ok(savedBusiness);
    }

    // Update an existing active business
    @PutMapping("/{id}")
    public ResponseEntity<?> updateBusiness(
            @PathVariable Long id,
            @RequestBody Business updatedBusiness,
            Authentication authentication) {

        String email = authentication.getName();

        User loggedInUser = userRepository
                .findByEmail(email)
                .orElse(null);

        if (loggedInUser == null) {
            return ResponseEntity.status(401)
                    .body("Unauthorized");
        }

        if (loggedInUser.getRole() != User.Role.BUSINESS_OWNER) {
            return ResponseEntity.status(403)
                    .body("Forbidden - only BUSINESS_OWNER can update businesses");
        }

        Business business = businessRepository
                .findById(id)
                .orElse(null);

        if (business == null) {
            return ResponseEntity.notFound().build();
        }

        if (business.getOwner() == null ||
                !business.getOwner().getId()
                        .equals(loggedInUser.getId())) {

            return ResponseEntity.status(403)
                    .body("Forbidden - you can only update your own businesses");
        }

        if (!business.isActive()) {
            return ResponseEntity.status(400)
                    .body("Cannot update an inactive business");
        }

        business.setBusinessName(
                updatedBusiness.getBusinessName()
        );

        business.setBusinessAddress(
                updatedBusiness.getBusinessAddress()
        );

        business.setBusinessPhone(
                updatedBusiness.getBusinessPhone()
        );

        business.setBusinessType(
                updatedBusiness.getBusinessType()
        );

        Business savedBusiness =
                businessRepository.save(business);

        return ResponseEntity.ok(savedBusiness);
    }

    // Deactivate a business instead of physically deleting it
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteBusiness(
            @PathVariable Long id,
            Authentication authentication) {

        String email = authentication.getName();

        User loggedInUser = userRepository
                .findByEmail(email)
                .orElse(null);

        if (loggedInUser == null) {
            return ResponseEntity.status(401)
                    .body("Unauthorized");
        }

        if (loggedInUser.getRole() != User.Role.BUSINESS_OWNER) {
            return ResponseEntity.status(403)
                    .body("Forbidden - only BUSINESS_OWNER can deactivate businesses");
        }

        Business business = businessRepository
                .findById(id)
                .orElse(null);

        if (business == null) {
            return ResponseEntity.notFound().build();
        }

        if (business.getOwner() == null ||
                !business.getOwner().getId()
                        .equals(loggedInUser.getId())) {

            return ResponseEntity.status(403)
                    .body("Forbidden - you can only deactivate your own businesses");
        }

        if (!business.isActive()) {
            return ResponseEntity.status(400)
                    .body("Business is already inactive");
        }

        business.setActive(false);
        businessRepository.save(business);

        return ResponseEntity.ok(
                "Business deactivated successfully"
        );
    }

    // Reactivate a previously deactivated business
    @PutMapping("/{id}/reactivate")
    public ResponseEntity<?> reactivateBusiness(
            @PathVariable Long id,
            Authentication authentication) {

        String email = authentication.getName();

        User loggedInUser = userRepository
                .findByEmail(email)
                .orElse(null);

        if (loggedInUser == null) {
            return ResponseEntity.status(401)
                    .body("Unauthorized");
        }

        if (loggedInUser.getRole() != User.Role.BUSINESS_OWNER) {
            return ResponseEntity.status(403)
                    .body("Forbidden - only BUSINESS_OWNER can reactivate businesses");
        }

        Business business = businessRepository
                .findById(id)
                .orElse(null);

        if (business == null) {
            return ResponseEntity.notFound().build();
        }

        if (business.getOwner() == null ||
                !business.getOwner().getId()
                        .equals(loggedInUser.getId())) {

            return ResponseEntity.status(403)
                    .body("Forbidden - you can only reactivate your own businesses");
        }

        if (business.isActive()) {
            return ResponseEntity.status(400)
                    .body("Business is already active");
        }

        business.setActive(true);
        businessRepository.save(business);

        return ResponseEntity.ok(
                "Business reactivated successfully"
        );
    }

    // Add a shopkeeper to an active business
    @Transactional
    @PostMapping("/{businessId}/shopkeepers/{shopkeeperId}")
    public ResponseEntity<?> addShopkeeper(
            @PathVariable Long businessId,
            @PathVariable Long shopkeeperId,
            Authentication authentication) {

        String email = authentication.getName();

        User loggedInUser = userRepository
                .findByEmail(email)
                .orElse(null);

        if (loggedInUser == null) {
            return ResponseEntity.status(401)
                    .body("Unauthorized");
        }

        if (loggedInUser.getRole() != User.Role.BUSINESS_OWNER) {
            return ResponseEntity.status(403)
                    .body("Forbidden - only BUSINESS_OWNER can add shopkeepers");
        }

        Business business = businessRepository
                .findById(businessId)
                .orElse(null);

        if (business == null) {
            return ResponseEntity.notFound().build();
        }

        if (business.getOwner() == null ||
                !business.getOwner().getId()
                        .equals(loggedInUser.getId())) {

            return ResponseEntity.status(403)
                    .body("Forbidden - you can only manage shopkeepers for your own businesses");
        }

        if (!business.isActive()) {
            return ResponseEntity.status(400)
                    .body("Cannot add shopkeepers to an inactive business");
        }

        User shopkeeper = userRepository
                .findById(shopkeeperId)
                .orElse(null);

        if (shopkeeper == null) {
            return ResponseEntity.notFound().build();
        }

        if (shopkeeper.getRole() != User.Role.SHOPKEEPER) {
            return ResponseEntity.status(400)
                    .body("Selected user is not a SHOPKEEPER");
        }

        if (business.getShopkeepers().contains(shopkeeper)) {
            return ResponseEntity.status(400)
                    .body("Shopkeeper is already associated with this business");
        }

        business.getShopkeepers().add(shopkeeper);

        Business savedBusiness =
                businessRepository.save(business);

        return ResponseEntity.ok(savedBusiness);
    }
}
