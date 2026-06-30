package com.example.iotplatform.event.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("device_event_log")
public class DeviceEventLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String deviceId;

    private String productId;

    private String eventIdentifier;

    private String eventType;

    private String payload;

    private LocalDateTime eventTime;
}
