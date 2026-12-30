package nukkaddrop_backend.repository;

import nukkaddrop_backend.entity.Business;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BusinessRepository extends JpaRepository<Business, Long> {

    List<Business> findByActiveTrue();

    List<Business> findByOwnerIdAndActiveTrue(Long ownerId);

    long countByActiveTrue();
}