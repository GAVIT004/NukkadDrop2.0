
package nukkaddrop_backend.controller;

import jakarta.validation.Valid;
import nukkaddrop_backend.dto.DeliveryResponse;
import nukkaddrop_backend.dto.DeliveryStatusUpdateRequest;
import nukkaddrop_backend.entity.Delivery;
import nukkaddrop_backend.entity.Order;
import nukkaddrop_backend.entity.User;
import nukkaddrop_backend.repository.DeliveryRepository;
import nukkaddrop_backend.repository.UserRepository;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/deliveries")
public class DeliveryController {

    private final DeliveryRepository deliveryRepository;
    private final UserRepository userRepository;

    public DeliveryController(
            DeliveryRepository deliveryRepository,
            UserRepository userRepository) {

        this.deliveryRepository = deliveryRepository;
        this.userRepository = userRepository;
    }

    // GET AUTHENTICATED ACTIVE USER
    private User getAuthenticatedActiveUser(
            Authentication authentication) {

        if (authentication == null ||
                authentication.getName() == null ||
                authentication.getName().isBlank()) {
            return null;
        }

        User user = userRepository
                .findByEmail(authentication.getName())
                .orElse(null);

        if (user == null || !user.isActive()) {
            return null;
        }

        return user;
    }

    // CHECK DELIVERY ACCESS
    private boolean canAccessDelivery(
            Delivery delivery,
            User user) {

        if (delivery == null || user == null ||
                delivery.getOrder() == null) {
            return false;
        }

        Order order = delivery.getOrder();

        if (user.getRole() == User.Role.ADMIN) {
            return true;
        }

        if (user.getRole() == User.Role.BUSINESS_OWNER) {

            return order.getBusiness() != null &&
                    order.getBusiness().getOwner() != null &&
                    order.getBusiness().getOwner().getId() != null &&
                    order.getBusiness().getOwner().getId()
                            .equals(user.getId());
        }

        if (user.getRole() == User.Role.SHOPKEEPER) {

            return order.getShopkeeper() != null &&
                    order.getShopkeeper().getId() != null &&
                    order.getShopkeeper().getId()
                            .equals(user.getId());
        }

        if (user.getRole() == User.Role.DELIVERY_PARTNER) {

            return order.getDeliveryPartner() != null &&
                    order.getDeliveryPartner().getId() != null &&
                    order.getDeliveryPartner().getId()
                            .equals(user.getId());
        }

        return false;
    }

    // GET DELIVERY BY ID
    @Transactional(readOnly = true)
    @GetMapping("/{id}")
    public ResponseEntity<?> getDeliveryById(
            @PathVariable Long id,
            Authentication authentication) {

        User loggedInUser =
                getAuthenticatedActiveUser(authentication);

        if (loggedInUser == null) {
            return ResponseEntity.status(401)
                    .body("Unauthorized");
        }

        Delivery delivery = deliveryRepository
                .findById(id)
                .orElse(null);

        if (delivery == null) {
            return ResponseEntity.notFound().build();
        }

        if (!canAccessDelivery(delivery, loggedInUser)) {
            return ResponseEntity.status(403)
                    .body("Forbidden - you cannot access this delivery");
        }

        return ResponseEntity.ok(
                new DeliveryResponse(delivery)
        );
    }

    // GET DELIVERY BY ORDER ID
    @Transactional(readOnly = true)
    @GetMapping("/order/{orderId}")
    public ResponseEntity<?> getDeliveryByOrderId(
            @PathVariable Long orderId,
            Authentication authentication) {

        User loggedInUser =
                getAuthenticatedActiveUser(authentication);

        if (loggedInUser == null) {
            return ResponseEntity.status(401)
                    .body("Unauthorized");
        }

        Delivery delivery = deliveryRepository
                .findByOrderId(orderId)
                .orElse(null);

        if (delivery == null) {
            return ResponseEntity.notFound().build();
        }

        if (!canAccessDelivery(delivery, loggedInUser)) {
            return ResponseEntity.status(403)
                    .body("Forbidden - you cannot access this delivery");
        }

        return ResponseEntity.ok(
                new DeliveryResponse(delivery)
        );
    }

    // UPDATE DELIVERY STATUS
    @Transactional
    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateDeliveryStatus(
            @PathVariable Long id,
            @Valid @RequestBody DeliveryStatusUpdateRequest request,
            Authentication authentication) {

        User loggedInUser =
                getAuthenticatedActiveUser(authentication);

        if (loggedInUser == null) {
            return ResponseEntity.status(401)
                    .body("Unauthorized");
        }

        if (loggedInUser.getRole() != User.Role.DELIVERY_PARTNER) {
            return ResponseEntity.status(403)
                    .body("Forbidden - only DELIVERY_PARTNER can update delivery status");
        }

        // Lock delivery row to prevent concurrent status updates.
        Delivery delivery = deliveryRepository
                .findByIdForUpdate(id)
                .orElse(null);

        if (delivery == null) {
            return ResponseEntity.notFound().build();
        }

        if (!canAccessDelivery(delivery, loggedInUser)) {
            return ResponseEntity.status(403)
                    .body("Forbidden - this delivery is not assigned to you");
        }

        Delivery.DeliveryStatus status = request.getStatus();

        if (status == null) {
            return ResponseEntity.badRequest()
                    .body("Delivery status is required");
        }

        Delivery.DeliveryStatus currentStatus =
                delivery.getStatus();

        boolean validTransition =
                (currentStatus == Delivery.DeliveryStatus.ASSIGNED &&
                        status == Delivery.DeliveryStatus.PICKED_UP) ||
                        (currentStatus == Delivery.DeliveryStatus.PICKED_UP &&
                                status == Delivery.DeliveryStatus.IN_TRANSIT);

        if (!validTransition) {
            return ResponseEntity.badRequest()
                    .body("Invalid delivery status transition");
        }

        if (status == Delivery.DeliveryStatus.PICKED_UP) {
            delivery.setPickedUpAt(LocalDateTime.now());
        }

        delivery.setStatus(status);

        if (request.getRemarks() != null) {
            delivery.setRemarks(request.getRemarks());
        }

        Delivery savedDelivery =
                deliveryRepository.save(delivery);

        return ResponseEntity.ok(
                new DeliveryResponse(savedDelivery)
        );
    }
}
