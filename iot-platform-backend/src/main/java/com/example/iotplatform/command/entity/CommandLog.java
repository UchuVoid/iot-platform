package com.example.iotplatform.command.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("command_log")
public class CommandLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String commandId;

    private String deviceId;

    private String serviceIdentifier;

    private String commandName;

    private String commandParams;

    private String status;

    private String result;

    private LocalDateTime requestTime;

    private LocalDateTime responseTime;
}
