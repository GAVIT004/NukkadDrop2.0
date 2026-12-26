
package nukkaddrop_backend.dto;

import nukkaddrop_backend.entity.Product;

public class ProductResponse {

    private Long id;
    private String productName;
    private String productDescription;
    private Double productPrice;
    private Integer productStock;
    private String productCategory;
    private Long businessId;
    private String businessName;

    public ProductResponse(Product product) {
        this.id = product.getId();
        this.productName = product.getProductName();
        this.productDescription = product.getProductDescription();
        this.productPrice = product.getProductPrice();
        this.productStock = product.getProductStock();
        this.productCategory = product.getProductCategory();

        if (product.getBusiness() != null) {
            this.businessId = product.getBusiness().getId();
            this.businessName = product.getBusiness().getBusinessName();
        }
    }

    public Long getId() {
        return id;
    }

    public String getProductName() {
        return productName;
    }

    public String getProductDescription() {
        return productDescription;
    }

    public Double getProductPrice() {
        return productPrice;
    }

    public Integer getProductStock() {
        return productStock;
    }

    public String getProductCategory() {
        return productCategory;
    }

    public Long getBusinessId() {
        return businessId;
    }

    public String getBusinessName() {
        return businessName;
    }
}
