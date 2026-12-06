package com.example.tpe.livraison.service.impl;

import com.example.tpe.livraison.dto.request.CreateIncidentRequest;
import com.example.tpe.livraison.dto.response.IncidentResponse;
import com.example.tpe.livraison.dto.response.PageResponse;
import com.example.tpe.livraison.entity.Deliverer;
import com.example.tpe.livraison.entity.DeliveryOrder;
import com.example.tpe.livraison.entity.Incident;
import com.example.tpe.livraison.entity.IncidentPriority;
import com.example.tpe.livraison.entity.IncidentStatus;
import com.example.tpe.livraison.entity.IncidentType;
import com.example.tpe.livraison.entity.TrackingEvent;
import com.example.tpe.livraison.exception.BusinessException;
import com.example.tpe.livraison.exception.ResourceNotFoundException;
import com.example.tpe.livraison.repository.IncidentRepository;
import com.example.tpe.livraison.repository.OrderRepository;
import com.example.tpe.livraison.repository.TrackingEventRepository;
import com.example.tpe.livraison.service.IncidentService;
import com.example.tpe.livraison.util.PageUtil;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IncidentServiceImpl implements IncidentService {

    private static final Set<String> SORTABLE = Set.of(
            "id", "happenedAt", "priority", "status", "type");

    private final IncidentRepository repository;
    private final OrderRepository orderRepository;
    private final TrackingEventRepository trackingEventRepository;

    public IncidentServiceImpl(IncidentRepository repository, OrderRepository orderRepository,
            TrackingEventRepository trackingEventRepository) {
        this.repository = repository;
        this.orderRepository = orderRepository;
        this.trackingEventRepository = trackingEventRepository;
    }

    @Override
    @Transactional
    public IncidentResponse create(Long orderId, Deliverer deliverer, CreateIncidentRequest r) {
        DeliveryOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Commande inconnue: " + orderId));
        if (deliverer != null
                && (order.delivererRef() == null || !order.delivererRef().id().equals(deliverer.id()))) {
            throw new BusinessException("Vous ne pouvez signaler un incident que sur une commande qui vous est affectée");
        }
        IncidentPriority priority = r.priority() == null ? IncidentPriority.NORMALE : r.priority();
        Incident incident = new Incident(null, r.type(), priority, IncidentStatus.OUVERT, r.description(),
                LocalDateTime.now());
        incident.setOrder(order);
        incident.setDeliverer(deliverer);
        Incident saved = repository.save(incident);
        trackingEventRepository.save(new TrackingEvent(order, order.status(), order.status(),
                "Incident signalé : " + r.type()));
        return IncidentResponse.from(saved);
    }

    @Override
    @Transactional
    public IncidentResponse resolve(Long incidentId, String resolution) {
        Incident incident = repository.findById(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("Incident inconnu: " + incidentId));
        if (incident.status() == IncidentStatus.RESOLU) {
            throw new BusinessException("Cet incident est déjà résolu");
        }
        if (resolution == null || resolution.isBlank()) {
            throw new BusinessException("La résolution de l'incident est obligatoire");
        }
        return IncidentResponse.from(repository.save(incident.resolve(resolution)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<IncidentResponse> listByOrder(Long orderId) {
        return repository.findByOrderIdOrderByHappenedAtDesc(orderId).stream()
                .map(IncidentResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<IncidentResponse> recent() {
        return repository.findTop100ByOrderByHappenedAtDesc().stream()
                .map(IncidentResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<IncidentResponse> search(Long orderId, Long delivererId, IncidentStatus status,
            IncidentType type, IncidentPriority priority, LocalDate from, LocalDate to, int page, int size,
            String sortBy, String sortDir) {
        int p = PageUtil.normalizePage(page);
        int s = PageUtil.normalizeSize(size);
        String property = sortBy != null && SORTABLE.contains(sortBy) ? sortBy : "happenedAt";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(p, s, Sort.by(direction, property));
        Page<Incident> result = repository.findAll(
                specification(orderId, delivererId, status, type, priority, from, to), pageable);
        return new PageResponse<>(result.getContent().stream().map(IncidentResponse::from).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    private Specification<Incident> specification(Long orderId, Long delivererId, IncidentStatus status,
            IncidentType type, IncidentPriority priority, LocalDate from, LocalDate to) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (orderId != null) {
                predicates.add(cb.equal(root.get("order").get("id"), orderId));
            }
            if (delivererId != null) {
                predicates.add(cb.equal(root.get("deliverer").get("id"), delivererId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (priority != null) {
                predicates.add(cb.equal(root.get("priority"), priority));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("happenedAt"), from.atStartOfDay()));
            }
            if (to != null) {
                predicates.add(cb.lessThan(root.get("happenedAt"), to.plusDays(1).atStartOfDay()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    @Override
    @Transactional(readOnly = true)
    public long countOpen() {
        return repository.countByStatus(IncidentStatus.OUVERT);
    }
}
