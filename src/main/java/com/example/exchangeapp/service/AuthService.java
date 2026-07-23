package com.example.exchangeapp.service;

import com.example.exchangeapp.constant.Messages;
import com.example.exchangeapp.dto.request.LoginRequest;
import com.example.exchangeapp.dto.request.RegisterRequest;
import com.example.exchangeapp.dto.response.AuthResponse;
import com.example.exchangeapp.dto.response.DataResult;
import com.example.exchangeapp.dto.response.SuccessDataResult;
import com.example.exchangeapp.entity.Role;
import com.example.exchangeapp.entity.User;
import com.example.exchangeapp.repository.IUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService implements IAuthService {

    private final IUserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    @Override
    public DataResult<AuthResponse> register(RegisterRequest request) {
        var user = User.builder()
                .username(request.getUsername()) // Güncellendi
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.USER)
                .build();

        repository.save(user);

        var jwtToken = jwtService.generateToken(user);
        AuthResponse authResponse = AuthResponse.builder().token(jwtToken).build();

        return new SuccessDataResult<>(authResponse, Messages.USER_REGISTERED_SUCCESS);
    }

    @Override
    public DataResult<AuthResponse> login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );

        var user = repository.findByEmail(request.getEmail()).orElseThrow();
        var jwtToken = jwtService.generateToken(user);

        AuthResponse authResponse = AuthResponse.builder().token(jwtToken).build();
        return new SuccessDataResult<>(authResponse, Messages.USER_LOGIN_SUCCESS);
    }
}