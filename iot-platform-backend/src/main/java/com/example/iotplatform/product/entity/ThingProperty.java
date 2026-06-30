package com.example.iotplatform.product.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("thing_property")
public class ThingProperty {

    @TableId
    private String id;

    private String productId;

    private String name;

    private String identifier;

    private String dataType;

    private String minValue;

    private String maxValue;

    private String unit;

    private String accessMode;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
