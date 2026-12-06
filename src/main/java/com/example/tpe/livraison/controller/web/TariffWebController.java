package com.example.tpe.livraison.controller.web;

import com.example.tpe.livraison.dto.request.TariffRequest;
import com.example.tpe.livraison.entity.User;
import com.example.tpe.livraison.exception.BusinessException;
import com.example.tpe.livraison.service.PricingService;
import com.example.tpe.livraison.service.UserService;
import jakarta.validation.Valid;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class TariffWebController {

    private final PricingService pricingService;
    private final UserService userService;

    public TariffWebController(PricingService pricingService, UserService userService) {
        this.pricingService = pricingService;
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

    @GetMapping("/livraison/tarifs")
    public String tariffs(Model model) {
        model.addAttribute("tariff", pricingService.current());
        model.addAttribute("zoneSurchargesText", formatZoneSurcharges(pricingService.current().zoneSurcharges()));
        return "livraison/tarifs";
    }

    @PostMapping("/livraison/tarifs")
    public String update(@Valid TariffRequest request, BindingResult binding, Model model,
            @RequestParam(name = "zoneSurchargesText", required = false) String zoneSurchargesText) {
        if (binding.hasErrors()) {
            return renderError(model, zoneSurchargesText, "Veuillez saisir des valeurs valides.");
        }
        Map<String, Double> grid;
        try {
            grid = parseZoneSurcharges(zoneSurchargesText);
        } catch (IllegalArgumentException ex) {
            return renderError(model, zoneSurchargesText, ex.getMessage());
        }
        try {
            pricingService.update(new TariffRequest(request.baseFare(), request.pricePerKm(), request.pricePerKg(),
                    request.pricePerVolume(), request.urgentMultiplier(), request.roadFactor(),
                    request.zoneSurchargePercent(), grid));
        } catch (BusinessException ex) {
            return renderError(model, zoneSurchargesText, ex.getMessage());
        }
        return "redirect:/livraison/tarifs?saved=true";
    }

    private String renderError(Model model, String zoneSurchargesText, String message) {
        model.addAttribute("tariff", pricingService.current());
        model.addAttribute("zoneSurchargesText", zoneSurchargesText == null ? "" : zoneSurchargesText);
        model.addAttribute("error", message);
        return "livraison/tarifs";
    }

    private Map<String, Double> parseZoneSurcharges(String text) {
        Map<String, Double> grid = new LinkedHashMap<>();
        if (text == null) {
            return grid;
        }
        int lineNumber = 0;
        for (String line : text.split("\\R")) {
            lineNumber++;
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            int separator = trimmed.lastIndexOf('=');
            if (separator <= 0 || separator == trimmed.length() - 1) {
                throw new IllegalArgumentException(
                        "Ligne " + lineNumber + " invalide : utilisez le format ZONE=pourcentage.");
            }
            String zone = trimmed.substring(0, separator).trim();
            if (zone.isEmpty()) {
                throw new IllegalArgumentException("Ligne " + lineNumber + " : le nom de zone est obligatoire.");
            }
            double percent;
            try {
                percent = Double.parseDouble(trimmed.substring(separator + 1).trim());
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Ligne " + lineNumber + " : pourcentage invalide.");
            }
            if (percent < 0) {
                throw new IllegalArgumentException(
                        "Ligne " + lineNumber + " : le pourcentage doit etre positif.");
            }
            grid.put(zone, percent);
        }
        return grid;
    }

    private String formatZoneSurcharges(Map<String, Double> zoneSurcharges) {
        if (zoneSurcharges == null || zoneSurcharges.isEmpty()) {
            return "";
        }
        return zoneSurcharges.entrySet().stream()
                .filter(entry -> entry.getValue() != null)
                .map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(Collectors.joining("\n"));
    }
}
