package com.example.iotplatform.mqtt.service;

import com.example.iotplatform.device.entity.Device;
import com.example.iotplatform.device.mapper.DeviceMapper;
import com.example.iotplatform.log.entity.DeviceConnectLog;
import com.example.iotplatform.log.mapper.DeviceConnectLogMapper;
import com.example.iotplatform.realtime.service.RealtimeMessageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Service
public class MqttDeviceSessionService {

    private final DeviceMapper deviceMapper;
    private final DeviceConnectLogMapper connectLogMapper;
    private final RealtimeMessageService realtimeMessageService;

    public MqttDeviceSessionService(DeviceMapper deviceMapper,
                                    DeviceConnectLogMapper connectLogMapper,
                                    RealtimeMessageService realtimeMessageService) {
        this.deviceMapper = deviceMapper;
        this.connectLogMapper = connectLogMapper;
        this.realtimeMessageService = realtimeMessageService;
    }

    public boolean validateCredentials(String deviceId, String secret) {
        try {
            Device device = deviceMapper.selectById(deviceId);
            return device != null && Objects.equals(device.getSecret(), secret);
        } catch (Exception e) {
            log.warn("Failed to validate MQTT credentials for deviceId={}", deviceId, e);
            return false;
        }
    }

    /**
     * Updates device online status and writes a connect log.
     * Runs on Moquette's Netty I/O thread; keep DB work minimal or move to async if load grows.
     */
    @Transactional
    public void markOnline(String deviceId) {
        try {
            Device device = deviceMapper.selectById(deviceId);
            if (device == null) {
                return;
            }

            LocalDateTime now = LocalDateTime.now();

            device.setStatus("online");
            device.setLastOnlineTime(now);
            if (device.getActivatedTime() == null) {
                device.setActivatedTime(now);
            }
            device.setUpdatedTime(now);
            deviceMapper.updateById(device);

            insertLog(deviceId, "online", deviceId, "mqtt client connected");
            broadcastDeviceStatus(device);
        } catch (Exception e) {
            log.warn("Failed to mark device online: deviceId={}", deviceId, e);
        }
    }

    @Transactional
    public void markOffline(String deviceId) {
        try {
            Device device = deviceMapper.selectById(deviceId);
            if (device == null) {
                return;
            }

            LocalDateTime now = LocalDateTime.now();

            device.setStatus("offline");
            device.setUpdatedTime(now);
            deviceMapper.updateById(device);

            insertLog(deviceId, "offline", deviceId, "mqtt client disconnected");
            broadcastDeviceStatus(device);
        } catch (Exception e) {
            log.warn("Failed to mark device offline: deviceId={}", deviceId, e);
        }
    }

    /**
     * Records a failed authentication attempt only when the device exists in the database,
     * because device_connect_log.device_id has a foreign key to device.
     */
    public void recordAuthFailed(String deviceId, String clientId, String reason) {
        try {
            if (deviceId == null || deviceMapper.selectById(deviceId) == null) {
                return;
            }
            insertLog(deviceId, "auth_failed", clientId, reason);
        } catch (Exception e) {
            log.warn("Failed to record auth failure for deviceId={}", deviceId, e);
        }
    }

    private void insertLog(String deviceId, String eventType, String clientId, String reason) {
        try {
            DeviceConnectLog logEntry = new DeviceConnectLog();
            logEntry.setDeviceId(deviceId);
            logEntry.setEventType(eventType);
            logEntry.setEventTime(LocalDateTime.now());
            logEntry.setClientId(clientId);
            logEntry.setReason(reason);
            connectLogMapper.insert(logEntry);
        } catch (Exception e) {
            log.warn("Failed to write connect log: deviceId={}, eventType={}", deviceId, eventType, e);
        }
    }

    private void broadcastDeviceStatus(Device device) {
        try {
            realtimeMessageService.broadcastDevice(Map.of(
                    "deviceId", device.getDeviceId(),
                    "status", device.getStatus(),
                    "lastOnlineTime", device.getLastOnlineTime() == null ? "" : device.getLastOnlineTime().toString(),
                    "activatedTime", device.getActivatedTime() == null ? "" : device.getActivatedTime().toString(),
                    "updatedTime", device.getUpdatedTime() == null ? "" : device.getUpdatedTime().toString()
            ));
        } catch (Exception e) {
            log.warn("Failed to broadcast device status: deviceId={}", device.getDeviceId(), e);
        }
    }
}
