package com.example.shop.controller;

import com.example.shop.dto.ApiDtos.UserResponse;
import com.example.shop.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Profile("backend")
public class AdminController {
    private final UserRepository users;

    @GetMapping
    public List<UserResponse> users() {
        return users.findAll().stream().map(user -> new UserResponse(user.getId(), user.getName(),
                user.getEmail(), user.getRole().getName().name(), user.getCreatedAt())).toList();
    }
}
