package com.example.iotplatform.telemetry.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("telemetry_latest")
public class TelemetryLatest {

    @TableId
    private String deviceId;

    private String productId;

    private String payload;

    private LocalDateTime reportedTime;
}
