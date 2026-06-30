package com.example.iotplatform.product.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("product")
public class Product {

    @TableId
    private String id;

    private String name;

    private String type;

    private String description;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
