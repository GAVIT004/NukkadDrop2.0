
package nukkaddrop_backend.dto;

import jakarta.validation.constraints.NotNull;
import nukkaddrop_backend.entity.Delivery;

public class DeliveryStatusUpdateRequest {

    @NotNull(message = "Delivery status is required")
    private Delivery.DeliveryStatus status;

    private String remarks;

    public Delivery.DeliveryStatus getStatus() {
        return status;
    }

    public void setStatus(Delivery.DeliveryStatus status) {
        this.status = status;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }
}
