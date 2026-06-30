package com.example.iotplatform.product.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("thing_event")
public class ThingEvent {

    @TableId
    private String id;

    private String productId;

    private String name;

    private String identifier;

    private String eventType;

    private String description;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
