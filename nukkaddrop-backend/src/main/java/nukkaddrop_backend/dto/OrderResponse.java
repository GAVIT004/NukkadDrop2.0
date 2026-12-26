package nukkaddrop_backend.dto;

import nukkaddrop_backend.entity.Order;
import nukkaddrop_backend.entity.OrderItem;

import java.util.List;

public class OrderResponse {

    private Long id;
    private Double totalAmount;
    private Order.OrderStatus status;

    private UserResponse shopkeeper;
    private BusinessResponse business;
    private UserResponse deliveryPartner;

    private List<OrderItemResponse> items;

    public OrderResponse(Order order) {

        this.id = order.getId();
        this.totalAmount = order.getTotalAmount();
        this.status = order.getStatus();

        if (order.getShopkeeper() != null) {
            this.shopkeeper =
                    new UserResponse(order.getShopkeeper());
        }

        if (order.getBusiness() != null) {
            this.business =
                    new BusinessResponse(order.getBusiness());
        }

        if (order.getDeliveryPartner() != null) {
            this.deliveryPartner =
                    new UserResponse(order.getDeliveryPartner());
        }

        this.items = order.getItems()
                .stream()
                .map(OrderItemResponse::new)
                .toList();
    }

    public Long getId() {
        return id;
    }

    public Double getTotalAmount() {
        return totalAmount;
    }

    public Order.OrderStatus getStatus() {
        return status;
    }

    public UserResponse getShopkeeper() {
        return shopkeeper;
    }

    public BusinessResponse getBusiness() {
        return business;
    }

    public UserResponse getDeliveryPartner() {
        return deliveryPartner;
    }

    public List<OrderItemResponse> getItems() {
        return items;
    }
}