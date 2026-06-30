package com.example.iotplatform.device.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("device_shadow_log")
public class DeviceShadowLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String deviceId;

    private Integer version;

    private String changeType;

    private String beforeState;

    private String afterState;

    private LocalDateTime createdTime;
}
