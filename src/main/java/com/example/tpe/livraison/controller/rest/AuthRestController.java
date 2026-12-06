package com.example.tpe.livraison.controller.rest;

import com.example.tpe.livraison.entity.User;
import com.example.tpe.livraison.exception.ResourceNotFoundException;
import com.example.tpe.livraison.service.UserService;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins="http://localhost:4200/")
public class AuthRestController {

    private final UserService userService;

    public AuthRestController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public Map<String, Object> me(Authentication authentication) {
        User user = userService.findByEmail(authentication.getName());
        if (user == null) {
            throw new ResourceNotFoundException("Utilisateur introuvable");
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", user.id());
        body.put("email", user.email());
        body.put("firstName", user.firstName());
        body.put("lastName", user.lastName());
        body.put("fullName", user.fullName());
        body.put("company", user.company());
        body.put("role", user.role() == null ? null : user.role().name());
        body.put("userType", user.userType() == null ? null : user.userType().name());
        body.put("active", user.isActive());
        body.put("authorities", authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).toList());
        return body;
    }
}
