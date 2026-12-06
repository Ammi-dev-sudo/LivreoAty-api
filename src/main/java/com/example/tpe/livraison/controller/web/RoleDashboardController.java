package com.example.tpe.livraison.controller.web;

import com.example.tpe.livraison.dto.request.CreateDeliveryRequest;
import com.example.tpe.livraison.entity.Bid;
import com.example.tpe.livraison.entity.Deliverer;
import com.example.tpe.livraison.entity.DeliveryOrder;
import com.example.tpe.livraison.entity.OrderStatus;
import com.example.tpe.livraison.entity.User;
import com.example.tpe.livraison.entity.UserRole;
import com.example.tpe.livraison.exception.BusinessException;
import com.example.tpe.livraison.service.DelivererService;
import com.example.tpe.livraison.service.DeliveryService;
import com.example.tpe.livraison.service.IncidentService;
import com.example.tpe.livraison.service.UserService;
import com.example.tpe.livraison.util.DeliveryPoint;
import jakarta.validation.Valid;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/app")
public class RoleDashboardController {

    private final DeliveryService service;
    private final UserService userService;
    private final DelivererService delivererService;
    private final IncidentService incidentService;

    public RoleDashboardController(DeliveryService service, UserService userService, DelivererService delivererService,
            IncidentService incidentService) {
        this.service = service;
        this.userService = userService;
        this.delivererService = delivererService;
        this.incidentService = incidentService;
    }

    @ModelAttribute("points")
    public List<DeliveryPoint> deliveryPoints() {
        return DeliveryPoint.ALL;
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
        if (u == null)
            throw new BusinessException("Compte introuvable.");
        return u;
    }

    // ---------------- CLIENT ----------------

    @GetMapping("/client")
    public String clientDashboard(Model model) {
        User client = user();
        List<DeliveryOrder> orders = service.clientOrders(client);
        long delivered = orders.stream().filter(o -> o.status() == OrderStatus.LIVREE).count();
        double spent = orders.stream().filter(o -> o.status() == OrderStatus.LIVREE)
                .mapToDouble(DeliveryOrder::price).sum();
        model.addAttribute("orders", orders);
        model.addAttribute("delivered", delivered);
        model.addAttribute("spent", spent);
        model.addAttribute("companies", userService.listActiveByRole(UserRole.ENTREPRISE));
        return "livraison/client/dashboard";
    }

    @PostMapping("/client/commandes")
    public String createRequest(@Valid CreateDeliveryRequest r, BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            model.addAttribute("error", "Veuillez vérifier les informations de la demande.");
            return clientDashboard(model);
        }
        try {
            service.createRequest(user(), r);
            return "redirect:/app/client?created=true";
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            return clientDashboard(model);
        }
    }

    @GetMapping("/client/suivi/{id}")
    public String clientTracking(@PathVariable Long id, Model model) {
        DeliveryOrder o = service.getEntity(id);
        if (o.clientRef() == null || !o.clientRef().id().equals(user().id())) {
            throw new BusinessException("Commande introuvable.");
        }
        model.addAttribute("order", o);
        model.addAttribute("events", service.trackingEntities(id));
        return "livraison/client/suivi";
    }

    @PostMapping("/client/commandes/{id}/annuler")
    public String clientCancel(@PathVariable Long id) {
        service.cancel(user(), id);
        return "redirect:/app/client";
    }

    // ---------------- ENTREPRISE ----------------

    @GetMapping("/entreprise")
    public String entrepriseDashboard(Model model) {
        User company = user();
        List<DeliveryOrder> all = service.companyOrders(company);
        List<DeliveryOrder> pending = all.stream().filter(o -> o.status() == OrderStatus.EN_ATTENTE).toList();
        List<DeliveryOrder> toAssign = all.stream().filter(o -> o.status() == OrderStatus.CONFIRMEE).toList();
        List<DeliveryOrder> active = all.stream().filter(o -> o.status() != OrderStatus.LIVREE
                && o.status() != OrderStatus.ANNULEE && o.status() != OrderStatus.ECHEC_LIVRAISON).toList();
        long delivered = all.stream().filter(o -> o.status() == OrderStatus.LIVREE).count();
        double revenue = all.stream().filter(o -> o.status() == OrderStatus.LIVREE)
                .mapToDouble(DeliveryOrder::price).sum();
        Map<Long, List<Bid>> bidsByOrder = new LinkedHashMap<>();
        for (DeliveryOrder o : toAssign) {
            bidsByOrder.put(o.id(), service.bidsFor(o.id()));
        }
        model.addAttribute("pendingOrders", pending);
        model.addAttribute("toAssignOrders", toAssign);
        model.addAttribute("activeOrders", active);
        model.addAttribute("delivered", delivered);
        model.addAttribute("revenue", revenue);
        model.addAttribute("availableDeliverers", service.availableDeliverers());
        model.addAttribute("bidsByOrder", bidsByOrder);
        return "livraison/entreprise/dashboard";
    }

    @PostMapping("/entreprise/commandes/{id}/confirmer")
    public String confirm(@PathVariable Long id) {
        service.confirm(user(), id);
        return "redirect:/app/entreprise";
    }

    @PostMapping("/entreprise/commandes/{id}/choisir")
    public String acceptBid(@PathVariable Long id, @RequestParam Long bidId) {
        service.acceptBid(user(), id, bidId);
        return "redirect:/app/entreprise";
    }

    @GetMapping("/entreprise/suivi/{id}")
    public String entrepriseTracking(@PathVariable Long id, Model model) {
        DeliveryOrder o = service.getEntity(id);
        if (o.entrepriseRef() == null || !o.entrepriseRef().id().equals(user().id())) {
            throw new BusinessException("Commande introuvable.");
        }
        List<Bid> bids = service.bidsFor(id);
        model.addAttribute("order", o);
        model.addAttribute("bids", bids);
        model.addAttribute("events", service.trackingEntities(id));
        model.addAttribute("deliverers", service.availableDeliverers());
        return "livraison/entreprise/suivi";
    }

    @PostMapping("/entreprise/commandes/{id}/annuler")
    public String entrepriseCancel(@PathVariable Long id) {
        service.cancel(user(), id);
        return "redirect:/app/entreprise";
    }

    // ---------------- LIVREUR ----------------

    private Deliverer myDeliverer() {
        return delivererService.findEntityByUserId(user().id());
    }

    @GetMapping("/livreur")
    public String livreurDashboard(Model model) {
        Deliverer me = myDeliverer();
        List<DeliveryOrder> mine = service.delivererOrders(me);
        List<DeliveryOrder> history = service.delivererHistory(me);
        double earnings = history.stream().filter(o -> o.status() == OrderStatus.LIVREE)
                .mapToDouble(DeliveryOrder::price).sum();
        List<DeliveryOrder> openBids = service.openBidOrders(me);
        model.addAttribute("me", me);
        model.addAttribute("orders", mine);
        model.addAttribute("history", history);
        model.addAttribute("earnings", earnings);
        model.addAttribute("openBids", openBids);
        model.addAttribute("deliverers", List.of(me));
        return "livraison/livreur/dashboard";
    }

    @PostMapping("/livreur/commandes/{id}/proposer")
    public String propose(@PathVariable Long id, @RequestParam double prix) {
        service.proposeBid(myDeliverer(), id, prix);
        return "redirect:/app/livreur";
    }

    @GetMapping("/livreur/commande/{id}")
    public String livreurCommande(@PathVariable Long id, Model model) {
        DeliveryOrder o = service.getEntity(id);
        if (o.delivererRef() == null || !o.delivererRef().id().equals(myDeliverer().id())) {
            throw new BusinessException("Commande non affectée à votre profil.");
        }
        model.addAttribute("order", o);
        model.addAttribute("events", service.trackingEntities(id));
        model.addAttribute("incidentTypes", com.example.tpe.livraison.entity.IncidentType.values());
        model.addAttribute("incidentPriorities", com.example.tpe.livraison.entity.IncidentPriority.values());
        return "livraison/livreur/commande";
    }

    @PostMapping("/livreur/commande/{id}/transition")
    public String transition(@PathVariable Long id, @RequestParam OrderStatus target) {
        service.transitionDeliverer(myDeliverer(), id, target);
        return "redirect:/app/livreur/commande/" + id;
    }

    @PostMapping("/livreur/commande/{id}/livrer")
    public String livre(@PathVariable Long id, @RequestParam String receiver,
            @RequestParam String confirmationCode, @RequestParam(required = false) String comment) {
        service.deliver(myDeliverer(), id, receiver, confirmationCode, comment);
        return "redirect:/app/livreur";
    }

    @PostMapping("/livreur/commande/{id}/incident")
    public String signalIncident(@PathVariable Long id,
            @Valid com.example.tpe.livraison.dto.request.CreateIncidentRequest request) {
        incidentService.create(id, myDeliverer(), request);
        return "redirect:/app/livreur/commande/" + id;
    }
}
