package com.ShiftAI.Communication.Infrastructure.controllers.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class CreateAgentRequest {
    private String name;
    private String platform;
    private String version;
    private String metadata;
} 