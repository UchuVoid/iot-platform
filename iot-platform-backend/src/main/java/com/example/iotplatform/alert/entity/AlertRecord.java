package com.example.iotplatform.alert.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("alert_record")
public class AlertRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String deviceId;

    private String productId;

    private String ruleId;

    private String propertyIdentifier;

    private String actualValue;

    private String alertContent;

    private String status;

    private LocalDateTime alertTime;

    private LocalDateTime confirmedTime;

    private String remark;
}
