package com.example.tpe.livraison.repository;

import com.example.tpe.livraison.entity.User;
import com.example.tpe.livraison.entity.UserRole;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    long countByActiveTrue();

    boolean existsByEmail(String email);

    boolean existsByPhone(String phone);

    List<User> findByRoleAndActiveTrue(UserRole role);

    long countByRoleAndActiveTrue(UserRole role);
}
