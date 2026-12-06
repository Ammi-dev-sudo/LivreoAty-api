package com.example.tpe.livraison.service;

import com.example.tpe.livraison.dto.request.RegistrationRequest;
import com.example.tpe.livraison.entity.User;
import com.example.tpe.livraison.entity.UserRole;
import java.util.List;

public interface UserService {

    User register(RegistrationRequest request);

    List<User> listAll();

    User updateRole(Long userId, UserRole role);

    User setActive(Long userId, boolean active);

    User findByEmail(String email);

    List<User> listActiveByRole(UserRole role);

    long countActive();
}
