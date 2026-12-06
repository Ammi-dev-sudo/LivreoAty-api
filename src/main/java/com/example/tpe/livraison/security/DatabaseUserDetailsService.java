package com.example.tpe.livraison.security;

import com.example.tpe.livraison.entity.User;
import com.example.tpe.livraison.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DatabaseUserDetailsService implements UserDetailsService {

    private final UserRepository repository;

    public DatabaseUserDetailsService(UserRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = repository.findByEmail(username)
                .orElseThrow(() -> new UsernameNotFoundException("Utilisateur inconnu: " + username));
        if (user.password() == null)
            throw new UsernameNotFoundException("Aucun mot de passe défini pour: " + username);
        return org.springframework.security.core.userdetails.User.withUsername(user.email())
                .password(user.password())
                .roles(user.role() == null ? "USER" : user.role().name())
                .disabled(!user.isActive())
                .build();
    }
}