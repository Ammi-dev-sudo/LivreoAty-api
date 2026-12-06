package com.example.tpe.livraison.controller.web;

import com.example.tpe.livraison.entity.User;
import com.example.tpe.livraison.entity.UserRole;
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
@RequestMapping("/livraison/utilisateurs")
public class AdminUserController {

    private final UserService userService;

    public AdminUserController(UserService userService) {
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

    @GetMapping
    public String list(Model model) {
        model.addAttribute("users", userService.listAll());
        model.addAttribute("roles", UserRole.values());
        return "livraison/utilisateurs";
    }

    @PostMapping("/{id}/role")
    public String changeRole(@PathVariable Long id, @RequestParam UserRole role) {
        userService.updateRole(id, role);
        return "redirect:/livraison/utilisateurs?updated=true";
    }

    @PostMapping("/{id}/activer")
    public String toggleActive(@PathVariable Long id, @RequestParam boolean active) {
        userService.setActive(id, active);
        return "redirect:/livraison/utilisateurs";
    }
}
