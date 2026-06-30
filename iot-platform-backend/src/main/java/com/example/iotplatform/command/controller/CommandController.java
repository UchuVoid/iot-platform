package com.example.iotplatform.command.controller;

import com.example.iotplatform.command.dto.CommandLogResponse;
import com.example.iotplatform.command.dto.CommandSendRequest;
import com.example.iotplatform.command.service.CommandService;
import com.example.iotplatform.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/commands")
public class CommandController {

    private final CommandService commandService;

    public CommandController(CommandService commandService) {
        this.commandService = commandService;
    }

    @PostMapping("/devices/{deviceId}")
    public ApiResponse<CommandLogResponse> sendCommand(@PathVariable String deviceId,
                                                       @Valid @RequestBody CommandSendRequest request) {
        return ApiResponse.success(commandService.sendCommand(deviceId, request));
    }

    @GetMapping
    public ApiResponse<List<CommandLogResponse>> list(@RequestParam(required = false) String deviceId,
                                                      @RequestParam(required = false) String status,
                                                      @RequestParam(required = false) Integer limit) {
        return ApiResponse.success(commandService.listCommands(deviceId, status, limit));
    }

    @GetMapping("/{commandId}")
    public ApiResponse<CommandLogResponse> get(@PathVariable String commandId) {
        return ApiResponse.success(commandService.getCommand(commandId));
    }
}
