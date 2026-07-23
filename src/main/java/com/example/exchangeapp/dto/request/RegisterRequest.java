package com.exchangeApp.dto.request;

import com.exchangeApp.constant.Messages;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RegisterRequest {
    @NotBlank(message = Messages.NAME_NOT_BLANK)
    private String firstname;

    @NotBlank(message = Messages.NAME_NOT_BLANK)
    private String lastname;

    @NotBlank(message = Messages.EMAIL_NOT_BLANK)
    @Email(message = Messages.EMAIL_INVALID)
    private String email;

    @NotBlank
    @Size(min = 6, message = Messages.PASSWORD_SIZE)
    private String password;
}