package com.example.shop.service;

import com.example.shop.dto.ApiDtos.*;
import com.example.shop.exception.ResourceNotFoundException;
import com.example.shop.model.*;
import com.example.shop.repository.*;
import com.example.shop.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository users;
    private final RoleRepository roles;
    private final CartRepository carts;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmail(email)) throw new IllegalArgumentException("Email is already registered");
        Role role = roles.findByName(RoleName.CUSTOMER)
                .orElseThrow(() -> new IllegalStateException("Customer role is not configured"));
        User user = new User();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPassword(encoder.encode(request.password()));
        user.setRole(role);
        users.save(user);
        Cart cart = new Cart();
        cart.setUser(user);
        carts.save(cart);
        return authResponse(user);
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, request.password()));
        User user = users.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return authResponse(user);
    }

    private AuthResponse authResponse(User user) {
        return new AuthResponse(jwtService.generateToken(user), "Bearer", user.getId(), user.getName(),
                user.getEmail(), user.getRole().getName().name());
    }
}
