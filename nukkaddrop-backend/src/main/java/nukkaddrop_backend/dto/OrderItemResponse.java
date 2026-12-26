package nukkaddrop_backend.dto;

import nukkaddrop_backend.entity.OrderItem;

public class OrderItemResponse {

    private Long id;
    private Integer quantity;
    private Double price;
    private ProductResponse product;

    public OrderItemResponse(OrderItem item) {
        this.id = item.getId();
        this.quantity = item.getQuantity();
        this.price = item.getPrice();

        if (item.getProduct() != null) {
            this.product = new ProductResponse(item.getProduct());
        }
    }

    public Long getId() {
        return id;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public Double getPrice() {
        return price;
    }

    public ProductResponse getProduct() {
        return product;
    }
}