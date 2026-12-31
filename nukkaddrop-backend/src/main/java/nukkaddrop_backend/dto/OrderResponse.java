
package nukkaddrop_backend.dto;

import nukkaddrop_backend.entity.Order;

import java.util.List;

public class OrderResponse {

    private Long id;
    private Double totalAmount;
    private Order.OrderStatus status;
    private String deliveryAddress;

    private UserResponse shopkeeper;
    private BusinessResponse business;
    private UserResponse deliveryPartner;

    private List<OrderItemResponse> items;

    private DeliveryResponse delivery;

    public OrderResponse(Order order) {

        this.id = order.getId();
        this.totalAmount = order.getTotalAmount();
        this.status = order.getStatus();
        this.deliveryAddress = order.getDeliveryAddress();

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

        this.items = order.getItems() != null
                ? order.getItems()
                .stream()
                .map(OrderItemResponse::new)
                .toList()
                : List.of();

        if (order.getDelivery() != null) {
            this.delivery =
                    new DeliveryResponse(order.getDelivery());
        }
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

    public String getDeliveryAddress() {
        return deliveryAddress;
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

    public DeliveryResponse getDelivery() {
        return delivery;
    }
}
