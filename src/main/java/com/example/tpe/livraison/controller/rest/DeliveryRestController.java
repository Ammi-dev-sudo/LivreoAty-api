package com.example.tpe.livraison.controller.rest;

import com.example.tpe.livraison.dto.request.*;
import com.example.tpe.livraison.dto.response.OrderResponse;
import com.example.tpe.livraison.dto.response.PageResponse;
import com.example.tpe.livraison.dto.response.TrackingResponse;
import com.example.tpe.livraison.entity.Deliverer;
import com.example.tpe.livraison.entity.OrderPriority;
import com.example.tpe.livraison.entity.OrderStatus;
import com.example.tpe.livraison.entity.User;
import com.example.tpe.livraison.entity.UserRole;
import com.example.tpe.livraison.exception.BusinessException;
import com.example.tpe.livraison.mapper.OrderMapper;
import com.example.tpe.livraison.service.DeliveryService;
import com.example.tpe.livraison.service.DelivererService;
import com.example.tpe.livraison.service.UserService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class DeliveryRestController {
    private final DeliveryService service;
    private final UserService userService;
    private final DelivererService delivererService;

    public DeliveryRestController(DeliveryService service, UserService userService, DelivererService delivererService) {
        this.service = service;
        this.userService = userService;
        this.delivererService = delivererService;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> create(@Valid @RequestBody CreateOrderRequest r, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(withDefaultClient(r, auth), actor(auth)));
    }

    @GetMapping
    public PageResponse<OrderResponse> list(@RequestParam(required = false) String search,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) OrderPriority priority,
            @RequestParam(required = false) Long delivererId,
            @RequestParam(required = false) String zone,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir, Authentication auth) {
        Long clientId = null;
        Long companyId = null;
        User actor = actor(auth);
        if (actor != null) {
            UserRole role = actor.role() == null ? UserRole.USER : actor.role();
            if (role == UserRole.CLIENT) {
                clientId = actor.id();
            } else if (role == UserRole.ENTREPRISE) {
                companyId = actor.id();
            } else if (role == UserRole.LIVREUR) {
                com.example.tpe.livraison.entity.Deliverer deliverer = delivererService.findByUserEmail(actor.email());
                delivererId = deliverer == null ? -1L : deliverer.id();
            }
        }
        return service.list(search, status, priority, delivererId, zone, page, size, sortBy, sortDir, clientId,
                companyId);
    }

    @GetMapping("/mine")
    public PageResponse<OrderResponse> mine(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            Authentication auth) {
        Long clientId = null;
        Long companyId = null;
        Long delivererId = null;
        User actor = actor(auth);
        if (actor != null) {
            UserRole role = actor.role() == null ? UserRole.USER : actor.role();
            if (role == UserRole.CLIENT) {
                clientId = actor.id();
            } else if (role == UserRole.ENTREPRISE) {
                companyId = actor.id();
            } else if (role == UserRole.LIVREUR) {
                com.example.tpe.livraison.entity.Deliverer deliverer = delivererService.findByUserEmail(actor.email());
                delivererId = deliverer == null ? -1L : deliverer.id();
            }
        }
        return service.list(null, null, null, delivererId, null, page, size, sortBy, sortDir, clientId, companyId);
    }

    @GetMapping("/{id}")
    public OrderResponse get(@PathVariable Long id, Authentication auth) {
        OrderResponse order = service.getById(id);
        User actor = actor(auth);
        if (actor != null && !canAccess(actor, order)) {
            throw new BusinessException("Commande introuvable");
        }
        return order;
    }

    @GetMapping("/{id}/confirmation-code")
    public java.util.Map<String, String> confirmationCode(@PathVariable Long id, Authentication auth) {
        return java.util.Map.of("confirmationCode", service.confirmationCode(id, actor(auth)));
    }

    @GetMapping("/{id}/tracking")
    public List<TrackingResponse> tracking(@PathVariable Long id, Authentication auth) {
        OrderResponse order = service.getById(id);
        User actor = actor(auth);
        if (actor != null && !canAccess(actor, order)) {
            throw new BusinessException("Commande introuvable");
        }
        return service.tracking(id);
    }

    @PostMapping("/{id}/assign")
    public OrderResponse assign(@PathVariable Long id) {
        return service.assign(id);
    }

    @PostMapping("/{id}/pickup")
    public OrderResponse pickup(@PathVariable Long id, Authentication auth) {
        assertCanOperate(actor(auth), service.getById(id));
        return service.pickup(id);
    }

    @PostMapping("/{id}/start")
    public OrderResponse start(@PathVariable Long id, Authentication auth) {
        assertCanOperate(actor(auth), service.getById(id));
        return service.start(id);
    }

    @PostMapping("/{id}/cancel")
    public OrderResponse cancel(@PathVariable Long id, Authentication auth) {
        OrderResponse order = service.getById(id);
        User actor = actor(auth);
        if (actor != null && !canAccess(actor, order)) {
            throw new BusinessException("Commande introuvable");
        }
        return service.cancel(id);
    }

    @PostMapping("/{id}/deliver")
    public OrderResponse deliver(@PathVariable Long id, @Valid @RequestBody DeliveryProofRequest r, Authentication auth) {
        assertCanOperate(actor(auth), service.getById(id));
        return service.deliver(id, r);
    }

    @PostMapping("/{id}/{status}")
    public OrderResponse transition(@PathVariable Long id, @PathVariable OrderStatus status, Authentication auth) {
        User actor = actor(auth);
        assertCanOperate(actor, service.getById(id));
        if (actor != null && actor.role() == UserRole.LIVREUR) {
            Deliverer deliverer = delivererService.findByUserEmail(actor.email());
            return OrderMapper.toResponse(service.transitionDeliverer(deliverer, id, status));
        }
        return service.transition(id, status);
    }

    private CreateOrderRequest withDefaultClient(CreateOrderRequest r, Authentication auth) {
        User actor = actor(auth);
        String client = r.client() == null || r.client().isBlank()
                ? (actor != null ? actor.fullName() : null)
                : r.client();
        return new CreateOrderRequest(client, r.pickupAddress(), r.deliveryAddress(), r.weight(), r.distance(),
                r.volume(), r.priority(), r.zone(), r.description(), r.quantity(), r.fragile(), r.date(), r.time(),
                r.receiver(), r.pickupLat(), r.pickupLng(), r.deliveryLat(), r.deliveryLng());
    }

    private boolean canAccess(User actor, OrderResponse order) {
        UserRole role = actor.role() == null ? UserRole.USER : actor.role();
        return switch (role) {
            case CLIENT -> order.clientId() != null && order.clientId().equals(actor.id());
            case ENTREPRISE -> order.entrepriseId() != null && order.entrepriseId().equals(actor.id());
            case LIVREUR -> isOwnDeliverer(actor, order);
            case ADMIN, MANAGER, OPERATOR -> true;
            default -> false;
        };
    }

    private void assertCanOperate(User actor, OrderResponse order) {
        if (actor == null) {
            return;
        }
        UserRole role = actor.role() == null ? UserRole.USER : actor.role();
        boolean allowed = switch (role) {
            case ADMIN, MANAGER, OPERATOR -> true;
            case LIVREUR -> isOwnDeliverer(actor, order);
            default -> false;
        };
        if (!allowed) {
            throw new BusinessException("Cette commande ne vous est pas affectée");
        }
    }

    private boolean isOwnDeliverer(User actor, OrderResponse order) {
        if (order.delivererId() == null) {
            return false;
        }
        com.example.tpe.livraison.entity.Deliverer deliverer = delivererService.findByUserEmail(actor.email());
        return deliverer != null && order.delivererId().equals(deliverer.id());
    }

    private User actor(Authentication auth) {
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return null;
        }
        return userService.findByEmail(auth.getName());
    }
}