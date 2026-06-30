package com.example.iotplatform.log.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("device_connect_log")
public class DeviceConnectLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String deviceId;

    private String eventType;

    private LocalDateTime eventTime;

    private String clientId;

    private String reason;
}
