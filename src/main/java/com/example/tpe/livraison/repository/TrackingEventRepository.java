package com.example.tpe.livraison.repository;

import com.example.tpe.livraison.entity.TrackingEvent;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrackingEventRepository extends JpaRepository<TrackingEvent, Long> {

    List<TrackingEvent> findTop100ByOrderByHappenedAtDesc();

    List<TrackingEvent> findByOrderIdOrderByHappenedAtAsc(Long orderId);

    Optional<TrackingEvent> findTop1ByOrderIdAndLatitudeIsNotNullAndLongitudeIsNotNullOrderByHappenedAtDesc(
            Long orderId);
}
