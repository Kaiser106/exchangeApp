package com.example.exchangeapp.dto.request;

import com.example.exchangeapp.constant.Messages;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class LoginRequest {
    @NotBlank(message = Messages.EMAIL_NOT_BLANK)
    @Email(message = Messages.EMAIL_INVALID)
    private String email;

    @NotBlank
    private String password;
}