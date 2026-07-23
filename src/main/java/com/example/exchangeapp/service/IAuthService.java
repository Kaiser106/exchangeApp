package com.example.exchangeapp.service;

import com.example.exchangeapp.dto.request.LoginRequest;
import com.example.exchangeapp.dto.request.RegisterRequest;
import com.example.exchangeapp.dto.response.AuthResponse;
import com.example.exchangeapp.dto.response.DataResult;

public interface IAuthService {
    DataResult<AuthResponse> register(RegisterRequest request);
    DataResult<AuthResponse> login(LoginRequest request);
}