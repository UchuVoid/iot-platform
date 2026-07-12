-- Manual initialization script only. Do NOT enable spring.sql.init with this file.
-- Usage: create database iot_platform first, then run via MySQL client:
--   SOURCE /path/to/schema.sql;
-- Spring Boot connects directly to jdbc:mysql://.../iot_platform (see application.yml).

CREATE DATABASE IF NOT EXISTS iot_platform
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE iot_platform;

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS device_event_log;
DROP TABLE IF EXISTS alert_record;
DROP TABLE IF EXISTS alert_rule;
DROP TABLE IF EXISTS command_log;
DROP TABLE IF EXISTS device_connect_log;
DROP TABLE IF EXISTS telemetry_record;
DROP TABLE IF EXISTS telemetry_latest;
DROP TABLE IF EXISTS device_shadow_log;
DROP TABLE IF EXISTS device_shadow;
DROP TABLE IF EXISTS device;
DROP TABLE IF EXISTS thing_event;
DROP TABLE IF EXISTS thing_service;
DROP TABLE IF EXISTS thing_property;
DROP TABLE IF EXISTS product;
DROP TABLE IF EXISTS sys_user;

CREATE TABLE sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '用户ID',
    username VARCHAR(50) NOT NULL COMMENT '用户名',
    password VARCHAR(100) NOT NULL COMMENT '密码',
    nickname VARCHAR(50) NULL COMMENT '显示名称',
    role VARCHAR(30) NOT NULL DEFAULT 'admin' COMMENT 'admin',
    enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用',
    last_login_time DATETIME NULL COMMENT '最后登录时间',
    created_time DATETIME NOT NULL COMMENT '创建时间',
    updated_time DATETIME NOT NULL COMMENT '更新时间',
    UNIQUE KEY uk_sys_user_username (username),
    INDEX idx_sys_user_enabled (enabled)
) COMMENT='系统管理员表';

CREATE TABLE product (
    id VARCHAR(64) PRIMARY KEY COMMENT '产品ID',
    name VARCHAR(50) NOT NULL COMMENT '产品名称',
    type VARCHAR(30) NOT NULL COMMENT '产品类型',
    description VARCHAR(255) NULL COMMENT '产品说明',
    created_time DATETIME NOT NULL COMMENT '创建时间',
    updated_time DATETIME NOT NULL COMMENT '更新时间'
) COMMENT='产品表';

CREATE TABLE thing_property (
    id VARCHAR(64) PRIMARY KEY COMMENT '属性ID',
    product_id VARCHAR(64) NOT NULL COMMENT '产品ID',
    name VARCHAR(50) NOT NULL COMMENT '属性名称',
    identifier VARCHAR(50) NOT NULL COMMENT '属性标识符',
    data_type VARCHAR(20) NOT NULL COMMENT 'int/double/boolean/string',
    min_value VARCHAR(50) NULL COMMENT '最小值',
    max_value VARCHAR(50) NULL COMMENT '最大值',
    unit VARCHAR(20) NULL COMMENT '单位',
    access_mode VARCHAR(20) NOT NULL COMMENT 'read/read_write',
    created_time DATETIME NOT NULL,
    updated_time DATETIME NOT NULL,
    UNIQUE KEY uk_property_identifier (product_id, identifier),
    INDEX idx_property_product (product_id),
    CONSTRAINT fk_property_product FOREIGN KEY (product_id) REFERENCES product(id) ON DELETE CASCADE
) COMMENT='物模型属性表';

CREATE TABLE thing_service (
    id VARCHAR(64) PRIMARY KEY COMMENT '服务ID',
    product_id VARCHAR(64) NOT NULL COMMENT '产品ID',
    name VARCHAR(50) NOT NULL COMMENT '服务名称',
    identifier VARCHAR(50) NOT NULL COMMENT '服务标识符',
    input_params TEXT NULL COMMENT '输入参数JSON',
    output_params TEXT NULL COMMENT '输出参数JSON',
    description VARCHAR(255) NULL COMMENT '说明',
    created_time DATETIME NOT NULL,
    updated_time DATETIME NOT NULL,
    UNIQUE KEY uk_service_identifier (product_id, identifier),
    INDEX idx_service_product (product_id),
    CONSTRAINT fk_service_product FOREIGN KEY (product_id) REFERENCES product(id) ON DELETE CASCADE
) COMMENT='物模型服务表';

CREATE TABLE thing_event (
    id VARCHAR(64) PRIMARY KEY COMMENT '事件ID',
    product_id VARCHAR(64) NOT NULL COMMENT '产品ID',
    name VARCHAR(50) NOT NULL COMMENT '事件名称',
    identifier VARCHAR(50) NOT NULL COMMENT '事件标识符',
    event_type VARCHAR(30) NOT NULL COMMENT 'info/warn/error',
    description VARCHAR(255) NULL COMMENT '说明',
    created_time DATETIME NOT NULL,
    updated_time DATETIME NOT NULL,
    UNIQUE KEY uk_event_identifier (product_id, identifier),
    INDEX idx_event_product (product_id),
    CONSTRAINT fk_event_product FOREIGN KEY (product_id) REFERENCES product(id) ON DELETE CASCADE
) COMMENT='物模型事件表';

CREATE TABLE device (
    device_id VARCHAR(64) PRIMARY KEY COMMENT '设备ID',
    product_id VARCHAR(64) NOT NULL COMMENT '产品ID',
    node_id VARCHAR(64) NOT NULL COMMENT '设备物理标识',
    device_name VARCHAR(50) NOT NULL COMMENT '设备名称',
    location VARCHAR(100) NULL COMMENT '设备所在地',
    secret VARCHAR(128) NOT NULL COMMENT 'MQTT连接密钥',
    status VARCHAR(20) NOT NULL DEFAULT 'offline' COMMENT 'online/offline',
    last_online_time DATETIME NULL COMMENT '最后上线时间',
    activated_time DATETIME NULL COMMENT '首次激活时间',
    created_time DATETIME NOT NULL COMMENT '注册时间',
    updated_time DATETIME NOT NULL COMMENT '更新时间',
    UNIQUE KEY uk_device_node_id (node_id),
    INDEX idx_device_product (product_id),
    INDEX idx_device_status (status),
    CONSTRAINT fk_device_product FOREIGN KEY (product_id) REFERENCES product(id) ON DELETE CASCADE
) COMMENT='设备表';

CREATE TABLE device_shadow (
    device_id VARCHAR(64) PRIMARY KEY COMMENT '设备ID',
    shadow_data JSON NOT NULL COMMENT '影子JSON',
    version INT NOT NULL DEFAULT 1 COMMENT '影子版本号',
    updated_time DATETIME NOT NULL COMMENT '更新时间',
    CONSTRAINT fk_shadow_device FOREIGN KEY (device_id) REFERENCES device(device_id) ON DELETE CASCADE
) COMMENT='设备影子表';

CREATE TABLE device_shadow_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '影子日志ID',
    device_id VARCHAR(64) NOT NULL COMMENT '设备ID',
    version INT NOT NULL COMMENT '变更后的影子版本号',
    change_type VARCHAR(30) NOT NULL COMMENT 'reported/desired/delta/clear_delta',
    before_state JSON NULL COMMENT '变更前状态JSON',
    after_state JSON NULL COMMENT '变更后状态JSON',
    created_time DATETIME NOT NULL COMMENT '变更时间',
    INDEX idx_shadow_log_device_time (device_id, created_time),
    CONSTRAINT fk_shadow_log_device FOREIGN KEY (device_id) REFERENCES device(device_id) ON DELETE CASCADE
) COMMENT='设备影子变更记录表';

CREATE TABLE telemetry_latest (
    device_id VARCHAR(64) PRIMARY KEY COMMENT '设备ID',
    product_id VARCHAR(64) NOT NULL COMMENT '产品ID',
    payload JSON NOT NULL COMMENT '最新属性JSON',
    reported_time DATETIME NOT NULL COMMENT '上报时间',
    INDEX idx_telemetry_product (product_id),
    INDEX idx_telemetry_time (reported_time),
    CONSTRAINT fk_telemetry_device FOREIGN KEY (device_id) REFERENCES device(device_id) ON DELETE CASCADE
) COMMENT='设备最新属性表';

CREATE TABLE telemetry_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '上报记录ID',
    device_id VARCHAR(64) NOT NULL COMMENT '设备ID',
    product_id VARCHAR(64) NOT NULL COMMENT '产品ID',
    payload JSON NOT NULL COMMENT '属性JSON',
    reported_time DATETIME NOT NULL COMMENT '上报时间',
    INDEX idx_record_device_time (device_id, reported_time),
    INDEX idx_record_product_time (product_id, reported_time),
    CONSTRAINT fk_record_device FOREIGN KEY (device_id) REFERENCES device(device_id) ON DELETE CASCADE
) COMMENT='设备属性上报历史表';

CREATE TABLE device_connect_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '日志ID',
    device_id VARCHAR(64) NOT NULL COMMENT '设备ID',
    event_type VARCHAR(20) NOT NULL COMMENT 'online/offline/auth_failed',
    event_time DATETIME NOT NULL COMMENT '事件时间',
    client_id VARCHAR(128) NULL COMMENT 'MQTT Client ID',
    reason VARCHAR(255) NULL COMMENT '说明',
    INDEX idx_connect_device_time (device_id, event_time),
    INDEX idx_connect_event_time (event_time),
    CONSTRAINT fk_connect_device FOREIGN KEY (device_id) REFERENCES device(device_id) ON DELETE CASCADE
) COMMENT='设备上下线记录表';

CREATE TABLE command_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '命令ID',
    command_id VARCHAR(64) NOT NULL COMMENT '命令业务ID',
    device_id VARCHAR(64) NOT NULL COMMENT '设备ID',
    service_identifier VARCHAR(50) NOT NULL COMMENT '服务标识符',
    command_name VARCHAR(50) NOT NULL COMMENT '命令名称',
    command_params JSON NULL COMMENT '命令参数',
    status VARCHAR(20) NOT NULL COMMENT 'pending/success/failed/timeout',
    result JSON NULL COMMENT '设备响应结果',
    request_time DATETIME NOT NULL COMMENT '下发时间',
    response_time DATETIME NULL COMMENT '响应时间',
    UNIQUE KEY uk_command_id (command_id),
    INDEX idx_command_device_time (device_id, request_time),
    INDEX idx_command_status (status),
    CONSTRAINT fk_command_device FOREIGN KEY (device_id) REFERENCES device(device_id) ON DELETE CASCADE
) COMMENT='命令记录表';

CREATE TABLE alert_rule (
    id VARCHAR(64) PRIMARY KEY COMMENT '规则ID',
    product_id VARCHAR(64) NOT NULL COMMENT '产品ID',
    property_identifier VARCHAR(50) NOT NULL COMMENT '属性标识符',
    operator VARCHAR(10) NOT NULL COMMENT '>, >=, <, <=, ==, !=',
    threshold VARCHAR(50) NOT NULL COMMENT '阈值',
    alert_content VARCHAR(255) NOT NULL COMMENT '告警内容',
    enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用',
    created_time DATETIME NOT NULL,
    updated_time DATETIME NOT NULL,
    INDEX idx_rule_product (product_id),
    INDEX idx_rule_enabled (enabled),
    CONSTRAINT fk_rule_product FOREIGN KEY (product_id) REFERENCES product(id) ON DELETE CASCADE
) COMMENT='告警规则表';

CREATE TABLE alert_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '告警ID',
    device_id VARCHAR(64) NOT NULL COMMENT '设备ID',
    product_id VARCHAR(64) NOT NULL COMMENT '产品ID',
    rule_id VARCHAR(64) NULL COMMENT '规则ID',
    property_identifier VARCHAR(50) NOT NULL COMMENT '触发属性',
    actual_value VARCHAR(50) NOT NULL COMMENT '实际值',
    alert_content VARCHAR(255) NOT NULL COMMENT '告警内容',
    status VARCHAR(20) NOT NULL DEFAULT 'pending' COMMENT 'pending/confirmed',
    alert_time DATETIME NOT NULL COMMENT '告警时间',
    confirmed_time DATETIME NULL COMMENT '确认时间',
    remark VARCHAR(255) NULL COMMENT '备注',
    INDEX idx_alert_device_time (device_id, alert_time),
    INDEX idx_alert_status (status),
    INDEX idx_alert_time (alert_time),
    CONSTRAINT fk_alert_device FOREIGN KEY (device_id) REFERENCES device(device_id) ON DELETE CASCADE,
    CONSTRAINT fk_alert_rule FOREIGN KEY (rule_id) REFERENCES alert_rule(id) ON DELETE SET NULL
) COMMENT='告警记录表';

CREATE TABLE device_event_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '事件日志ID',
    device_id VARCHAR(64) NOT NULL COMMENT '设备ID',
    product_id VARCHAR(64) NOT NULL COMMENT '产品ID',
    event_identifier VARCHAR(50) NOT NULL COMMENT '事件标识符',
    event_type VARCHAR(30) NOT NULL COMMENT 'info/warn/error',
    payload JSON NULL COMMENT '事件内容',
    event_time DATETIME NOT NULL COMMENT '事件时间',
    INDEX idx_event_device_time (device_id, event_time),
    INDEX idx_event_product_time (product_id, event_time),
    CONSTRAINT fk_event_log_device FOREIGN KEY (device_id) REFERENCES device(device_id) ON DELETE CASCADE
) COMMENT='设备事件日志表';

SET FOREIGN_KEY_CHECKS = 1;
