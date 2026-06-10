package com.wallet.demo.dto;

import com.wallet.demo.entity.User;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RegisterRequest {
    
    @NotNull
    private String email;
    
    @NotNull
    private String password;
    
    private User.Role role = User.Role.USER;
}
