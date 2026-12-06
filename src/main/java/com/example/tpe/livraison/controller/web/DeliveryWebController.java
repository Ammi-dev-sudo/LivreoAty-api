package com.example.tpe.livraison.controller.web;

import com.example.tpe.livraison.dto.request.RegistrationRequest;
import com.example.tpe.livraison.dto.response.DashboardStats;
import com.example.tpe.livraison.dto.response.OrderResponse;
import com.example.tpe.livraison.dto.response.PageResponse;
import com.example.tpe.livraison.entity.OrderPriority;
import com.example.tpe.livraison.entity.OrderStatus;
import com.example.tpe.livraison.entity.User;
import com.example.tpe.livraison.exception.BusinessException;
import com.example.tpe.livraison.service.DashboardService;
import com.example.tpe.livraison.service.DelivererService;
import com.example.tpe.livraison.service.DeliveryService;
import com.example.tpe.livraison.service.IncidentService;
import com.example.tpe.livraison.service.StatisticsService;
import com.example.tpe.livraison.service.TrackingService;
import com.example.tpe.livraison.service.UserService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class DeliveryWebController {
    private final DeliveryService service;
    private final DelivererService delivererService;
    private final UserService userService;
    private final IncidentService incidentService;
    private final StatisticsService statisticsService;
    private final TrackingService trackingService;
    private final DashboardService dashboardService;

    public DeliveryWebController(DeliveryService service, DelivererService delivererService,
            UserService userService, IncidentService incidentService, StatisticsService statisticsService,
            TrackingService trackingService, DashboardService dashboardService) {
        this.service = service;
        this.delivererService = delivererService;
        this.userService = userService;
        this.incidentService = incidentService;
        this.statisticsService = statisticsService;
        this.trackingService = trackingService;
        this.dashboardService = dashboardService;
    }

    @ModelAttribute("currentUser")
    public User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return null;
        }
        return userService.findByEmail(auth.getName());
    }

    @GetMapping({ "/", "/livraison" })
    public String dashboard(Model model) {
        DashboardStats stats = dashboardService.load();
        model.addAttribute("orders", service.list(null, null, null, null, null, 0, 6, "id", "desc").content());
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("todayCount", stats.todayCount());
        model.addAttribute("todayDelta", stats.todayDelta());
        model.addAttribute("inProgress", stats.inProgress());
        model.addAttribute("successRate", stats.successRate());
        model.addAttribute("delivered", stats.delivered());
        model.addAttribute("revenue", stats.revenue());
        model.addAttribute("onTimeRate", stats.onTimeRate());
        model.addAttribute("fleetUsage", stats.fleetUsage());
        model.addAttribute("openIncidents", stats.openIncidents());
        model.addAttribute("pendingValidation", stats.pendingValidation());
        model.addAttribute("weekly", stats.weekly());
        model.addAttribute("chartMax", stats.chartMax());
        model.addAttribute("recentEvents", trackingService.latestEvents(5));
        return "livraison/dashboard";
    }

    @GetMapping("/login")
    public String login() { return "livraison/login"; }

    @GetMapping("/inscription")
    public String registration(Model model) {
        return "livraison/inscription";
    }

    @PostMapping("/inscription")
    public String register(@Valid RegistrationRequest request, BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            model.addAttribute("error", "Veuillez corriger les champs du formulaire.");
            return "livraison/inscription";
        }
        try {
            userService.register(request);
            return "redirect:/inscription/success";
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            return "livraison/inscription";
        }
    }

    @GetMapping("/inscription/success")
    public String registrationSuccess(Model model) {
        model.addAttribute("registered", true);
        return "livraison/login";
    }

    @GetMapping("/livraison/commandes")
    public String orders(@RequestParam(required = false) String search,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) OrderPriority priority,
            @RequestParam(required = false) Long delivererId,
            @RequestParam(required = false) String zone,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir, Model model) {
        PageResponse<OrderResponse> result = service.list(search, status, priority, delivererId, zone, page, size,
                sortBy, sortDir);
        model.addAttribute("orders", result.content());
        model.addAttribute("page", result);
        model.addAttribute("search", search == null ? "" : search);
        model.addAttribute("status", status);
        model.addAttribute("priority", priority);
        model.addAttribute("delivererId", delivererId);
        model.addAttribute("zone", zone == null ? "" : zone);
        model.addAttribute("sortBy", sortBy);
        model.addAttribute("sortDir", sortDir);
        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("priorities", OrderPriority.values());
        model.addAttribute("deliverers", delivererService.all());
        model.addAttribute("totalOrders", service.count());
        model.addAttribute("toAssign", service.countByStatus(OrderStatus.CREEE));
        model.addAttribute("inTransit", service.countByStatus(OrderStatus.EN_TRANSIT));
        model.addAttribute("delivered", service.countByStatus(OrderStatus.LIVREE));
        return "livraison/commandes";
    }

    @GetMapping("/livraison/livreurs")
    public String deliverers(Model model) {
        model.addAttribute("deliverers", delivererService.all());
        model.addAttribute("activeDeliverers", delivererService.countActive());
        model.addAttribute("availableDeliverers",
                delivererService.countByStatus(com.example.tpe.livraison.entity.DelivererStatus.DISPONIBLE));
        model.addAttribute("inDeliveryCount",
                delivererService.countByStatus(com.example.tpe.livraison.entity.DelivererStatus.EN_LIVRAISON));
        return "livraison/livreurs";
    }

    @GetMapping("/livraison/clients")
    public String clients(Model model) {
        model.addAttribute("clients", userService.listAll());
        model.addAttribute("activeClients", userService.countActive());
        return "livraison/clients";
    }

    @GetMapping("/livraison/incidents")
    public String incidents(Model model) {
        model.addAttribute("incidents", incidentService.recent());
        model.addAttribute("openIncidents", incidentService.countOpen());
        return "livraison/incidents";
    }

    @GetMapping("/livraison/historique")
    public String history(Model model) {
        model.addAttribute("events", trackingService.latestEvents(100));
        return "livraison/historique";
    }

    @GetMapping("/livraison/suivi")
    public String tracking(Model model) {
        model.addAttribute("activeOrders", service.activeOrders());
        model.addAttribute("deliverers", delivererService.all());
        model.addAttribute("createdCount", service.countByStatus(OrderStatus.CREEE));
        model.addAttribute("inTransitCount", service.countByStatus(OrderStatus.EN_TRANSIT));
        model.addAttribute("deliveredCount", service.countByStatus(OrderStatus.LIVREE));
        return "livraison/suivi";
    }

    @GetMapping("/livraison/statistiques")
    public String statistics(
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate from,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate to,
            @RequestParam(required = false) Long delivererId,
            @RequestParam(required = false) String zone,
            @RequestParam(required = false) com.example.tpe.livraison.util.StatisticsPeriod period, Model model) {
        LocalDate reference = LocalDate.now();
        LocalDate effectiveFrom = com.example.tpe.livraison.util.StatisticsPeriod.resolveFrom(period, from, reference);
        LocalDate effectiveTo = com.example.tpe.livraison.util.StatisticsPeriod.resolveTo(period, to, reference);
        model.addAttribute("stats", statisticsService.compute(effectiveFrom, effectiveTo, delivererId, zone));
        model.addAttribute("deliverers", delivererService.all());
        model.addAttribute("from", effectiveFrom);
        model.addAttribute("to", effectiveTo);
        model.addAttribute("delivererId", delivererId);
        model.addAttribute("zone", zone == null ? "" : zone);
        model.addAttribute("period", period);
        return "livraison/statistiques";
    }

    @GetMapping("/livraison/affectation")
    public String assignment(Model model) {
        List<OrderResponse> toAssign = service
                .list(null, null, null, null, null, 0, 1000, "id", "desc").content().stream()
                .filter(o -> o.status() == OrderStatus.CREEE || o.status() == OrderStatus.EN_ATTENTE
                        || o.status() == OrderStatus.CONFIRMEE)
                .toList();
        model.addAttribute("orders", toAssign);
        model.addAttribute("deliverers", delivererService.all());
        return "livraison/affectation";
    }

    @PostMapping("/livraison/affectation/{id}/assign")
    public String assignDeliverer(@PathVariable Long id, @RequestParam Long delivererId,
            org.springframework.web.servlet.mvc.support.RedirectAttributes redirect) {
        try {
            service.assignTo(id, delivererId);
            redirect.addFlashAttribute("flashSuccess", "Commande affectée au livreur choisi.");
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("flashError", ex.getMessage());
        }
        return "redirect:/livraison/affectation";
    }
}
