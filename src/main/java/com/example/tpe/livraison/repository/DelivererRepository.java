package com.example.tpe.livraison.repository;

import com.example.tpe.livraison.entity.Deliverer;
import com.example.tpe.livraison.entity.DelivererStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface DelivererRepository extends JpaRepository<Deliverer, Long>, JpaSpecificationExecutor<Deliverer> {

    List<Deliverer> findByActiveTrueOrderByLastNameAsc();

    List<Deliverer> findByStatusAndActiveTrue(DelivererStatus status);

    List<Deliverer> findByStatusInAndActiveTrue(List<DelivererStatus> statuses);

    Optional<Deliverer> findByUserRefId(Long userId);

    boolean existsByPhone(String phone);

    long countByActiveTrue();

    long countByStatusAndActiveTrue(DelivererStatus status);
}