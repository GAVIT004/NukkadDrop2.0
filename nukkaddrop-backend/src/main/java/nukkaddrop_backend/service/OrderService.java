
package nukkaddrop_backend.service;

import jakarta.transaction.Transactional;
import nukkaddrop_backend.dto.OrderItemRequest;
import nukkaddrop_backend.dto.OrderRequest;
import nukkaddrop_backend.entity.Business;
import nukkaddrop_backend.entity.Order;
import nukkaddrop_backend.entity.OrderItem;
import nukkaddrop_backend.entity.Product;
import nukkaddrop_backend.entity.User;
import nukkaddrop_backend.repository.BusinessRepository;
import nukkaddrop_backend.repository.OrderRepository;
import nukkaddrop_backend.repository.ProductRepository;
import nukkaddrop_backend.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final BusinessRepository businessRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;

    public OrderService(
            OrderRepository orderRepository,
            BusinessRepository businessRepository,
            UserRepository userRepository,
            ProductRepository productRepository) {

        this.orderRepository = orderRepository;
        this.businessRepository = businessRepository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
    }

    @Transactional
    public Order createOrder(
            OrderRequest request,
            User shopkeeper) {

        // 1. Validate request and shopkeeper.
        if (request == null || shopkeeper == null) {
            return null;
        }

        if (shopkeeper.getRole() != User.Role.SHOPKEEPER) {
            return null;
        }

        if (request.getBusinessId() == null) {
            return null;
        }

        // 2. Find business.
        Business business = businessRepository
                .findById(request.getBusinessId())
                .orElse(null);

        if (business == null) {
            return null;
        }

        // 3. Inactive businesses cannot accept new orders.
        if (!business.isActive()) {
            return null;
        }

        // 4. Verify shopkeeper belongs to this business.
        if (business.getShopkeepers() == null ||
                business.getShopkeepers().stream()
                        .noneMatch(assignedShopkeeper ->
                                assignedShopkeeper.getId() != null &&
                                        assignedShopkeeper.getId()
                                                .equals(shopkeeper.getId()))) {
            return null;
        }

        // 5. Validate order items.
        if (request.getItems() == null ||
                request.getItems().isEmpty()) {
            return null;
        }

        // 6. Prepare order.
        Order order = new Order();

        order.setBusiness(business);
        order.setShopkeeper(shopkeeper);
        order.setStatus(Order.OrderStatus.PENDING);

        double totalAmount = 0.0;

        // Store unique products and their combined quantities.
        Map<Long, Product> productsMap = new LinkedHashMap<>();
        Map<Long, Integer> quantityMap = new LinkedHashMap<>();

        // 7. First pass: validate items and calculate quantities.
        for (OrderItemRequest itemRequest : request.getItems()) {

            if (itemRequest == null ||
                    itemRequest.getProductId() == null ||
                    itemRequest.getQuantity() == null) {
                return null;
            }

            Integer quantity = itemRequest.getQuantity();

            if (quantity <= 0) {
                return null;
            }

            Product product = productRepository
                    .findByIdForUpdate(itemRequest.getProductId())
                    .orElse(null);

            if (product == null) {
                return null;
            }

            // Inactive products cannot be ordered.
            if (!product.isActive()) {
                return null;
            }

            // Product must belong to the selected business.
            if (product.getBusiness() == null ||
                    product.getBusiness().getId() == null ||
                    !product.getBusiness().getId().equals(business.getId())) {
                return null;
            }

            // Product's business must also be active.
            if (!product.getBusiness().isActive()) {
                return null;
            }

            // Validate product price.
            if (product.getProductPrice() == null ||
                    !Double.isFinite(product.getProductPrice()) ||
                    product.getProductPrice() < 0) {
                return null;
            }

            Long productId = product.getId();

            if (productId == null) {
                return null;
            }

            // Combine duplicate product quantities.
            int totalQuantity = quantityMap.getOrDefault(productId, 0);

            if (quantity > Integer.MAX_VALUE - totalQuantity) {
                return null;
            }

            totalQuantity += quantity;

            quantityMap.put(productId, totalQuantity);
            productsMap.put(productId, product);

            // Calculate price using database value.
            double itemTotal = product.getProductPrice() * quantity;

            if (!Double.isFinite(itemTotal) ||
                    !Double.isFinite(totalAmount + itemTotal)) {
                return null;
            }

            totalAmount += itemTotal;

            // Create individual order item.
            OrderItem orderItem = new OrderItem();

            orderItem.setProduct(product);
            orderItem.setQuantity(quantity);
            orderItem.setPrice(product.getProductPrice());
            orderItem.setOrder(order);

            order.getItems().add(orderItem);
        }

        // 8. Second pass: validate combined stock.
        for (Map.Entry<Long, Integer> entry : quantityMap.entrySet()) {

            Product product = productsMap.get(entry.getKey());

            if (product.getProductStock() == null ||
                    product.getProductStock() < entry.getValue()) {
                return null;
            }
        }

        // 9. Third pass: deduct stock after all validations pass.
        for (Map.Entry<Long, Integer> entry : quantityMap.entrySet()) {

            Product product = productsMap.get(entry.getKey());

            product.setProductStock(
                    product.getProductStock() - entry.getValue()
            );

            productRepository.save(product);
        }

        // 10. Save order.
        order.setTotalAmount(totalAmount);

        return orderRepository.save(order);
    }
}
