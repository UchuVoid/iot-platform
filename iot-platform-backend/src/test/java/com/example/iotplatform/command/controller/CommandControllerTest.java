package com.example.iotplatform.command.controller;

import com.example.iotplatform.command.dto.CommandLogResponse;
import com.example.iotplatform.command.dto.CommandSendRequest;
import com.example.iotplatform.command.service.CommandService;
import com.example.iotplatform.common.GlobalExceptionHandler;
import com.example.iotplatform.security.JwtProperties;
import com.example.iotplatform.security.JwtTokenProvider;
import com.example.iotplatform.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CommandController.class)
@Import({
        SecurityConfig.class,
        JwtTokenProvider.class,
        JwtProperties.class,
        GlobalExceptionHandler.class
})
@ActiveProfiles("test")
class CommandControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @MockBean
    private CommandService commandService;

    @Test
    void sendCommandReturnsSuccess() throws Exception {
        when(commandService.sendCommand(eq("DVC_LIGHT_001"), any(CommandSendRequest.class))).thenReturn(
                new CommandLogResponse("CMD_DEMO_001", "DVC_LIGHT_001", "setBrightness", "设置亮度",
                        "{\"brightness\":80}", "pending", null,
                        LocalDateTime.now(), null)
        );

        mockMvc.perform(post("/api/commands/devices/{deviceId}", "DVC_LIGHT_001")
                        .header("Authorization", bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"serviceIdentifier":"setBrightness","params":"{\\"brightness\\":80}"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.commandId").value("CMD_DEMO_001"));
    }

    @Test
    void listCommandsReturnsSuccess() throws Exception {
        when(commandService.listCommands(eq("DVC_LIGHT_001"), eq("pending"), isNull())).thenReturn(List.of(
                new CommandLogResponse("CMD_DEMO_001", "DVC_LIGHT_001", "setBrightness", "设置亮度",
                        "{\"brightness\":80}", "pending", null,
                        LocalDateTime.now(), null)
        ));

        mockMvc.perform(get("/api/commands")
                        .param("deviceId", "DVC_LIGHT_001")
                        .param("status", "pending")
                        .header("Authorization", bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].status").value("pending"));
    }

    @Test
    void getCommandReturnsSuccess() throws Exception {
        when(commandService.getCommand("CMD_DEMO_001")).thenReturn(
                new CommandLogResponse("CMD_DEMO_001", "DVC_LIGHT_001", "setBrightness", "设置亮度",
                        "{\"brightness\":80}", "success", "{\"message\":\"ok\"}",
                        LocalDateTime.now(), LocalDateTime.now())
        );

        mockMvc.perform(get("/api/commands/{commandId}", "CMD_DEMO_001")
                        .header("Authorization", bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("success"));
    }

    private String bearerToken() {
        return "Bearer " + jwtTokenProvider.generateToken(1L, "admin", "admin");
    }
}
