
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

import java.util.Map;
import java.util.TreeMap;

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
        if (request == null || shopkeeper == null ||
                shopkeeper.getId() == null ||
                !shopkeeper.isActive() ||
                shopkeeper.getRole() != User.Role.SHOPKEEPER) {
            return null;
        }

        if (request.getBusinessId() == null ||
                request.getBusinessId() <= 0) {
            return null;
        }

        // 2. Find business.
        Business business = businessRepository
                .findById(request.getBusinessId())
                .orElse(null);

        if (business == null || !business.isActive()) {
            return null;
        }

        // 3. Verify shopkeeper belongs to this business.
        if (business.getShopkeepers() == null ||
                business.getShopkeepers().stream()
                        .noneMatch(assignedShopkeeper ->
                                assignedShopkeeper.getId() != null &&
                                        assignedShopkeeper.getId()
                                                .equals(shopkeeper.getId()))) {
            return null;
        }

        // 4. Validate order items.
        if (request.getItems() == null ||
                request.getItems().isEmpty()) {
            return null;
        }

        // 5. Aggregate quantities in ascending product ID order.
        // This ensures products are locked in a consistent order.
        Map<Long, Integer> quantityMap = new TreeMap<>();

        for (OrderItemRequest itemRequest : request.getItems()) {

            if (itemRequest == null ||
                    itemRequest.getProductId() == null ||
                    itemRequest.getProductId() <= 0 ||
                    itemRequest.getQuantity() == null ||
                    itemRequest.getQuantity() <= 0) {
                return null;
            }

            Long productId = itemRequest.getProductId();
            Integer quantity = itemRequest.getQuantity();

            int existingQuantity = quantityMap.getOrDefault(productId, 0);

            if (quantity > Integer.MAX_VALUE - existingQuantity) {
                return null;
            }

            quantityMap.put(productId, existingQuantity + quantity);
        }

        // 6. Lock and validate all products.
        Map<Long, Product> productsMap = new TreeMap<>();

        for (Map.Entry<Long, Integer> entry : quantityMap.entrySet()) {

            Product product = productRepository
                    .findByIdForUpdate(entry.getKey())
                    .orElse(null);

            if (product == null || !product.isActive()) {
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
                    product.getProductPrice() <= 0) {
                return null;
            }

            // Validate available stock.
            if (product.getProductStock() == null ||
                    product.getProductStock() < 0 ||
                    product.getProductStock() < entry.getValue()) {
                return null;
            }

            productsMap.put(entry.getKey(), product);
        }

        // 7. Calculate total amount using database prices.
        double totalAmount = 0.0;

        for (Map.Entry<Long, Integer> entry : quantityMap.entrySet()) {

            Product product = productsMap.get(entry.getKey());

            double itemTotal =
                    product.getProductPrice() * entry.getValue();

            if (!Double.isFinite(itemTotal) ||
                    !Double.isFinite(totalAmount + itemTotal)) {
                return null;
            }

            totalAmount += itemTotal;
        }

        // 8. Prepare order.
        Order order = new Order();

        order.setBusiness(business);
        order.setShopkeeper(shopkeeper);
        order.setStatus(Order.OrderStatus.PENDING);
        order.setTotalAmount(totalAmount);

        // 9. Create order items.
        // Original request lines are preserved, including duplicates.
        for (OrderItemRequest itemRequest : request.getItems()) {

            Product product = productsMap.get(itemRequest.getProductId());

            OrderItem orderItem = new OrderItem();

            orderItem.setProduct(product);
            orderItem.setQuantity(itemRequest.getQuantity());
            orderItem.setPrice(product.getProductPrice());
            orderItem.setOrder(order);

            order.getItems().add(orderItem);
        }

        // 10. Deduct stock only after all validations pass.
        for (Map.Entry<Long, Integer> entry : quantityMap.entrySet()) {

            Product product = productsMap.get(entry.getKey());

            product.setProductStock(
                    product.getProductStock() - entry.getValue()
            );

            productRepository.save(product);
        }

        // 11. Save order.
        return orderRepository.save(order);
    }
}
