package com.example.tpe.livraison.repository;

import com.example.tpe.livraison.entity.DeliveryOrder;
import com.example.tpe.livraison.entity.OrderStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface OrderRepository extends JpaRepository<DeliveryOrder, Long>, JpaSpecificationExecutor<DeliveryOrder> {

    Optional<DeliveryOrder> findByNumber(String number);

    boolean existsByNumber(String number);

    boolean existsByConfirmationCode(String confirmationCode);

    long countAllByStatus(OrderStatus status);

    List<DeliveryOrder> findByClientRefIdOrderByIdDesc(Long clientId);

    List<DeliveryOrder> findByEntrepriseRefIdOrderByIdDesc(Long companyId);

    List<DeliveryOrder> findByDelivererRefIdOrderByIdDesc(Long delivererId);

    List<DeliveryOrder> findByArrivedAtIsNotNullAndClientContactedFalseOrderByArrivedAtAsc();
}
