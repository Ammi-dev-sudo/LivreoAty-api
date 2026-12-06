package com.example.tpe.livraison.service.impl;

import com.example.tpe.livraison.dto.request.CreateDelivererRequest;
import com.example.tpe.livraison.dto.request.UpdateDelivererRequest;
import com.example.tpe.livraison.dto.response.DelivererResponse;
import com.example.tpe.livraison.dto.response.PageResponse;
import com.example.tpe.livraison.entity.Deliverer;
import com.example.tpe.livraison.entity.DelivererStatus;
import com.example.tpe.livraison.exception.BusinessException;
import com.example.tpe.livraison.exception.ConflictException;
import com.example.tpe.livraison.exception.ResourceNotFoundException;
import com.example.tpe.livraison.repository.DelivererRepository;
import com.example.tpe.livraison.repository.UserRepository;
import com.example.tpe.livraison.service.DelivererService;
import com.example.tpe.livraison.util.PageUtil;
import jakarta.persistence.criteria.Predicate;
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
public class DelivererServiceImpl implements DelivererService {

    private static final Set<String> SORTABLE = Set.of(
            "id", "lastName", "firstName", "zone", "status", "rating", "currentLoad", "maxCapacity");

    private final DelivererRepository repository;
    private final UserRepository userRepository;

    public DelivererServiceImpl(DelivererRepository repository, UserRepository userRepository) {
        this.repository = repository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public DelivererResponse getById(Long id) {
        return DelivererResponse.from(find(id));
    }

    @Override
    @Transactional
    public DelivererResponse create(CreateDelivererRequest r) {
        if (repository.existsByPhone(r.phone())) {
            throw new ConflictException("Un livreur utilise déjà ce numéro.");
        }
        assertCompleteCoordinates(r.latitude(), r.longitude());
        Deliverer d = new Deliverer(null, r.firstName(), r.lastName(), r.phone(), r.vehicle(), r.zone(),
                DelivererStatus.DISPONIBLE, r.maxCapacity(), 0, r.rating() == null ? 4.5 : r.rating(), true);
        d.setMaxWeightKg(r.maxWeightKg() == null ? 100.0 : r.maxWeightKg());
        d.setMaxVolumeM3(r.maxVolumeM3() == null ? 1.0 : r.maxVolumeM3());
        if (r.latitude() != null && r.longitude() != null) {
            d.setCoordinates(r.latitude(), r.longitude());
        }
        return DelivererResponse.from(repository.save(d));
    }

    @Override
    @Transactional
    public DelivererResponse update(Long id, UpdateDelivererRequest r) {
        Deliverer d = find(id);
        if (!d.phone().equals(r.phone()) && repository.existsByPhone(r.phone())) {
            throw new ConflictException("Un livreur utilise déjà ce numéro.");
        }
        assertCompleteCoordinates(r.latitude(), r.longitude());
        d.setFirstName(r.firstName());
        d.setLastName(r.lastName());
        d.setPhone(r.phone());
        d.setVehicle(r.vehicle());
        d.setZone(r.zone());
        d.setMaxCapacity(r.maxCapacity());
        d.setMaxWeightKg(r.maxWeightKg() == null ? d.maxWeightKg() : r.maxWeightKg());
        d.setMaxVolumeM3(r.maxVolumeM3() == null ? d.maxVolumeM3() : r.maxVolumeM3());
        if (r.rating() != null) {
            d.setRating(r.rating());
        }
        if (r.latitude() != null && r.longitude() != null) {
            d.setCoordinates(r.latitude(), r.longitude());
        }
        d.setStatus(d.currentLoad() >= d.maxCapacity() ? DelivererStatus.INDISPONIBLE : d.status());
        return DelivererResponse.from(repository.save(d));
    }

    @Override
    @Transactional
    public DelivererResponse setActive(Long id, boolean active) {
        Deliverer d = find(id);
        d.setActive(active);
        if (!active) {
            d.setStatus(DelivererStatus.INDISPONIBLE);
        } else if (d.status() == DelivererStatus.INDISPONIBLE) {
            d.setStatus(d.currentLoad() >= d.maxCapacity()
                    ? DelivererStatus.INDISPONIBLE
                    : DelivererStatus.DISPONIBLE);
        }
        return DelivererResponse.from(repository.save(d));
    }

    @Override
    @Transactional(readOnly = true)
    public List<DelivererResponse> available() {
        return repository.findByStatusAndActiveTrue(DelivererStatus.DISPONIBLE).stream()
                .map(DelivererResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DelivererResponse> all() {
        return repository.findByActiveTrueOrderByLastNameAsc().stream()
                .map(DelivererResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<DelivererResponse> search(String search, DelivererStatus status, String zone, Boolean active,
            int page, int size, String sortBy, String sortDir) {
        int p = PageUtil.normalizePage(page);
        int s = PageUtil.normalizeSize(size);
        String property = sortBy != null && SORTABLE.contains(sortBy) ? sortBy : "lastName";
        Sort.Direction direction = "desc".equalsIgnoreCase(sortDir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(p, s, Sort.by(direction, property));
        Page<Deliverer> result = repository.findAll(specification(search, status, zone, active), pageable);
        return new PageResponse<>(result.getContent().stream().map(DelivererResponse::from).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    private Specification<Deliverer> specification(String search, DelivererStatus status, String zone, Boolean active) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String like = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("firstName")), like),
                        cb.like(cb.lower(root.get("lastName")), like),
                        cb.like(cb.lower(root.get("phone")), like),
                        cb.like(cb.lower(root.get("vehicle")), like)));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (zone != null && !zone.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("zone")), "%" + zone.toLowerCase() + "%"));
            }
            if (active != null) {
                predicates.add(cb.equal(root.get("active"), active));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    @Override
    @Transactional(readOnly = true)
    public long countActive() {
        return repository.countByActiveTrue();
    }

    @Override
    @Transactional(readOnly = true)
    public long countByStatus(DelivererStatus status) {
        return repository.countByStatusAndActiveTrue(status);
    }

    @Override
    @Transactional(readOnly = true)
    public Deliverer findEntityByUserId(Long userId) {
        return repository.findByUserRefId(userId).orElseThrow(
                () -> new BusinessException("Votre profil livreur n'est pas rattaché à un compte."));
    }

    @Override
    @Transactional(readOnly = true)
    public Deliverer findByUserEmail(String email) {
        if (email == null) {
            return null;
        }
        return userRepository.findByEmail(email)
                .flatMap(u -> repository.findByUserRefId(u.id()))
                .orElse(null);
    }

    private void assertCompleteCoordinates(Double latitude, Double longitude) {
        if ((latitude == null) != (longitude == null)) {
            throw new BusinessException("La latitude et la longitude doivent être fournies ensemble.");
        }
    }

    private Deliverer find(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Livreur inconnu: " + id));
    }
}
