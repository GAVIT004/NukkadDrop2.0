
package nukkaddrop_backend.dto;

import java.util.Map;

public class AdminDashboardResponse {

    private long totalUsers;
    private long activeUsers;
    private long inactiveUsers;

    private long totalBusinesses;
    private long activeBusinesses;
    private long inactiveBusinesses;

    private long totalProducts;
    private long activeProducts;
    private long inactiveProducts;

    private long totalOrders;

    private Map<String, Long> orderStatusCounts;

    public AdminDashboardResponse(
            long totalUsers,
            long activeUsers,
            long totalBusinesses,
            long activeBusinesses,
            long totalProducts,
            long activeProducts,
            long totalOrders,
            Map<String, Long> orderStatusCounts) {

        this.totalUsers = totalUsers;
        this.activeUsers = activeUsers;
        this.inactiveUsers = totalUsers - activeUsers;

        this.totalBusinesses = totalBusinesses;
        this.activeBusinesses = activeBusinesses;
        this.inactiveBusinesses =
                totalBusinesses - activeBusinesses;

        this.totalProducts = totalProducts;
        this.activeProducts = activeProducts;
        this.inactiveProducts =
                totalProducts - activeProducts;

        this.totalOrders = totalOrders;
        this.orderStatusCounts = orderStatusCounts;
    }

    public long getTotalUsers() {
        return totalUsers;
    }

    public long getActiveUsers() {
        return activeUsers;
    }

    public long getInactiveUsers() {
        return inactiveUsers;
    }

    public long getTotalBusinesses() {
        return totalBusinesses;
    }

    public long getActiveBusinesses() {
        return activeBusinesses;
    }

    public long getInactiveBusinesses() {
        return inactiveBusinesses;
    }

    public long getTotalProducts() {
        return totalProducts;
    }

    public long getActiveProducts() {
        return activeProducts;
    }

    public long getInactiveProducts() {
        return inactiveProducts;
    }

    public long getTotalOrders() {
        return totalOrders;
    }

    public Map<String, Long> getOrderStatusCounts() {
        return orderStatusCounts;
    }
}
