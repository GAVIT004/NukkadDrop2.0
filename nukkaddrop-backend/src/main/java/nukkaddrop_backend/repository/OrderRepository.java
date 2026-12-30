
package nukkaddrop_backend.repository;

import jakarta.persistence.LockModeType;
import nukkaddrop_backend.entity.Order;
import nukkaddrop_backend.entity.Order.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByShopkeeperId(Long shopkeeperId);

    List<Order> findByDeliveryPartnerId(Long deliveryPartnerId);

    List<Order> findByBusiness_Owner_Id(Long ownerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.id = :orderId")
    Optional<Order> findByIdForUpdate(@Param("orderId") Long orderId);

    long countByStatus(OrderStatus status);
}
