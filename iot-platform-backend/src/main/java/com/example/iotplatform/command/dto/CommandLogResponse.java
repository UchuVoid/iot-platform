package com.example.iotplatform.command.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class CommandLogResponse {

    private String commandId;

    private String deviceId;

    private String serviceIdentifier;

    private String commandName;

    private String commandParams;

    private String status;

    private String result;

    private LocalDateTime requestTime;

    private LocalDateTime responseTime;
}
