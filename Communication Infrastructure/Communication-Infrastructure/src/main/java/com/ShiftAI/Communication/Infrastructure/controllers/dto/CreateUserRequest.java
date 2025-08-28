package com.ShiftAI.Communication.Infrastructure.controllers.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class CreateUserRequest {
    private String username;
    private String email;
    private String metadata;
} 