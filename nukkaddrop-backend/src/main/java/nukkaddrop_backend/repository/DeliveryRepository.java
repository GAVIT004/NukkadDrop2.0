
package nukkaddrop_backend.repository;

import nukkaddrop_backend.entity.Delivery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DeliveryRepository extends JpaRepository<Delivery, Long> {

    // Find delivery using its associated order.
    Optional<Delivery> findByOrderId(Long orderId);

    // Check whether a delivery record already exists for an order.
    boolean existsByOrderId(Long orderId);
}
