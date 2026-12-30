
package nukkaddrop_backend.controller;

import nukkaddrop_backend.dto.BusinessResponse;
import nukkaddrop_backend.entity.Business;
import nukkaddrop_backend.entity.User;
import nukkaddrop_backend.repository.BusinessRepository;
import nukkaddrop_backend.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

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

    // GET ALL ACTIVE BUSINESSES
    @GetMapping
    public List<BusinessResponse> getAllBusinesses() {

        return businessRepository.findByActiveTrue()
                .stream()
                .map(BusinessResponse::new)
                .toList();
    }

    // CREATE A NEW BUSINESS
    @PostMapping
    public ResponseEntity<?> createBusiness(
            @RequestBody Business business,
            Authentication authentication) {

        User owner = getAuthenticatedUser(authentication);

        if (owner == null) {
            return ResponseEntity.status(401).body("Unauthorized");
        }

        if (owner.getRole() != User.Role.BUSINESS_OWNER) {
            return ResponseEntity.status(403)
                    .body("Forbidden - only BUSINESS_OWNER can create businesses");
        }

        if (business == null ||
                business.getBusinessName() == null ||
                business.getBusinessName().isBlank() ||
                business.getBusinessName().length() > 150) {

            return ResponseEntity.badRequest()
                    .body("Business name is required and cannot exceed 150 characters");
        }

        if (business.getBusinessPhone() != null &&
                business.getBusinessPhone().length() > 20) {

            return ResponseEntity.badRequest()
                    .body("Business phone cannot exceed 20 characters");
        }

        if (business.getBusinessAddress() != null &&
                business.getBusinessAddress().length() > 500) {

            return ResponseEntity.badRequest()
                    .body("Business address cannot exceed 500 characters");
        }

        if (business.getBusinessType() != null &&
                business.getBusinessType().length() > 100) {

            return ResponseEntity.badRequest()
                    .body("Business type cannot exceed 100 characters");
        }

        // Prevent client-controlled ID and relationships
        business.setId(null);
        business.setOwner(owner);
        business.setShopkeepers(List.of());
        business.setActive(true);

        Business savedBusiness = businessRepository.save(business);

        return ResponseEntity.ok(new BusinessResponse(savedBusiness));
    }

    // UPDATE AN EXISTING ACTIVE BUSINESS
    @PutMapping("/{id}")
    public ResponseEntity<?> updateBusiness(
            @PathVariable Long id,
            @RequestBody Business updatedBusiness,
            Authentication authentication) {

        User loggedInUser = getAuthenticatedUser(authentication);

        if (loggedInUser == null) {
            return ResponseEntity.status(401).body("Unauthorized");
        }

        if (loggedInUser.getRole() != User.Role.BUSINESS_OWNER) {
            return ResponseEntity.status(403)
                    .body("Forbidden - only BUSINESS_OWNER can update businesses");
        }

        if (updatedBusiness == null ||
                updatedBusiness.getBusinessName() == null ||
                updatedBusiness.getBusinessName().isBlank() ||
                updatedBusiness.getBusinessName().length() > 150) {

            return ResponseEntity.badRequest()
                    .body("Business name is required and cannot exceed 150 characters");
        }

        if (updatedBusiness.getBusinessPhone() != null &&
                updatedBusiness.getBusinessPhone().length() > 20) {

            return ResponseEntity.badRequest()
                    .body("Business phone cannot exceed 20 characters");
        }

        if (updatedBusiness.getBusinessAddress() != null &&
                updatedBusiness.getBusinessAddress().length() > 500) {

            return ResponseEntity.badRequest()
                    .body("Business address cannot exceed 500 characters");
        }

        if (updatedBusiness.getBusinessType() != null &&
                updatedBusiness.getBusinessType().length() > 100) {

            return ResponseEntity.badRequest()
                    .body("Business type cannot exceed 100 characters");
        }

        Business business = businessRepository.findById(id)
                .orElse(null);

        if (business == null) {
            return ResponseEntity.notFound().build();
        }

        if (!ownsBusiness(business, loggedInUser)) {
            return ResponseEntity.status(403)
                    .body("Forbidden - you can only update your own businesses");
        }

        if (!business.isActive()) {
            return ResponseEntity.badRequest()
                    .body("Cannot update an inactive business");
        }

        business.setBusinessName(updatedBusiness.getBusinessName());
        business.setBusinessAddress(updatedBusiness.getBusinessAddress());
        business.setBusinessPhone(updatedBusiness.getBusinessPhone());
        business.setBusinessType(updatedBusiness.getBusinessType());

        Business savedBusiness = businessRepository.save(business);

        return ResponseEntity.ok(new BusinessResponse(savedBusiness));
    }

    // DEACTIVATE BUSINESS (SOFT DELETE)
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteBusiness(
            @PathVariable Long id,
            Authentication authentication) {

        User loggedInUser = getAuthenticatedUser(authentication);

        if (loggedInUser == null) {
            return ResponseEntity.status(401).body("Unauthorized");
        }

        if (loggedInUser.getRole() != User.Role.BUSINESS_OWNER) {
            return ResponseEntity.status(403)
                    .body("Forbidden - only BUSINESS_OWNER can deactivate businesses");
        }

        Business business = businessRepository.findById(id)
                .orElse(null);

        if (business == null) {
            return ResponseEntity.notFound().build();
        }

        if (!ownsBusiness(business, loggedInUser)) {
            return ResponseEntity.status(403)
                    .body("Forbidden - you can only deactivate your own businesses");
        }

        if (!business.isActive()) {
            return ResponseEntity.badRequest()
                    .body("Business is already inactive");
        }

        business.setActive(false);
        businessRepository.save(business);

        return ResponseEntity.ok("Business deactivated successfully");
    }

    // REACTIVATE BUSINESS
    @PutMapping("/{id}/reactivate")
    public ResponseEntity<?> reactivateBusiness(
            @PathVariable Long id,
            Authentication authentication) {

        User loggedInUser = getAuthenticatedUser(authentication);

        if (loggedInUser == null) {
            return ResponseEntity.status(401).body("Unauthorized");
        }

        if (loggedInUser.getRole() != User.Role.BUSINESS_OWNER) {
            return ResponseEntity.status(403)
                    .body("Forbidden - only BUSINESS_OWNER can reactivate businesses");
        }

        Business business = businessRepository.findById(id)
                .orElse(null);

        if (business == null) {
            return ResponseEntity.notFound().build();
        }

        if (!ownsBusiness(business, loggedInUser)) {
            return ResponseEntity.status(403)
                    .body("Forbidden - you can only reactivate your own businesses");
        }

        if (business.isActive()) {
            return ResponseEntity.badRequest()
                    .body("Business is already active");
        }

        business.setActive(true);
        businessRepository.save(business);

        return ResponseEntity.ok("Business reactivated successfully");
    }

    // ADD SHOPKEEPER TO BUSINESS
    @Transactional
    @PostMapping("/{businessId}/shopkeepers/{shopkeeperId}")
    public ResponseEntity<?> addShopkeeper(
            @PathVariable Long businessId,
            @PathVariable Long shopkeeperId,
            Authentication authentication) {

        User loggedInUser = getAuthenticatedUser(authentication);

        if (loggedInUser == null) {
            return ResponseEntity.status(401).body("Unauthorized");
        }

        if (loggedInUser.getRole() != User.Role.BUSINESS_OWNER) {
            return ResponseEntity.status(403)
                    .body("Forbidden - only BUSINESS_OWNER can add shopkeepers");
        }

        Business business = businessRepository.findById(businessId)
                .orElse(null);

        if (business == null) {
            return ResponseEntity.notFound().build();
        }

        if (!ownsBusiness(business, loggedInUser)) {
            return ResponseEntity.status(403)
                    .body("Forbidden - you can only manage shopkeepers for your own businesses");
        }

        if (!business.isActive()) {
            return ResponseEntity.badRequest()
                    .body("Cannot add shopkeepers to an inactive business");
        }

        User shopkeeper = userRepository.findByIdAndActiveTrue(shopkeeperId)
                .orElse(null);

        if (shopkeeper == null) {
            return ResponseEntity.notFound().build();
        }

        if (shopkeeper.getRole() != User.Role.SHOPKEEPER) {
            return ResponseEntity.badRequest()
                    .body("Selected user is not a SHOPKEEPER");
        }

        boolean alreadyAssociated = business.getShopkeepers()
                .stream()
                .anyMatch(existingShopkeeper ->
                        existingShopkeeper.getId() != null &&
                                existingShopkeeper.getId().equals(shopkeeperId));

        if (alreadyAssociated) {
            return ResponseEntity.badRequest()
                    .body("Shopkeeper is already associated with this business");
        }

        business.getShopkeepers().add(shopkeeper);

        Business savedBusiness = businessRepository.save(business);

        return ResponseEntity.ok(new BusinessResponse(savedBusiness));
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
}
