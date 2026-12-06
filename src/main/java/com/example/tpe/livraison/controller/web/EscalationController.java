package com.example.tpe.livraison.controller.web;

import com.example.tpe.livraison.entity.IncidentType;
import com.example.tpe.livraison.entity.User;
import com.example.tpe.livraison.exception.BusinessException;
import com.example.tpe.livraison.service.TrackingService;
import com.example.tpe.livraison.service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/livraison/escalades")
public class EscalationController {

    private final TrackingService trackingService;
    private final UserService userService;

    public EscalationController(TrackingService trackingService, UserService userService) {
        this.trackingService = trackingService;
        this.userService = userService;
    }

    @ModelAttribute("currentUser")
    public User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return null;
        }
        return userService.findByEmail(auth.getName());
    }

    private User user() {
        User u = currentUser();
        if (u == null) {
            throw new BusinessException("Compte introuvable.");
        }
        return u;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("escalations", trackingService.escalations());
        model.addAttribute("delaiMinutes", trackingService.thresholdMinutes());
        model.addAttribute("incidentTypes", IncidentType.values());
        return "livraison/escalades";
    }

    @PostMapping("/{id}/contact")
    public String contact(@PathVariable Long id, @RequestParam(required = false) IncidentType type,
            @RequestParam(required = false) String note) {
        trackingService.contactClient(id, user(), type, note);
        return "redirect:/livraison/escalades?contacted=true";
    }
}
