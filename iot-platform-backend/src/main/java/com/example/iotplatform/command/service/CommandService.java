package com.example.iotplatform.command.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.iotplatform.command.dto.CommandLogResponse;
import com.example.iotplatform.command.dto.CommandSendRequest;
import com.example.iotplatform.command.entity.CommandLog;
import com.example.iotplatform.command.mapper.CommandLogMapper;
import com.example.iotplatform.common.BusinessException;
import com.example.iotplatform.common.ErrorCode;
import com.example.iotplatform.device.entity.Device;
import com.example.iotplatform.device.mapper.DeviceMapper;
import com.example.iotplatform.product.entity.ThingService;
import com.example.iotplatform.product.mapper.ThingServiceMapper;
import com.example.iotplatform.realtime.service.RealtimeMessageService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
public class CommandService {

    private final DeviceMapper deviceMapper;
    private final ThingServiceMapper thingServiceMapper;
    private final CommandLogMapper commandLogMapper;
    private final MqttCommandPublisher mqttCommandPublisher;
    private final RealtimeMessageService realtimeMessageService;
    private final ObjectMapper objectMapper;

    public CommandService(DeviceMapper deviceMapper,
                          ThingServiceMapper thingServiceMapper,
                          CommandLogMapper commandLogMapper,
                          MqttCommandPublisher mqttCommandPublisher,
                          RealtimeMessageService realtimeMessageService,
                          ObjectMapper objectMapper) {
        this.deviceMapper = deviceMapper;
        this.thingServiceMapper = thingServiceMapper;
        this.commandLogMapper = commandLogMapper;
        this.mqttCommandPublisher = mqttCommandPublisher;
        this.realtimeMessageService = realtimeMessageService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public CommandLogResponse sendCommand(String deviceId, CommandSendRequest request) {
        Device device = deviceMapper.selectById(deviceId);
        if (device == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "device not found");
        }

        ThingService service = thingServiceMapper.selectOne(
                new LambdaQueryWrapper<ThingService>()
                        .eq(ThingService::getProductId, device.getProductId())
                        .eq(ThingService::getIdentifier, request.getServiceIdentifier())
        );
        if (service == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "service identifier not found");
        }

        Map<String, Object> paramsMap;
        try {
            paramsMap = objectMapper.readValue(request.getParams(), new TypeReference<Map<String, Object>>() {});
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "command params must be valid json object");
        }
        if (paramsMap == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "command params must be valid json object");
        }

        String commandId = "CMD_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        String paramsJson;
        try {
            paramsJson = objectMapper.writeValueAsString(paramsMap);
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "command params must be valid json object");
        }

        LocalDateTime now = LocalDateTime.now();
        CommandLog commandLog = new CommandLog();
        commandLog.setCommandId(commandId);
        commandLog.setDeviceId(deviceId);
        commandLog.setServiceIdentifier(request.getServiceIdentifier());
        commandLog.setCommandName(service.getName());
        commandLog.setCommandParams(paramsJson);
        commandLog.setStatus("pending");
        commandLog.setRequestTime(now);
        commandLogMapper.insert(commandLog);

        String topic = "iot/" + device.getProductId() + "/" + deviceId + "/command/" + commandId;
        Map<String, Object> publishPayload = new LinkedHashMap<>();
        publishPayload.put("commandId", commandId);
        publishPayload.put("serviceIdentifier", request.getServiceIdentifier());
        publishPayload.put("params", paramsMap);

        try {
            String payload = objectMapper.writeValueAsString(publishPayload);
            mqttCommandPublisher.publish(topic, payload);
        } catch (Exception ex) {
            commandLog.setStatus("failed");
            commandLogMapper.updateById(commandLog);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "failed to publish mqtt command");
        }

        CommandLogResponse response = toResponse(commandLog);
        safeBroadcastCommand(response);
        return response;
    }

    @Transactional
    public CommandLogResponse handleCommandResponse(String productId, String deviceId, String payloadJson) {
        Map<String, Object> payload;
        try {
            payload = objectMapper.readValue(payloadJson, new TypeReference<Map<String, Object>>() {});
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "command response must be valid json object");
        }

        String commandId = payload.get("commandId") != null ? String.valueOf(payload.get("commandId")).trim() : "";
        String status = payload.get("status") != null ? String.valueOf(payload.get("status")).trim() : "";
        if (commandId.isBlank() || status.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "command response must contain commandId and status");
        }
        if (!"success".equals(status) && !"failed".equals(status)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "command response status must be success or failed");
        }

        CommandLog commandLog = commandLogMapper.selectOne(
                new LambdaQueryWrapper<CommandLog>().eq(CommandLog::getCommandId, commandId)
        );
        if (commandLog == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "command log not found");
        }
        if (!deviceId.equals(commandLog.getDeviceId())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "command response device mismatch");
        }

        Device device = deviceMapper.selectById(deviceId);
        if (device == null || !productId.equals(device.getProductId())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "command response device mismatch");
        }

        Object resultObj = payload.get("result");
        String resultJson;
        try {
            if (resultObj instanceof Map<?, ?> resultMap) {
                resultJson = objectMapper.writeValueAsString(resultMap);
            } else {
                resultJson = "{}";
            }
        } catch (Exception ex) {
            resultJson = "{}";
        }

        commandLog.setStatus(status);
        commandLog.setResult(resultJson);
        commandLog.setResponseTime(LocalDateTime.now());
        commandLogMapper.updateById(commandLog);

        CommandLogResponse response = toResponse(commandLog);
        safeBroadcastCommand(response);
        return response;
    }

    public List<CommandLogResponse> listCommands(String deviceId, String status, Integer limit) {
        int effectiveLimit = clampLimit(limit);

        LambdaQueryWrapper<CommandLog> wrapper = new LambdaQueryWrapper<CommandLog>()
                .orderByDesc(CommandLog::getRequestTime)
                .last("LIMIT " + effectiveLimit);

        if (deviceId != null && !deviceId.isBlank()) {
            wrapper.eq(CommandLog::getDeviceId, deviceId);
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(CommandLog::getStatus, status);
        }

        return commandLogMapper.selectList(wrapper).stream().map(this::toResponse).toList();
    }

    public CommandLogResponse getCommand(String commandId) {
        CommandLog commandLog = commandLogMapper.selectOne(
                new LambdaQueryWrapper<CommandLog>().eq(CommandLog::getCommandId, commandId)
        );
        if (commandLog == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "command log not found");
        }
        return toResponse(commandLog);
    }

    private CommandLogResponse toResponse(CommandLog commandLog) {
        return new CommandLogResponse(
                commandLog.getCommandId(),
                commandLog.getDeviceId(),
                commandLog.getServiceIdentifier(),
                commandLog.getCommandName(),
                commandLog.getCommandParams(),
                commandLog.getStatus(),
                commandLog.getResult(),
                commandLog.getRequestTime(),
                commandLog.getResponseTime()
        );
    }

    private int clampLimit(Integer limit) {
        if (limit == null) {
            return 100;
        }
        return Math.max(1, Math.min(500, limit));
    }

    private void safeBroadcastCommand(CommandLogResponse response) {
        try {
            realtimeMessageService.broadcastCommand(response);
        } catch (Exception ex) {
            log.warn("Failed to broadcast command update", ex);
        }
    }
}
