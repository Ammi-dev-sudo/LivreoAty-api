package com.example.tpe.livraison.service.impl;

import com.example.tpe.livraison.dto.request.RegistrationRequest;
import com.example.tpe.livraison.entity.User;
import com.example.tpe.livraison.entity.UserRole;
import com.example.tpe.livraison.entity.UserType;
import com.example.tpe.livraison.exception.BusinessException;
import com.example.tpe.livraison.exception.ConflictException;
import com.example.tpe.livraison.repository.UserRepository;
import com.example.tpe.livraison.service.UserService;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(UserRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public User register(RegistrationRequest r) {
        if (repository.existsByEmail(r.email())) {
            throw new ConflictException("Un compte existe déjà avec cette adresse e-mail.");
        }
        if (repository.existsByPhone(r.phone())) {
            throw new ConflictException("Un compte existe déjà avec ce numéro de téléphone.");
        }
        UserRole role = r.role();
        if (role != UserRole.CLIENT && role != UserRole.ENTREPRISE) {
            throw new BusinessException("Type de compte non autorisé.");
        }
        if (role == UserRole.ENTREPRISE && (r.company() == null || r.company().isBlank())) {
            throw new BusinessException("Une entreprise doit fournir un nom.");
        }
        UserType userType = role == UserRole.ENTREPRISE ? UserType.ENTREPRISE : UserType.PARTICULIER;
        return repository.save(new User(null, r.firstName(), r.lastName(), r.email(), r.phone(),
                r.company(), userType, true, LocalDateTime.now(), passwordEncoder.encode(r.password()), role));
    }

    @Override
    @Transactional(readOnly = true)
    public List<User> listAll() {
        return repository.findAll().stream()
                .sorted(Comparator.comparing(User::role).thenComparing(User::fullName))
                .toList();
    }

    @Override
    @Transactional
    public User updateRole(Long userId, UserRole role) {
        User user = repository.findById(userId)
                .orElseThrow(() -> new BusinessException("Utilisateur inconnu: " + userId));
        if (role == null) {
            throw new BusinessException("Le rôle est obligatoire.");
        }
        user.setRole(role);
        return repository.save(user);
    }

    @Override
    @Transactional
    public User setActive(Long userId, boolean active) {
        User user = repository.findById(userId)
                .orElseThrow(() -> new BusinessException("Utilisateur inconnu: " + userId));
        user.setActive(active);
        return repository.save(user);
    }

    @Override
    @Transactional(readOnly = true)
    public User findByEmail(String email) {
        if (email == null) {
            return null;
        }
        return repository.findByEmail(email).orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<User> listActiveByRole(UserRole role) {
        return repository.findByRoleAndActiveTrue(role);
    }

    @Override
    @Transactional(readOnly = true)
    public long countActive() {
        return repository.countByActiveTrue();
    }
}
