package vn.datvexe.user.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    Optional<User> findFirstByPhone(String phone);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByPhone(String phone);
    List<User> findAllByOrderByIdDesc();
    List<User> findByRoleOrderByIdDesc(String role);
    List<User> findByStatusOrderByIdDesc(String status);
    long countByRegisterIpAndCreatedAtAfter(String ip, Instant after);
}
