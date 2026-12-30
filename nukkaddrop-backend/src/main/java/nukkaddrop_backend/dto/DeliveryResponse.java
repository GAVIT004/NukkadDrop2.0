
package nukkaddrop_backend.dto;

import nukkaddrop_backend.entity.Delivery;

import java.time.LocalDateTime;

public class DeliveryResponse {

    private Long id;
    private Long orderId;
    private Delivery.DeliveryStatus status;
    private LocalDateTime assignedAt;
    private LocalDateTime pickedUpAt;
    private LocalDateTime deliveredAt;
    private String deliveryAddress;
    private String remarks;

    public DeliveryResponse(Delivery delivery) {
        this.id = delivery.getId();
        this.orderId = delivery.getOrder() != null
                ? delivery.getOrder().getId() : null;
        this.status = delivery.getStatus();
        this.assignedAt = delivery.getAssignedAt();
        this.pickedUpAt = delivery.getPickedUpAt();
        this.deliveredAt = delivery.getDeliveredAt();
        this.deliveryAddress = delivery.getDeliveryAddress();
        this.remarks = delivery.getRemarks();
    }

    public Long getId() {
        return id;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Delivery.DeliveryStatus getStatus() {
        return status;
    }

    public LocalDateTime getAssignedAt() {
        return assignedAt;
    }

    public LocalDateTime getPickedUpAt() {
        return pickedUpAt;
    }

    public LocalDateTime getDeliveredAt() {
        return deliveredAt;
    }

    public String getDeliveryAddress() {
        return deliveryAddress;
    }

    public String getRemarks() {
        return remarks;
    }
}
