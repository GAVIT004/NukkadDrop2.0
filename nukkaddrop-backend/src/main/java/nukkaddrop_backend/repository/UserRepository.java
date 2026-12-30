
package nukkaddrop_backend.repository;

import nukkaddrop_backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    List<User> findByActiveTrue();

    Optional<User> findByIdAndActiveTrue(Long id);

    long countByRoleAndActiveTrue(User.Role role);

    long countByActiveTrue();
}
