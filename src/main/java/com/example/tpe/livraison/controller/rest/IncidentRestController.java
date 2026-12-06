package com.example.tpe.livraison.controller.rest;

import com.example.tpe.livraison.dto.request.CreateIncidentRequest;
import com.example.tpe.livraison.dto.response.IncidentResponse;
import com.example.tpe.livraison.dto.response.PageResponse;
import com.example.tpe.livraison.entity.Deliverer;
import com.example.tpe.livraison.entity.IncidentPriority;
import com.example.tpe.livraison.entity.IncidentStatus;
import com.example.tpe.livraison.entity.IncidentType;
import com.example.tpe.livraison.service.DelivererService;
import com.example.tpe.livraison.service.IncidentService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class IncidentRestController {

    private final IncidentService incidentService;
    private final DelivererService delivererService;

    public IncidentRestController(IncidentService incidentService, DelivererService delivererService) {
        this.incidentService = incidentService;
        this.delivererService = delivererService;
    }

    @GetMapping("/orders/{orderId}/incidents")
    public List<IncidentResponse> byOrder(@PathVariable Long orderId) {
        return incidentService.listByOrder(orderId);
    }

    @PostMapping("/orders/{orderId}/incidents")
    public ResponseEntity<IncidentResponse> create(@PathVariable Long orderId,
            @Valid @RequestBody CreateIncidentRequest request, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(incidentService.create(orderId, currentDeliverer(auth), request));
    }

    @GetMapping("/incidents")
    public PageResponse<IncidentResponse> recent(
            @RequestParam(required = false) Long orderId,
            @RequestParam(required = false) Long delivererId,
            @RequestParam(required = false) IncidentStatus status,
            @RequestParam(required = false) IncidentType type,
            @RequestParam(required = false) IncidentPriority priority,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "happenedAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        return incidentService.search(orderId, delivererId, status, type, priority, from, to, page, size, sortBy,
                sortDir);
    }

    @PostMapping("/incidents/{id}/resolve")
    public IncidentResponse resolve(@PathVariable Long id,
            @RequestBody(required = false) ResolveIncidentRequest body) {
        String resolution = body == null ? null : body.resolution();
        return incidentService.resolve(id, resolution);
    }

    private Deliverer currentDeliverer(Authentication auth) {
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return null;
        }
        return delivererService.findByUserEmail(auth.getName());
    }

    public record ResolveIncidentRequest(String resolution) {
    }
}
