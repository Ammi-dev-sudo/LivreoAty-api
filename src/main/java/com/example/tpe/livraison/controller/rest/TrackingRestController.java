package com.example.tpe.livraison.controller.rest;

import com.example.tpe.livraison.dto.response.LiveMissionResponse;
import com.example.tpe.livraison.entity.Deliverer;
import com.example.tpe.livraison.entity.User;
import com.example.tpe.livraison.service.DelivererService;
import com.example.tpe.livraison.service.DeliveryService;
import com.example.tpe.livraison.service.TrackingService;
import com.example.tpe.livraison.service.UserService;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tracking")
public class TrackingRestController {

    private final DeliveryService deliveryService;
    private final TrackingService trackingService;
    private final DelivererService delivererService;
    private final UserService userService;

    public TrackingRestController(DeliveryService deliveryService, TrackingService trackingService,
            DelivererService delivererService, UserService userService) {
        this.deliveryService = deliveryService;
        this.trackingService = trackingService;
        this.delivererService = delivererService;
        this.userService = userService;
    }

    @GetMapping("/live")
    public List<LiveMissionResponse> live(Authentication auth) {
        return deliveryService.liveMissions(currentUser(auth));
    }

    @PostMapping("/{orderId}/departed")
    public void departed(@PathVariable Long orderId, Authentication auth) {
        trackingService.markDeparted(orderId, currentDeliverer(auth));
    }

    @PostMapping("/{orderId}/arrived")
    public void arrived(@PathVariable Long orderId, Authentication auth) {
        trackingService.markArrived(orderId, currentDeliverer(auth));
    }

    @PostMapping("/{orderId}/position")
    public void position(@PathVariable Long orderId, @RequestBody PositionRequest body, Authentication auth) {
        trackingService.recordPosition(orderId, currentDeliverer(auth), body.latitude(), body.longitude());
    }

    private User currentUser(Authentication auth) {
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return null;
        }
        return userService.findByEmail(auth.getName());
    }

    private Deliverer currentDeliverer(Authentication auth) {
        return delivererService.findByUserEmail(auth == null ? null : auth.getName());
    }

    public record PositionRequest(Double latitude, Double longitude) {
    }
}
