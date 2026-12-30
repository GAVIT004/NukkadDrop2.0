
package nukkaddrop_backend.dto;

import nukkaddrop_backend.entity.Business;

public class BusinessResponse {

    private Long id;
    private String businessName;
    private String businessPhone;
    private String businessAddress;
    private String businessType;
    private boolean active;
    private UserResponse owner;

    public BusinessResponse(Business business) {
        this.id = business.getId();
        this.businessName = business.getBusinessName();
        this.businessPhone = business.getBusinessPhone();
        this.businessAddress = business.getBusinessAddress();
        this.businessType = business.getBusinessType();
        this.active = business.isActive();

        if (business.getOwner() != null) {
            this.owner = new UserResponse(business.getOwner());
        }
    }

    public Long getId() {
        return id;
    }

    public String getBusinessName() {
        return businessName;
    }

    public String getBusinessPhone() {
        return businessPhone;
    }

    public String getBusinessAddress() {
        return businessAddress;
    }

    public String getBusinessType() {
        return businessType;
    }

    public boolean isActive() {
        return active;
    }

    public UserResponse getOwner() {
        return owner;
    }
}
