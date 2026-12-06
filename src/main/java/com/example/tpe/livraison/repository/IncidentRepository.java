package com.example.tpe.livraison.repository;

import com.example.tpe.livraison.entity.Incident;
import com.example.tpe.livraison.entity.IncidentStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface IncidentRepository extends JpaRepository<Incident, Long>, JpaSpecificationExecutor<Incident> {

    List<Incident> findTop100ByOrderByHappenedAtDesc();

    List<Incident> findByOrderIdOrderByHappenedAtDesc(Long orderId);

    long countByStatus(IncidentStatus status);
}