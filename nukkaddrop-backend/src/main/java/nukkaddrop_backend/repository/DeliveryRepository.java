
package nukkaddrop_backend.repository;

import jakarta.persistence.LockModeType;
import nukkaddrop_backend.entity.Delivery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DeliveryRepository extends JpaRepository<Delivery, Long> {

    // Find delivery using its associated order.
    Optional<Delivery> findByOrderId(Long orderId);

    // Check whether a delivery already exists for an order.
    boolean existsByOrderId(Long orderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM Delivery d WHERE d.order.id = :orderId")
    Optional<Delivery> findByOrderIdForUpdate(
            @Param("orderId") Long orderId
    );

    // Lock delivery row during status updates.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM Delivery d WHERE d.id = :deliveryId")
    Optional<Delivery> findByIdForUpdate(
            @Param("deliveryId") Long deliveryId
    );
}
