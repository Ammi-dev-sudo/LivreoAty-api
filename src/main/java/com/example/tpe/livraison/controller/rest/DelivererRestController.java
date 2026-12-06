package com.example.tpe.livraison.controller.rest;

import com.example.tpe.livraison.dto.request.CreateDelivererRequest;
import com.example.tpe.livraison.dto.request.UpdateDelivererRequest;
import com.example.tpe.livraison.dto.response.DelivererResponse;
import com.example.tpe.livraison.dto.response.PageResponse;
import com.example.tpe.livraison.entity.DelivererStatus;
import com.example.tpe.livraison.service.DelivererService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/deliverers")
public class DelivererRestController {

    private final DelivererService delivererService;

    public DelivererRestController(DelivererService delivererService) {
        this.delivererService = delivererService;
    }

    @GetMapping
    public PageResponse<DelivererResponse> all(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) DelivererStatus status,
            @RequestParam(required = false) String zone,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "lastName") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {
        return delivererService.search(search, status, zone, active, page, size, sortBy, sortDir);
    }

    @GetMapping("/available")
    public PageResponse<DelivererResponse> available(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String zone,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "lastName") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {
        return delivererService.search(search, DelivererStatus.DISPONIBLE, zone, true, page, size, sortBy, sortDir);
    }

    @GetMapping("/{id}")
    public DelivererResponse get(@PathVariable Long id) {
        return delivererService.getById(id);
    }

    @PostMapping
    public ResponseEntity<DelivererResponse> create(@Valid @RequestBody CreateDelivererRequest r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(delivererService.create(r));
    }

    @PutMapping("/{id}")
    public DelivererResponse update(@PathVariable Long id, @Valid @RequestBody UpdateDelivererRequest r) {
        return delivererService.update(id, r);
    }

    @DeleteMapping("/{id}")
    public DelivererResponse deactivate(@PathVariable Long id) {
        return delivererService.setActive(id, false);
    }

    @PostMapping("/{id}/reactivate")
    public DelivererResponse reactivate(@PathVariable Long id) {
        return delivererService.setActive(id, true);
    }
}
