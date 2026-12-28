
package nukkaddrop_backend.repository;

import nukkaddrop_backend.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import nukkaddrop_backend.entity.Order.OrderStatus;

import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByShopkeeperId(Long shopkeeperId);

    List<Order> findByDeliveryPartnerId(Long deliveryPartnerId);

    List<Order> findByBusiness_Owner_Id(Long ownerId);

    long countByStatus(OrderStatus status);
}
