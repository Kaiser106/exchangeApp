package com.example.exchangeapp.controller;

import com.example.exchangeapp.dto.request.LoginRequest;
import com.example.exchangeapp.dto.request.RegisterRequest;
import com.example.exchangeapp.dto.response.AuthResponse;
import com.example.exchangeapp.dto.response.DataResult;
import com.example.exchangeapp.service.IAuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class AuthController {

    private final IAuthService authService;

    @PostMapping("/register")
    public ResponseEntity<DataResult<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
            return ResponseEntity.ok(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<DataResult<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }
}