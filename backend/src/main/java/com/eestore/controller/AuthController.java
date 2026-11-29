package com.eestore.controller;

import com.eestore.dto.Dtos.AuthResponse;
import com.eestore.dto.Dtos.LoginRequest;
import com.eestore.dto.Dtos.RegisterRequest;
import com.eestore.dto.Dtos.UpdateProfileRequest;
import com.eestore.dto.Dtos.UserProfileDto;
import com.eestore.service.IdentityService;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final IdentityService identityService;

    public AuthController(IdentityService identityService) {
        this.identityService = identityService;
    }

    @PostMapping("/register")
    public AuthResponse register(
            @RequestBody RegisterRequest request,
            @RequestHeader(value = "X-Guest-Key", required = false) String guestKey) {
        return identityService.register(request, guestKey);
    }

    @PostMapping("/login")
    public AuthResponse login(
            @RequestBody LoginRequest request,
            @RequestHeader(value = "X-Guest-Key", required = false) String guestKey) {
        return identityService.login(request, guestKey);
    }

    @PostMapping("/logout")
    public void logout(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        identityService.logout(AuthSupport.bearerToken(authorization));
    }

    @GetMapping("/me")
    public UserProfileDto me() {
        return identityService.getProfile(AuthSupport.requireUser());
    }

    @PutMapping("/me")
    public UserProfileDto updateMe(@RequestBody UpdateProfileRequest request) {
        return identityService.updateProfile(AuthSupport.requireUser(), request);
    }
}
