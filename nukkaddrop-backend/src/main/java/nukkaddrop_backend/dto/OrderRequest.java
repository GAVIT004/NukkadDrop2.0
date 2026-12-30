package nukkaddrop_backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

public class OrderRequest {

    @NotNull(message = "Business ID is required")
    @Positive(message = "Business ID must be positive")
    private Long businessId;

    @NotEmpty(message = "Order must contain at least one item")
    private List<@NotNull @Valid OrderItemRequest> items;

    public Long getBusinessId() {
        return businessId;
    }

    public void setBusinessId(Long businessId) {
        this.businessId = businessId;
    }

    public List<OrderItemRequest> getItems() {
        return items;
    }

    public void setItems(List<OrderItemRequest> items) {
        this.items = items;
    }
}