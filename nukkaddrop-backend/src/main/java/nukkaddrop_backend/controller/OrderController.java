
package nukkaddrop_backend.controller;

import jakarta.validation.Valid;
import nukkaddrop_backend.dto.OrderRequest;
import nukkaddrop_backend.dto.OrderResponse;
import nukkaddrop_backend.entity.Order;
import nukkaddrop_backend.entity.Product;
import nukkaddrop_backend.entity.User;
import nukkaddrop_backend.repository.OrderRepository;
import nukkaddrop_backend.repository.ProductRepository;
import nukkaddrop_backend.repository.UserRepository;
import nukkaddrop_backend.service.DeliveryService;
import nukkaddrop_backend.service.OrderService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderRepository orderRepository;
    private final OrderService orderService;
    private final DeliveryService deliveryService;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;

    public OrderController(
            OrderRepository orderRepository,
            OrderService orderService,
            DeliveryService deliveryService,
            UserRepository userRepository,
            ProductRepository productRepository) {

        this.orderRepository = orderRepository;
        this.orderService = orderService;
        this.deliveryService = deliveryService;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
    }

    // GET AUTHENTICATED ACTIVE USER
    private User getAuthenticatedActiveUser(Authentication authentication) {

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

    // CHECK BUSINESS OWNERSHIP
    private boolean ownsBusiness(Order order, User user) {

        if (order == null || user == null ||
                order.getBusiness() == null ||
                order.getBusiness().getOwner() == null ||
                order.getBusiness().getOwner().getId() == null ||
                user.getId() == null) {
            return false;
        }

        return order.getBusiness()
                .getOwner()
                .getId()
                .equals(user.getId());
    }

    // GET ALL ORDERS - ROLE BASED
    @Transactional(readOnly = true)
    @GetMapping
    public ResponseEntity<?> getAllOrders(Authentication authentication) {

        User loggedInUser = getAuthenticatedActiveUser(authentication);

        if (loggedInUser == null) {
            return ResponseEntity.status(401).body("Unauthorized");
        }

        if (loggedInUser.getRole() == null) {
            return ResponseEntity.status(403).body("Forbidden");
        }

        List<Order> orders;

        switch (loggedInUser.getRole()) {

            case ADMIN:
                orders = orderRepository.findAll();
                break;

            case BUSINESS_OWNER:
                orders = orderRepository.findByBusiness_Owner_Id(
                        loggedInUser.getId()
                );
                break;

            case SHOPKEEPER:
                orders = orderRepository.findByShopkeeperId(
                        loggedInUser.getId()
                );
                break;

            case DELIVERY_PARTNER:
                orders = orderRepository.findByDeliveryPartnerId(
                        loggedInUser.getId()
                );
                break;

            default:
                return ResponseEntity.status(403).body("Forbidden");
        }

        return ResponseEntity.ok(
                orders.stream()
                        .map(OrderResponse::new)
                        .toList()
        );
    }

    // GET ORDER BY ID
    @Transactional(readOnly = true)
    @GetMapping("/{id}")
    public ResponseEntity<?> getOrderById(
            @PathVariable Long id,
            Authentication authentication) {

        User loggedInUser = getAuthenticatedActiveUser(authentication);

        if (loggedInUser == null) {
            return ResponseEntity.status(401).body("Unauthorized");
        }

        Order order = orderRepository
                .findById(id)
                .orElse(null);

        if (order == null) {
            return ResponseEntity.notFound().build();
        }

        if (loggedInUser.getRole() == null) {
            return ResponseEntity.status(403).body("Forbidden");
        }

        if (loggedInUser.getRole() == User.Role.ADMIN) {
            return ResponseEntity.ok(new OrderResponse(order));
        }

        if (loggedInUser.getRole() == User.Role.BUSINESS_OWNER) {

            if (ownsBusiness(order, loggedInUser)) {
                return ResponseEntity.ok(new OrderResponse(order));
            }

            return ResponseEntity.status(403)
                    .body(
                            "Forbidden - you can only view orders belonging to your own business"
                    );
        }

        if (loggedInUser.getRole() == User.Role.SHOPKEEPER) {

            if (order.getShopkeeper() != null &&
                    order.getShopkeeper().getId() != null &&
                    order.getShopkeeper().getId()
                            .equals(loggedInUser.getId())) {

                return ResponseEntity.ok(new OrderResponse(order));
            }

            return ResponseEntity.status(403)
                    .body(
                            "Forbidden - you can only view your own orders"
                    );
        }

        if (loggedInUser.getRole() == User.Role.DELIVERY_PARTNER) {

            if (order.getDeliveryPartner() != null &&
                    order.getDeliveryPartner().getId() != null &&
                    order.getDeliveryPartner().getId()
                            .equals(loggedInUser.getId())) {

                return ResponseEntity.ok(new OrderResponse(order));
            }

            return ResponseEntity.status(403)
                    .body(
                            "Forbidden - you can only view orders assigned to you"
                    );
        }

        return ResponseEntity.status(403).body("Forbidden");
    }

    // CREATE ORDER
    @Transactional
    @PostMapping
    public ResponseEntity<?> createOrder(
            @Valid @RequestBody OrderRequest request,
            Authentication authentication) {

        User shopkeeper = getAuthenticatedActiveUser(authentication);

        if (shopkeeper == null) {
            return ResponseEntity.status(401).body("Unauthorized");
        }

        if (shopkeeper.getRole() != User.Role.SHOPKEEPER) {
            return ResponseEntity.status(403)
                    .body(
                            "Forbidden - only SHOPKEEPER can create orders"
                    );
        }

        Order order = orderService.createOrder(
                request,
                shopkeeper
        );

        if (order == null) {
            return ResponseEntity.status(400)
                    .body(
                            "Unable to create order - verify business, shopkeeper association, products, quantities and stock"
                    );
        }

        return ResponseEntity.ok(new OrderResponse(order));
    }

    // UPDATE ORDER STATUS
    @Transactional
    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateOrderStatus(
            @PathVariable Long id,
            @RequestParam Order.OrderStatus status,
            Authentication authentication) {

        User loggedInUser = getAuthenticatedActiveUser(authentication);

        if (loggedInUser == null) {
            return ResponseEntity.status(401).body("Unauthorized");
        }

        if (loggedInUser.getRole() != User.Role.BUSINESS_OWNER) {
            return ResponseEntity.status(403)
                    .body(
                            "Forbidden - only BUSINESS_OWNER can update order status"
                    );
        }

        // Lock order row to prevent concurrent status updates.
        Order order = orderRepository
                .findByIdForUpdate(id)
                .orElse(null);

        if (order == null) {
            return ResponseEntity.notFound().build();
        }

        if (order.getBusiness() == null) {
            return ResponseEntity.badRequest()
                    .body("Order is not associated with a business");
        }

        if (order.getBusiness().getOwner() == null) {
            return ResponseEntity.badRequest()
                    .body("Business does not have an owner");
        }

        if (!ownsBusiness(order, loggedInUser)) {
            return ResponseEntity.status(403)
                    .body(
                            "Forbidden - you can only update orders belonging to your own business"
                    );
        }

        if (status == null) {
            return ResponseEntity.badRequest()
                    .body("Order status is required");
        }

        Order.OrderStatus currentStatus = order.getStatus();

        boolean validTransition = false;

        if (currentStatus == Order.OrderStatus.PENDING) {

            if (status == Order.OrderStatus.ACCEPTED ||
                    status == Order.OrderStatus.CANCELLED) {

                validTransition = true;
            }

        } else if (currentStatus == Order.OrderStatus.ACCEPTED) {

            if (status == Order.OrderStatus.PREPARING ||
                    status == Order.OrderStatus.CANCELLED) {

                validTransition = true;
            }

        } else if (currentStatus == Order.OrderStatus.PREPARING) {

            if (status == Order.OrderStatus.READY_FOR_DELIVERY) {
                validTransition = true;
            }
        }

        if (!validTransition) {
            return ResponseEntity.badRequest()
                    .body("Invalid order status transition");
        }

        // RESTORE STOCK WHEN ORDER IS CANCELLED
        if (status == Order.OrderStatus.CANCELLED) {

            if (order.getItems() == null ||
                    order.getItems().isEmpty()) {

                return ResponseEntity.badRequest()
                        .body("Unable to cancel order because it has no valid order items");
            }

            // Collect quantities by product ID in sorted order.
            Map<Long, Long> quantitiesToRestore = new TreeMap<>();

            for (var item : order.getItems()) {

                if (item == null ||
                        item.getProduct() == null ||
                        item.getProduct().getId() == null ||
                        item.getQuantity() == null ||
                        item.getQuantity() <= 0) {

                    return ResponseEntity.badRequest()
                            .body("Unable to cancel order due to invalid order items");
                }

                Long productId = item.getProduct().getId();

                long previousQuantity =
                        quantitiesToRestore.getOrDefault(productId, 0L);

                long itemQuantity = item.getQuantity().longValue();

                if (previousQuantity > Long.MAX_VALUE - itemQuantity) {
                    return ResponseEntity.badRequest()
                            .body("Order quantity exceeds the allowed limit");
                }

                quantitiesToRestore.put(
                        productId,
                        previousQuantity + itemQuantity
                );
            }

            // Lock and validate every product before changing stock.
            Map<Long, Product> lockedProducts = new TreeMap<>();

            for (var entry : quantitiesToRestore.entrySet()) {

                Product product = productRepository
                        .findByIdForUpdate(entry.getKey())
                        .orElse(null);

                if (product == null ||
                        product.getProductStock() == null ||
                        product.getProductStock() < 0) {

                    return ResponseEntity.badRequest()
                            .body("Unable to restore stock for a missing or invalid product");
                }

                long restoredStock =
                        product.getProductStock().longValue() +
                                entry.getValue();

                if (restoredStock > Integer.MAX_VALUE) {
                    return ResponseEntity.badRequest()
                            .body("Stock restoration would exceed the maximum allowed stock");
                }

                lockedProducts.put(entry.getKey(), product);
            }

            // All products are validated and locked.
            // Restore stock only after all validations succeed.
            for (var entry : quantitiesToRestore.entrySet()) {

                Product product = lockedProducts.get(entry.getKey());

                int restoredStock = (int) (
                        product.getProductStock().longValue() +
                                entry.getValue()
                );

                product.setProductStock(restoredStock);

                productRepository.save(product);
            }
        }

        order.setStatus(status);

        Order savedOrder = orderRepository.save(order);

        return ResponseEntity.ok(
                new OrderResponse(savedOrder)
        );
    }

    // ASSIGN DELIVERY PARTNER
    @Transactional
    @PutMapping("/{orderId}/delivery-partner/{deliveryPartnerId}")
    public ResponseEntity<?> assignDeliveryPartner(
            @PathVariable Long orderId,
            @PathVariable Long deliveryPartnerId,
            Authentication authentication) {

        User loggedInUser = getAuthenticatedActiveUser(authentication);

        if (loggedInUser == null) {
            return ResponseEntity.status(401).body("Unauthorized");
        }

        if (loggedInUser.getRole() != User.Role.BUSINESS_OWNER) {
            return ResponseEntity.status(403)
                    .body(
                            "Forbidden - only BUSINESS_OWNER can assign delivery partners"
                    );
        }

        // Lock order before changing delivery assignment.
        Order order = orderRepository
                .findByIdForUpdate(orderId)
                .orElse(null);

        if (order == null) {
            return ResponseEntity.notFound().build();
        }

        if (order.getBusiness() == null) {
            return ResponseEntity.badRequest()
                    .body("Order is not associated with a business");
        }

        if (order.getBusiness().getOwner() == null) {
            return ResponseEntity.badRequest()
                    .body("Business does not have an owner");
        }

        if (!ownsBusiness(order, loggedInUser)) {
            return ResponseEntity.status(403)
                    .body(
                            "Forbidden - you can only assign delivery partners to orders belonging to your own business"
                    );
        }

        if (order.getStatus() != Order.OrderStatus.READY_FOR_DELIVERY) {
            return ResponseEntity.badRequest()
                    .body(
                            "Order must be READY_FOR_DELIVERY before assigning a delivery partner"
                    );
        }

        User deliveryPartner = userRepository
                .findByIdAndActiveTrue(deliveryPartnerId)
                .orElse(null);

        if (deliveryPartner == null) {
            return ResponseEntity.notFound().build();
        }

        if (deliveryPartner.getRole() != User.Role.DELIVERY_PARTNER) {
            return ResponseEntity.badRequest()
                    .body("Selected user is not a DELIVERY_PARTNER");
        }

        order.setDeliveryPartner(deliveryPartner);
        order.setStatus(Order.OrderStatus.OUT_FOR_DELIVERY);

        Order savedOrder = orderRepository.save(order);

        // Automatically create/update the corresponding Delivery record.
        deliveryService.assignDelivery(savedOrder);

        return ResponseEntity.ok(
                new OrderResponse(savedOrder)
        );
    }


    // MARK ORDER DELIVERED
    @Transactional
    @PutMapping("/{orderId}/delivered/{deliveryPartnerId}")
    public ResponseEntity<?> markOrderDelivered(
            @PathVariable Long orderId,
            @PathVariable Long deliveryPartnerId,
            Authentication authentication) {

        User loggedInUser = getAuthenticatedActiveUser(authentication);

        if (loggedInUser == null) {
            return ResponseEntity.status(401).body("Unauthorized");
        }

        if (loggedInUser.getRole() != User.Role.DELIVERY_PARTNER) {
            return ResponseEntity.status(403)
                    .body(
                            "Forbidden - only DELIVERY_PARTNER can mark orders delivered"
                    );
        }

        // Lock order before changing delivery status.
        Order order = orderRepository
                .findByIdForUpdate(orderId)
                .orElse(null);

        if (order == null) {
            return ResponseEntity.notFound().build();
        }

        if (order.getStatus() != Order.OrderStatus.OUT_FOR_DELIVERY) {
            return ResponseEntity.badRequest()
                    .body(
                            "Order must be OUT_FOR_DELIVERY before marking it delivered"
                    );
        }

        if (loggedInUser.getId() == null ||
                !loggedInUser.getId().equals(deliveryPartnerId)) {

            return ResponseEntity.status(403)
                    .body(
                            "Forbidden - you can only mark orders delivered for yourself"
                    );
        }

        if (order.getDeliveryPartner() == null ||
                order.getDeliveryPartner().getId() == null ||
                !order.getDeliveryPartner().getId()
                        .equals(loggedInUser.getId())) {

            return ResponseEntity.status(403)
                    .body(
                            "Forbidden - this order is assigned to a different delivery partner"
                    );
        }

        // Delivery must be IN_TRANSIT before order completion.
        if (order.getDelivery() == null) {
            return ResponseEntity.badRequest()
                    .body("Delivery record not found for this order");
        }

        if (order.getDelivery().getStatus() !=
                nukkaddrop_backend.entity.Delivery.DeliveryStatus.IN_TRANSIT) {

            return ResponseEntity.badRequest()
                    .body(
                            "Delivery must be IN_TRANSIT before marking the order delivered"
                    );
        }

        // Update both records in the same transaction.
        deliveryService.markDelivered(order);

        order.setStatus(Order.OrderStatus.DELIVERED);

        Order savedOrder = orderRepository.save(order);

        return ResponseEntity.ok(
                new OrderResponse(savedOrder)
        );
    }


    // DELETE ORDER
    @Transactional(readOnly = true)
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteOrder(
            @PathVariable Long id,
            Authentication authentication) {

        User loggedInUser = getAuthenticatedActiveUser(authentication);

        if (loggedInUser == null) {
            return ResponseEntity.status(401).body("Unauthorized");
        }

        if (loggedInUser.getRole() != User.Role.BUSINESS_OWNER) {
            return ResponseEntity.status(403)
                    .body(
                            "Forbidden - only BUSINESS_OWNER can manage business orders"
                    );
        }

        Order order = orderRepository
                .findById(id)
                .orElse(null);

        if (order == null) {
            return ResponseEntity.notFound().build();
        }

        if (order.getBusiness() == null ||
                order.getBusiness().getOwner() == null) {

            return ResponseEntity.badRequest()
                    .body(
                            "Order is not associated with a valid business owner"
                    );
        }

        if (!ownsBusiness(order, loggedInUser)) {
            return ResponseEntity.status(403)
                    .body(
                            "Forbidden - you can only manage orders belonging to your own business"
                    );
        }

        // Orders must not be physically deleted.
        return ResponseEntity.status(400)
                .body(
                        "Orders cannot be deleted. Use the allowed cancellation workflow instead."
                );
    }
}
