package com.exchangeApp.service;

import com.exchangeApp.dto.request.LoginRequest;
import com.exchangeApp.dto.request.RegisterRequest;
import com.exchangeApp.dto.response.AuthResponse;
import com.exchangeApp.dto.response.DataResult;

public interface IAuthService {
    DataResult<AuthResponse> register(RegisterRequest request);
    DataResult<AuthResponse> login(LoginRequest request);
}