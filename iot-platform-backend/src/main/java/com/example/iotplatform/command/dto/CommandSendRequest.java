package com.example.iotplatform.command.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CommandSendRequest {

    @NotBlank(message = "serviceIdentifier must not be blank")
    private String serviceIdentifier;

    @NotBlank(message = "params must not be blank")
    private String params;
}
