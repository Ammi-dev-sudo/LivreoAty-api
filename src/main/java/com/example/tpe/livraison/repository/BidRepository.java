package com.example.tpe.livraison.repository;

import com.example.tpe.livraison.entity.Bid;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BidRepository extends JpaRepository<Bid, Long> {

    List<Bid> findByOrderIdOrderByPriceArAsc(Long orderId);

    Optional<Bid> findByOrderIdAndDelivererId(Long orderId, Long delivererId);

    long countByDelivererIdAndAcceptedTrue(Long delivererId);
}