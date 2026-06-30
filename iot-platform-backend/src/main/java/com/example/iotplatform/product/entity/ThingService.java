package com.example.iotplatform.product.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("thing_service")
public class ThingService {

    @TableId
    private String id;

    private String productId;

    private String name;

    private String identifier;

    private String inputParams;

    private String outputParams;

    private String description;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
