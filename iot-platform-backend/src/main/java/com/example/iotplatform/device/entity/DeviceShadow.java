package com.example.iotplatform.device.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("device_shadow")
public class DeviceShadow {

    @TableId
    private String deviceId;

    private String shadowData;

    private Integer version;

    private LocalDateTime updatedTime;
}
