package com.example.iotplatform.device.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("device")
public class Device {

    @TableId
    private String deviceId;

    private String productId;

    private String nodeId;

    private String deviceName;

    private String location;

    private String secret;

    private String status;

    private LocalDateTime lastOnlineTime;

    private LocalDateTime activatedTime;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
