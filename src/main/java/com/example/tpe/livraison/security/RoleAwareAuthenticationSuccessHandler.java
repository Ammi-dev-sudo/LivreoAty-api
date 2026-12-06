package com.example.tpe.livraison.security;

import com.example.tpe.livraison.entity.User;
import com.example.tpe.livraison.entity.UserRole;
import com.example.tpe.livraison.repository.UserRepository;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;

public class RoleAwareAuthenticationSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    private final UserRepository userRepository;

    public RoleAwareAuthenticationSuccessHandler(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
            Authentication authentication) throws ServletException, IOException {
        String selected = request.getParameter("roleType");
        User user = userRepository.findByEmail(authentication.getName()).orElse(null);
        UserRole actual = user == null ? null : user.role();
        UserRole wanted = map(selected);

        if (wanted != null && (actual == null || actual != wanted)) {
            SecurityContextHolder.clearContext();
            request.getSession().invalidate();
            response.sendRedirect(request.getContextPath() + "/login?roleerror=true");
            return;
        }

        String target = user == null || user.role() == null ? "/livraison" : switch (user.role()) {
            case CLIENT -> "/app/client";
            case ENTREPRISE -> "/app/entreprise";
            case LIVREUR -> "/app/livreur";
            default -> "/livraison";
        };
        setDefaultTargetUrl(target);
        super.onAuthenticationSuccess(request, response, authentication);
    }

    private UserRole map(String selected) {
        if (selected == null)
            return null;
        return switch (selected.toLowerCase().trim()) {
            case "client" -> UserRole.CLIENT;
            case "entreprise", "company" -> UserRole.ENTREPRISE;
            case "livreur", "deliverer" -> UserRole.LIVREUR;
            case "admin", "gestion" -> null;
            case "manager" -> UserRole.MANAGER;
            case "operateur", "operator" -> UserRole.OPERATOR;
            case "user", "utilisateur" -> UserRole.USER;
            default -> null;
        };
    }
}