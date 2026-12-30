
package nukkaddrop_backend.repository;

import jakarta.persistence.LockModeType;
import nukkaddrop_backend.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    // All products belonging to a business
    List<Product> findByBusinessId(Long businessId);

    // Active products belonging to a business
    List<Product> findByBusinessIdAndActiveTrue(Long businessId);

    // Active products belonging to active businesses
    List<Product> findByActiveTrueAndBusiness_ActiveTrue();

    // Find all active products
    List<Product> findByActiveTrue();

    // Lock product row during order creation
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id = :productId")
    Optional<Product> findByIdForUpdate(
            @Param("productId") Long productId
    );

    // Admin dashboard counts
    long countByActiveTrue();

    long countByActiveTrueAndBusiness_ActiveTrue();
}
