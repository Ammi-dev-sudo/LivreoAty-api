package com.example.tpe.livraison.service.impl;

import com.example.tpe.livraison.dto.request.CreateDeliveryRequest;
import com.example.tpe.livraison.dto.request.CreateOrderRequest;
import com.example.tpe.livraison.dto.request.DeliveryProofRequest;
import com.example.tpe.livraison.dto.response.LiveMissionResponse;
import com.example.tpe.livraison.dto.response.OrderResponse;
import com.example.tpe.livraison.dto.response.PageResponse;
import com.example.tpe.livraison.dto.response.TrackingResponse;
import com.example.tpe.livraison.entity.Bid;
import com.example.tpe.livraison.entity.Deliverer;
import com.example.tpe.livraison.entity.DelivererStatus;
import com.example.tpe.livraison.entity.DeliveryOrder;
import com.example.tpe.livraison.entity.DeliveryProof;
import com.example.tpe.livraison.entity.OrderPriority;
import com.example.tpe.livraison.entity.OrderStatus;
import com.example.tpe.livraison.entity.Package;
import com.example.tpe.livraison.entity.TrackingEvent;
import com.example.tpe.livraison.entity.User;
import com.example.tpe.livraison.entity.UserRole;
import com.example.tpe.livraison.exception.BusinessException;
import com.example.tpe.livraison.exception.ConflictException;
import com.example.tpe.livraison.exception.InvalidOperationException;
import com.example.tpe.livraison.exception.ResourceNotFoundException;
import com.example.tpe.livraison.mapper.OrderMapper;
import com.example.tpe.livraison.repository.BidRepository;
import com.example.tpe.livraison.repository.DelivererRepository;
import com.example.tpe.livraison.repository.OrderRepository;
import com.example.tpe.livraison.repository.TrackingEventRepository;
import com.example.tpe.livraison.repository.UserRepository;
import com.example.tpe.livraison.service.AssignmentService;
import com.example.tpe.livraison.service.DeliveryService;
import com.example.tpe.livraison.service.PricingService;
import com.example.tpe.livraison.util.GeoUtil;
import com.example.tpe.livraison.util.OrderStatusFlow;
import com.example.tpe.livraison.util.PricingUtil;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeliveryServiceImpl implements DeliveryService {

    private static final Set<String> SORTABLE = Set.of(
            "id", "createdAt", "price", "distance", "status", "priority", "expectedDate");

    private static final double DEFAULT_DISTANCE_KM = 5.0;

    // Estimation du délai de livraison : temps de manutention incompressible
    // auquel s'ajoute le trajet calculé à partir d'une vitesse moyenne en ville.
    private static final long HANDLING_MINUTES = 60;
    private static final long MIN_TRANSIT_MINUTES = 60;
    private static final double AVERAGE_SPEED_KMH = 25.0;

    private final OrderRepository repository;
    private final DelivererRepository delivererRepository;
    private final TrackingEventRepository trackingEventRepository;
    private final BidRepository bidRepository;
    private final UserRepository userRepository;
    private final AssignmentService assignmentService;
    private final PricingService pricingService;

    public DeliveryServiceImpl(OrderRepository repository, DelivererRepository delivererRepository,
            TrackingEventRepository trackingEventRepository, BidRepository bidRepository,
            UserRepository userRepository, AssignmentService assignmentService, PricingService pricingService) {
        this.repository = repository;
        this.delivererRepository = delivererRepository;
        this.trackingEventRepository = trackingEventRepository;
        this.bidRepository = bidRepository;
        this.userRepository = userRepository;
        this.assignmentService = assignmentService;
        this.pricingService = pricingService;
    }

    @Override
    @Transactional
    public OrderResponse create(CreateOrderRequest r) {
        return create(r, null);
    }

    @Override
    @Transactional
    public OrderResponse create(CreateOrderRequest r, User actor) {
        OrderPriority priority = r.priority() == null ? OrderPriority.NORMALE : r.priority();
        double volume = r.volume();
        int quantity = r.quantity() == null ? 1 : Math.max(1, r.quantity());
        boolean fragile = Boolean.TRUE.equals(r.fragile());
        if ((r.date() == null) != (r.time() == null)) {
            throw new BusinessException("La date et l'heure de collecte doivent être fournies ensemble");
        }
        LocalDate date = r.date() == null ? LocalDate.now() : r.date();
        LocalDateTime pickup = r.time() == null ? LocalDateTime.now().plusHours(2) : date.atTime(r.time());
        if (pickup.isBefore(LocalDateTime.now())) {
            throw new BusinessException("La date et l'heure de collecte ne peuvent pas être dans le passé");
        }
        double distance = resolveDistance(r.pickupLat(), r.pickupLng(), r.deliveryLat(), r.deliveryLng(),
                r.distance());
        LocalDateTime delivery = estimateDeliveryDateTime(pickup, distance);
        double price = pricingService.estimate(distance, r.weight(), volume, priority, r.zone());
        DeliveryOrder o = new DeliveryOrder(null, "CMD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                r.client(), r.pickupAddress(), r.deliveryAddress(), r.weight(), distance, price, OrderStatus.CREEE,
                null, r.receiver());
        o.setVolume(volume);
        o.setPriority(priority);
        o.setZone(r.zone());
        o.setObjet(r.description() == null || r.description().isBlank() ? "Colis" : r.description());
        o.setExpectedDate(pickup.toLocalDate());
        o.setPickupDateTime(pickup);
        o.setDeliveryDateTime(delivery);
        o.setColis(new Package(null, o.objet(), r.weight(), volume, quantity, fragile));
        o.setConfirmationCode(uniqueConfirmationCode());
        if (r.pickupLat() != null && r.pickupLng() != null) {
            o.setPickupCoordinates(r.pickupLat(), r.pickupLng());
        } else {
            o.setPickupCoordinates(null, null);
        }
        if (r.deliveryLat() != null && r.deliveryLng() != null) {
            o.setDeliveryCoordinates(r.deliveryLat(), r.deliveryLng());
        } else {
            o.setDeliveryCoordinates(null, null);
        }
        if (actor != null) {
            UserRole role = actor.role() == null ? UserRole.USER : actor.role();
            if (role == UserRole.ENTREPRISE) {
                o.setEntrepriseRef(actor);
            } else {
                o.setClientRef(actor);
            }
        }
        DeliveryOrder saved = repository.save(o);
        log(saved, OrderStatus.CREEE, OrderStatus.CREEE, "Commande créée");
        return OrderMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> list(String search, OrderStatus status, OrderPriority priority,
            Long delivererId, String zone, int page, int size, String sortBy, String sortDir) {
        return list(search, status, priority, delivererId, zone, page, size, sortBy, sortDir, null, null);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> list(String search, OrderStatus status, OrderPriority priority,
            Long delivererId, String zone, int page, int size, String sortBy, String sortDir, Long clientId,
            Long companyId) {
        if (page < 0 || size < 1) {
            throw new BusinessException("Pagination invalide");
        }
        String property = sortBy != null && SORTABLE.contains(sortBy) ? sortBy : "id";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, property));
        Page<DeliveryOrder> result = repository.findAll(
                specification(search, status, priority, delivererId, zone, clientId, companyId), pageable);
        return new PageResponse<>(OrderMapper.toResponseList(result.getContent()), result.getNumber(),
                result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getById(Long id) {
        return OrderMapper.toResponse(get(id));
    }

    @Override
    @Transactional(readOnly = true)
    public DeliveryOrder getEntity(Long id) {
        return get(id);
    }

    @Override
    @Transactional(readOnly = true)
    public String confirmationCode(Long orderId, User actor) {
        DeliveryOrder o = get(orderId);
        UserRole role = actor == null ? null : actor.role();
        boolean owner = actor != null && o.clientRef() != null && o.clientRef().id().equals(actor.id());
        boolean staff = role == UserRole.ADMIN || role == UserRole.MANAGER || role == UserRole.OPERATOR;
        if (!owner && !staff) {
            throw new BusinessException("Code de confirmation non accessible");
        }
        return o.confirmationCode();
    }

    @Override
    @Transactional
    public DeliveryOrder createRequest(User client, CreateDeliveryRequest r) {
        User company = userRepository.findById(r.companyId())
                .orElseThrow(() -> new BusinessException("Entreprise inconnue."));
        LocalDateTime pickup = r.date().atTime(r.time());
        if (pickup.isBefore(LocalDateTime.now())) {
            pickup = LocalDateTime.now().plusHours(2);
        }
        double distance = resolveDistance(r.pickupLat(), r.pickupLng(), r.deliveryLat(), r.deliveryLng(), null);
        LocalDateTime delivery = estimateDeliveryDateTime(pickup, distance);
        OrderPriority priority = r.priority() == null ? OrderPriority.NORMALE : r.priority();
        double volume = r.volume() == null ? 0 : r.volume();
        int quantity = r.quantity() == null ? 1 : Math.max(1, r.quantity());
        boolean fragile = Boolean.TRUE.equals(r.fragile());
        double estimate = pricingService.estimate(distance, r.weight(), volume, priority, r.zone());
        DeliveryOrder o = new DeliveryOrder(null,
                "CMD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(), client.fullName(),
                r.pickupAddress(), r.deliveryAddress(), r.weight(), distance, estimate, OrderStatus.EN_ATTENTE,
                null, r.receiver());
        o.setVolume(volume);
        o.setZone(r.zone());
        o.setClientRef(client);
        o.setEntrepriseRef(company);
        o.setObjet(r.objet());
        o.setPickupDateTime(pickup);
        o.setDeliveryDateTime(delivery);
        o.setExpectedDate(pickup.toLocalDate());
        o.setPriority(priority);
        o.setColis(new Package(null, r.objet(), r.weight(), volume, quantity, fragile));
        o.setConfirmationCode(uniqueConfirmationCode());
        boolean hasFullCoords = r.pickupLat() != null && r.pickupLng() != null && r.deliveryLat() != null && r.deliveryLng() != null;
        if (hasFullCoords) {
            o.setPickupCoordinates(r.pickupLat(), r.pickupLng());
            o.setDeliveryCoordinates(r.deliveryLat(), r.deliveryLng());
        } else {
            o.setPickupCoordinates(null, null);
            o.setDeliveryCoordinates(null, null);
        }
        DeliveryOrder savedOrder = repository.save(o);
        log(savedOrder, OrderStatus.EN_ATTENTE, OrderStatus.EN_ATTENTE,
                "Demande de livraison envoyée à " + company.company());
        return savedOrder;
    }

    /**
     * Délai prévu de livraison dépendant de la distance parcourue plutôt qu'une
     * durée forfaitaire, afin que le taux de livraisons "à l'heure" reste réaliste
     * sur les longues comme sur les courtes distances.
     */
    private LocalDateTime estimateDeliveryDateTime(LocalDateTime pickup, double distanceKm) {
        long transitMinutes = Math.max(MIN_TRANSIT_MINUTES,
                Math.round(distanceKm / AVERAGE_SPEED_KMH * 60.0));
        return pickup.plusMinutes(HANDLING_MINUTES + transitMinutes);
    }

    /**
     * Code de confirmation à 6 chiffres, unique parmi les commandes afin que la preuve
     * de livraison (contrainte unique sur le code) ne puisse jamais entrer en collision.
     */
    private String uniqueConfirmationCode() {
        String code;
        do {
            code = String.format("%06d", java.util.concurrent.ThreadLocalRandom.current().nextInt(1_000_000));
        } while (repository.existsByConfirmationCode(code));
        return code;
    }

    private double resolveDistance(Double pickupLat, Double pickupLng, Double deliveryLat, Double deliveryLng,
            Double providedDistance) {
        boolean hasCoords = pickupLat != null && pickupLng != null && deliveryLat != null && deliveryLng != null;
        if (hasCoords) {
            double roadFactor = pricingService.current().roadFactor();
            return GeoUtil.roadDistanceKm(pickupLat, pickupLng, deliveryLat, deliveryLng, roadFactor);
        }
        if (providedDistance != null && providedDistance > 0) {
            return providedDistance;
        }
        throw new BusinessException("Les coordonnées d'origine et de destination sont obligatoires pour calculer la distance");
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeliveryOrder> clientOrders(User client) {
        return repository.findByClientRefIdOrderByIdDesc(client.id());
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeliveryOrder> companyOrders(User company) {
        return repository.findByEntrepriseRefIdOrderByIdDesc(company.id());
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeliveryOrder> delivererOrders(Deliverer d) {
        return repository.findByDelivererRefIdOrderByIdDesc(d.id()).stream()
                .filter(o -> o.status() != OrderStatus.LIVREE && o.status() != OrderStatus.ANNULEE)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeliveryOrder> delivererHistory(Deliverer d) {
        return repository.findByDelivererRefIdOrderByIdDesc(d.id()).stream()
                .filter(o -> o.status() == OrderStatus.LIVREE || o.status() == OrderStatus.ANNULEE)
                .toList();
    }

    @Override
    @Transactional
    public DeliveryOrder confirm(User company, Long orderId) {
        DeliveryOrder o = get(orderId);
        if (o.entrepriseRef() == null || !o.entrepriseRef().id().equals(company.id())) {
            throw new BusinessException("Cette commande ne vous concerne pas.");
        }
        if (o.status() != OrderStatus.EN_ATTENTE) {
            throw new BusinessException("Seules les demandes en attente peuvent être confirmées.");
        }
        OrderStatus from = o.status();
        DeliveryOrder saved = repository.save(o.withStatus(OrderStatus.CONFIRMEE));
        log(saved, from, OrderStatus.CONFIRMEE, "Commande confirmée par " + company.company());
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Deliverer> availableDeliverers() {
        return delivererRepository.findByStatusAndActiveTrue(DelivererStatus.DISPONIBLE);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeliveryOrder> openBidOrders(Deliverer deliverer) {
        return repository.findAll().stream()
                .filter(o -> o.status() == OrderStatus.CONFIRMEE)
                .filter(o -> bidRepository.findByOrderIdAndDelivererId(o.id(), deliverer.id()).isEmpty())
                .toList();
    }

    @Override
    @Transactional
    public Bid proposeBid(Deliverer d, Long orderId, double priceAr) {
        DeliveryOrder o = get(orderId);
        if (o.status() != OrderStatus.CONFIRMEE) {
            throw new BusinessException("Cette commande n'est pas ouverte aux propositions.");
        }
        if (d.status() != DelivererStatus.DISPONIBLE) {
            throw new BusinessException("Vous n'êtes pas disponible pour l'instant.");
        }
        if (bidRepository.findByOrderIdAndDelivererId(orderId, d.id()).isPresent()) {
            throw new ConflictException("Vous avez déjà proposé un prix pour cette commande.");
        }
        if (priceAr < 500) {
            throw new BusinessException("Le prix proposé est trop faible.");
        }
        return bidRepository.save(new Bid(o, d, priceAr));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Bid> bidsFor(Long orderId) {
        return bidRepository.findByOrderIdOrderByPriceArAsc(orderId);
    }

    @Override
    @Transactional
    public DeliveryOrder acceptBid(User company, Long orderId, Long bidId) {
        DeliveryOrder o = get(orderId);
        if (o.entrepriseRef() == null || !o.entrepriseRef().id().equals(company.id())) {
            throw new BusinessException("Cette commande ne vous concerne pas.");
        }
        if (o.status() != OrderStatus.CONFIRMEE) {
            throw new BusinessException("Cette commande n'est plus ouverte aux propositions.");
        }
        Bid bid = bidRepository.findById(bidId)
                .orElseThrow(() -> new ResourceNotFoundException("Proposition inconnue."));
        if (!bid.order().id().equals(o.id())) {
            throw new BusinessException("Proposition incompatible avec la commande.");
        }
        if (bid.isAccepted()) {
            throw new ConflictException("Cette proposition a déjà été acceptée.");
        }
        Deliverer chosen = bid.deliverer();
        if (!assignmentService.canTransport(chosen, o)) {
            throw new BusinessException("Ce livreur ne peut pas transporter ce colis (capacité insuffisante).");
        }
        o.setDelivererRef(chosen);
        bid.setAccepted(true);
        bidRepository.save(bid);
        reserveDeliverer(chosen);
        OrderStatus from = o.status();
        o.withStatus(OrderStatus.ASSIGNEE);
        o.setPriceAr(bid.priceAr());
        DeliveryOrder saved = repository.save(o);
        log(saved, from, OrderStatus.ASSIGNEE,
                "Affecté à " + chosen.fullName() + " (" + PricingUtil.formatAr(bid.priceAr()) + ")");
        return saved;
    }

    @Override
    @Transactional
    public DeliveryOrder transitionDeliverer(Deliverer d, Long orderId, OrderStatus target) {
        DeliveryOrder o = get(orderId);
        if (o.delivererRef() == null || !o.delivererRef().id().equals(d.id())) {
            throw new BusinessException("Cette commande ne vous est pas affectée.");
        }
        return transitionDeliverer(orderId, target);
    }

    @Override
    @Transactional
    public DeliveryOrder deliver(Deliverer d, Long orderId, String receiver, String confirmationCode, String comment) {
        DeliveryOrder o = get(orderId);
        if (o.delivererRef() == null || !o.delivererRef().id().equals(d.id())) {
            throw new BusinessException("Cette commande ne vous est pas affectée.");
        }
        deliver(orderId, new DeliveryProofRequest(receiver, confirmationCode, comment));
        return get(orderId);
    }

    @Override
    @Transactional
    public DeliveryOrder cancel(User actor, Long orderId) {
        DeliveryOrder o = get(orderId);
        boolean isClient = o.clientRef() != null && o.clientRef().id().equals(actor.id());
        boolean isCompany = o.entrepriseRef() != null && o.entrepriseRef().id().equals(actor.id());
        if (!isClient && !isCompany) {
            throw new BusinessException("Action non autorisée sur cette commande.");
        }
        if (o.status() != OrderStatus.EN_ATTENTE && o.status() != OrderStatus.CONFIRMEE) {
            throw new BusinessException("Impossible d'annuler à ce stade.");
        }
        cancel(orderId);
        return get(orderId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrackingResponse> tracking(Long id) {
        get(id);
        return trackingEventRepository.findByOrderIdOrderByHappenedAtAsc(id).stream()
                .map(TrackingResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrackingEvent> trackingEntities(Long id) {
        get(id);
        return trackingEventRepository.findByOrderIdOrderByHappenedAtAsc(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> myOrders(User user) {
        if (user == null) {
            return List.of();
        }
        UserRole role = user.role() == null ? UserRole.USER : user.role();
        List<DeliveryOrder> orders = switch (role) {
            case CLIENT -> repository.findByClientRefIdOrderByIdDesc(user.id());
            case ENTREPRISE -> repository.findByEntrepriseRefIdOrderByIdDesc(user.id());
            case LIVREUR -> delivererRepository.findByUserRefId(user.id())
                    .map(d -> repository.findByDelivererRefIdOrderByIdDesc(d.id()))
                    .orElse(List.of());
            default -> repository.findAll().stream()
                    .sorted(Comparator.comparingLong(DeliveryOrder::id).reversed())
                    .toList();
        };
        return OrderMapper.toResponseList(orders);
    }

    @Override
    @Transactional
    public OrderResponse assign(Long id) {
        DeliveryOrder o = get(id);
        if (o.status() != OrderStatus.CREEE) {
            throw new InvalidOperationException("Seules les commandes créées peuvent être affectées");
        }
        Deliverer chosen = assignmentService.bestDeliverer(o);
        if (chosen == null) {
            throw new ConflictException("Aucun livreur disponible pour le moment");
        }
        o.setDelivererRef(chosen);
        reserveDeliverer(chosen);
        OrderStatus from = o.status();
        DeliveryOrder saved = repository.save(o.withStatus(OrderStatus.ASSIGNEE));
        log(saved, from, OrderStatus.ASSIGNEE, "Affecté à " + chosen.fullName());
        return OrderMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public DeliveryOrder assignTo(Long orderId, Long delivererId) {
        DeliveryOrder o = get(orderId);
        if (o.status() != OrderStatus.CREEE && o.status() != OrderStatus.EN_ATTENTE
                && o.status() != OrderStatus.CONFIRMEE) {
            throw new BusinessException("Cette commande est déjà affectée ou clôturée.");
        }
        Deliverer chosen = delivererRepository.findById(delivererId)
                .orElseThrow(() -> new ResourceNotFoundException("Livreur inconnu."));
        if (!chosen.isActive()) {
            throw new BusinessException("Ce livreur est inactif.");
        }
        if (!assignmentService.canTransport(chosen, o)) {
            throw new BusinessException("Ce livreur ne peut pas transporter ce colis (capacité insuffisante).");
        }
        o.setDelivererRef(chosen);
        reserveDeliverer(chosen);
        OrderStatus from = o.status();
        DeliveryOrder saved = repository.save(o.withStatus(OrderStatus.ASSIGNEE));
        log(saved, from, OrderStatus.ASSIGNEE, "Affecté à " + chosen.fullName() + " (dispatch)");
        return saved;
    }

    @Override
    @Transactional
    public OrderResponse pickup(Long id) {
        DeliveryOrder o = get(id);
        requireStatus(o, OrderStatus.ASSIGNEE, "La commande doit être affectée");
        OrderStatus from = o.status();
        DeliveryOrder saved = repository.save(o.withStatus(OrderStatus.PRISE_EN_CHARGE));
        log(saved, from, OrderStatus.PRISE_EN_CHARGE, "Colis pris en charge");
        return OrderMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public OrderResponse start(Long id) {
        DeliveryOrder o = get(id);
        requireStatus(o, OrderStatus.PRISE_EN_CHARGE, "Le colis doit être pris en charge");
        OrderStatus from = o.status();
        DeliveryOrder saved = repository.save(o.withStatus(OrderStatus.EN_TRANSIT));
        if (saved.departedAt() == null) {
            saved.markDeparted(LocalDateTime.now());
        }
        log(saved, from, OrderStatus.EN_TRANSIT, "Départ en livraison");
        return OrderMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public OrderResponse transition(Long id, OrderStatus target) {
        DeliveryOrder o = get(id);
        if (target == null) {
            throw new InvalidOperationException("Le statut cible est obligatoire");
        }
        if (target == OrderStatus.LIVREE) {
            throw new InvalidOperationException("Une preuve de livraison est obligatoire");
        }
        if (target == OrderStatus.CREEE || target == OrderStatus.EN_ATTENTE || target == OrderStatus.CONFIRMEE) {
            throw new InvalidOperationException("Transition invalide vers " + target);
        }
        if (o.status() == OrderStatus.LIVREE || o.status() == OrderStatus.ANNULEE) {
            throw new InvalidOperationException("Transition impossible depuis " + o.status());
        }
        if (!OrderStatusFlow.isTransitionAllowed(o.status(), target)) {
            throw new InvalidOperationException("Transition impossible de " + o.status() + " vers " + target);
        }
        OrderStatus from = o.status();
        DeliveryOrder saved = repository.save(o.withStatus(target));
        if (isActiveMission(from) && !isActiveMission(target)) {
            releaseDeliverer(saved.delivererRef());
        }
        if (target == OrderStatus.EN_TRANSIT && saved.departedAt() == null) {
            saved.markDeparted(LocalDateTime.now());
        }
        log(saved, from, target, "Transition vers " + target);
        return OrderMapper.toResponse(saved);
    }

    private static boolean isActiveMission(OrderStatus status) {
        return status == OrderStatus.ASSIGNEE || status == OrderStatus.PRISE_EN_CHARGE
                || status == OrderStatus.EN_TRANSIT || status == OrderStatus.ECHEC_LIVRAISON;
    }

    @Override
    @Transactional
    public DeliveryOrder transitionDeliverer(Long id, OrderStatus target) {
        DeliveryOrder o = get(id);
        if (target == null) {
            throw new InvalidOperationException("Le statut cible est obligatoire");
        }
        if (target == OrderStatus.LIVREE) {
            throw new InvalidOperationException("Une preuve de livraison est obligatoire");
        }
        if (!OrderStatusFlow.isDelivererTransitionAllowed(o.status(), target)) {
            throw new InvalidOperationException("Transition impossible de " + o.status() + " vers " + target);
        }
        OrderStatus from = o.status();
        DeliveryOrder saved = repository.save(o.withStatus(target));
        log(saved, from, target, "Transition vers " + target);
        return saved;
    }

    @Override
    @Transactional
    public void reserveDeliverer(Deliverer d) {
        d.setCurrentLoad(d.currentLoad() + 1);
        if (d.status() != DelivererStatus.PAUSE) {
            d.setStatus(!d.isActive() || d.currentLoad() >= d.maxCapacity()
                    ? DelivererStatus.INDISPONIBLE
                    : DelivererStatus.EN_LIVRAISON);
        }
        delivererRepository.save(d);
    }

    @Override
    @Transactional
    public void releaseDeliverer(Deliverer d) {
        if (d == null) {
            return;
        }
        d.setCurrentLoad(Math.max(0, d.currentLoad() - 1));
        if (d.status() != DelivererStatus.PAUSE) {
            if (!d.isActive() || d.currentLoad() >= d.maxCapacity()) {
                d.setStatus(DelivererStatus.INDISPONIBLE);
            } else if (d.currentLoad() > 0) {
                d.setStatus(DelivererStatus.EN_LIVRAISON);
            } else {
                d.setStatus(DelivererStatus.DISPONIBLE);
            }
        }
        delivererRepository.save(d);
    }

    @Override
    @Transactional
    public OrderResponse cancel(Long id) {
        DeliveryOrder o = get(id);
        if (o.status() == OrderStatus.LIVREE || o.status() == OrderStatus.ANNULEE) {
            throw new InvalidOperationException("Cette commande ne peut plus être annulée");
        }
        if (!OrderStatusFlow.isTransitionAllowed(o.status(), OrderStatus.ANNULEE)) {
            throw new InvalidOperationException("Impossible d'annuler à ce stade");
        }
        OrderStatus from = o.status();
        DeliveryOrder saved = repository.save(o.withStatus(OrderStatus.ANNULEE));
        releaseDeliverer(saved.delivererRef());
        log(saved, from, OrderStatus.ANNULEE, "Commande annulée");
        return OrderMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public OrderResponse deliver(Long id, DeliveryProofRequest proof) {
        DeliveryOrder o = get(id);
        if (o.status() != OrderStatus.EN_TRANSIT) {
            throw new BusinessException("La commande doit être en transit");
        }
        if (proof.receiver() == null || proof.receiver().isBlank()
                || proof.confirmationCode() == null || proof.confirmationCode().isBlank()) {
            throw new BusinessException("Le nom du réceptionnaire et le code de confirmation sont obligatoires");
        }
        if (o.confirmationCode() == null) {
            throw new BusinessException("Aucun code de confirmation n'est associé à cette commande");
        }
        if (!o.confirmationCode().equalsIgnoreCase(proof.confirmationCode().trim())) {
            throw new BusinessException("Code de confirmation incorrect");
        }
        DeliveryProof p = new DeliveryProof(null, proof.receiver(), proof.confirmationCode(), null, proof.comment());
        OrderStatus from = o.status();
        DeliveryOrder saved = repository.save(o.deliver(proof.receiver()).withProof(p));
        if (saved.arrivedAt() == null) {
            saved.markArrived(LocalDateTime.now());
            saved = repository.save(saved);
        }
        releaseDeliverer(saved.delivererRef());
        log(saved, from, OrderStatus.LIVREE, "Livré à " + proof.receiver());
        return OrderMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public long count() {
        return repository.count();
    }

    @Override
    @Transactional(readOnly = true)
    public long countByStatus(OrderStatus status) {
        return repository.countAllByStatus(status);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeliveryOrder> activeOrders() {
        return repository.findAll().stream()
                .filter(o -> o.status() != OrderStatus.LIVREE && o.status() != OrderStatus.ANNULEE)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<LiveMissionResponse> liveMissions() {
        return liveMissions(null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LiveMissionResponse> liveMissions(User actor) {
        return visibleOrders(actor).stream()
                .filter(o -> o.delivererRef() != null)
                .filter(o -> o.status() == OrderStatus.ASSIGNEE || o.status() == OrderStatus.PRISE_EN_CHARGE
                        || o.status() == OrderStatus.EN_TRANSIT)
                .filter(o -> o.pickupLat() != null && o.pickupLng() != null && o.deliveryLat() != null
                        && o.deliveryLng() != null)
                .map(this::toLiveMission)
                .toList();
    }

    /**
     * Le serveur ne renvoie que les missions visibles par l'acteur authentifié :
     * un client/une entreprise ne voit que ses missions, un livreur uniquement
     * celles qui lui sont affectées. Le personnel autorisé voit l'ensemble.
     */
    private List<DeliveryOrder> visibleOrders(User actor) {
        if (actor == null) {
            return repository.findAll();
        }
        UserRole role = actor.role() == null ? UserRole.USER : actor.role();
        return switch (role) {
            case ADMIN, MANAGER, OPERATOR -> repository.findAll();
            case CLIENT, USER -> repository.findByClientRefIdOrderByIdDesc(actor.id());
            case ENTREPRISE -> repository.findByEntrepriseRefIdOrderByIdDesc(actor.id());
            case LIVREUR -> delivererRepository.findByUserRefId(actor.id())
                    .map(deliverer -> repository.findByDelivererRefIdOrderByIdDesc(deliverer.id()))
                    .orElse(List.of());
            default -> List.of();
        };
    }

    private LiveMissionResponse toLiveMission(DeliveryOrder o) {
        TrackingEvent lastPosition = trackingEventRepository
                .findTop1ByOrderIdAndLatitudeIsNotNullAndLongitudeIsNotNullOrderByHappenedAtDesc(o.id())
                .orElse(null);
        return new LiveMissionResponse(
                o.id(),
                o.delivererRef().fullName(),
                o.delivererRef().zone(),
                o.delivererRef().vehicle(),
                o.status().name(),
                o.number(),
                o.pickupAddress(),
                o.deliveryAddress(),
                o.pickupLat(), o.pickupLng(),
                o.deliveryLat(), o.deliveryLng(),
                lastPosition == null ? null : lastPosition.latitude(),
                lastPosition == null ? null : lastPosition.longitude(),
                lastPosition == null ? null : lastPosition.happenedAt());
    }

    private void requireStatus(DeliveryOrder o, OrderStatus expected, String message) {
        if (o.status() != expected) {
            throw new BusinessException(message);
        }
    }

    private Specification<DeliveryOrder> specification(String search, OrderStatus status, OrderPriority priority,
            Long delivererId, String zone, Long clientId, Long companyId) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String like = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("client")), like),
                        cb.like(cb.lower(root.get("number")), like),
                        cb.like(cb.lower(root.get("pickupAddress")), like),
                        cb.like(cb.lower(root.get("deliveryAddress")), like)));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (priority != null) {
                predicates.add(cb.equal(root.get("priority"), priority));
            }
            if (zone != null && !zone.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("zone")), "%" + zone.toLowerCase() + "%"));
            }
            if (delivererId != null) {
                predicates.add(cb.equal(root.get("delivererRef").get("id"), delivererId));
            }
            if (clientId != null) {
                predicates.add(cb.equal(root.get("clientRef").get("id"), clientId));
            }
            if (companyId != null) {
                predicates.add(cb.equal(root.get("entrepriseRef").get("id"), companyId));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private void log(DeliveryOrder o, OrderStatus from, OrderStatus to, String comment) {
        trackingEventRepository.save(new TrackingEvent(o, from, to, comment));
    }

    private DeliveryOrder get(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Commande inconnue: " + id));
    }
}