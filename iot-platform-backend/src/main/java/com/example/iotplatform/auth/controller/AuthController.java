package com.example.iotplatform.auth.controller;

import com.example.iotplatform.auth.dto.CurrentUserResponse;
import com.example.iotplatform.auth.dto.LoginRequest;
import com.example.iotplatform.auth.dto.LoginResponse;
import com.example.iotplatform.auth.service.AuthService;
import com.example.iotplatform.common.ApiResponse;
import com.example.iotplatform.security.JwtAuthenticationFilter.LoginUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.success(authService.login(request));
    }

    @GetMapping("/me")
    public ApiResponse<CurrentUserResponse> me(@AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(authService.getCurrentUser(loginUser.userId()));
    }
}
