-- Manual seed script only. Do NOT enable spring.sql.init with this file.
-- Usage: run schema.sql first, then SOURCE /path/to/data.sql;
-- Idempotent: safe to re-run via ON DUPLICATE KEY UPDATE / fixed demo log IDs.

USE iot_platform;

-- Default admin: username admin, password admin123 (BCrypt hash below)
INSERT INTO sys_user (username, password, nickname, role, enabled, last_login_time, created_time, updated_time) VALUES
('admin', '$2b$10$w4URFEjbIXsqLKpaFzQpKe0gZIc9VtG7I.QTr6tt8iujjUaXIKL0.', '平台管理员', 'admin', 1, NULL, NOW(), NOW())
ON DUPLICATE KEY UPDATE
    password = VALUES(password),
    nickname = VALUES(nickname),
    role = VALUES(role),
    enabled = VALUES(enabled),
    updated_time = VALUES(updated_time);

INSERT INTO product (id, name, type, description, created_time, updated_time) VALUES
('P_TEMP_SENSOR', '温湿度传感器', 'sensor', '用于上报温度和湿度数据的传感器产品', NOW(), NOW()),
('P_SMART_LIGHT', '智能灯', 'actuator', '支持开关和亮度控制的智能灯产品', NOW(), NOW())
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    type = VALUES(type),
    description = VALUES(description),
    updated_time = VALUES(updated_time);

INSERT INTO thing_property (id, product_id, name, identifier, data_type, min_value, max_value, unit, access_mode, created_time, updated_time) VALUES
('PROP_TEMP', 'P_TEMP_SENSOR', '温度', 'temperature', 'double', '-20', '50', '℃', 'read', NOW(), NOW()),
('PROP_HUMIDITY', 'P_TEMP_SENSOR', '湿度', 'humidity', 'int', '0', '100', '%', 'read', NOW(), NOW()),
('PROP_SWITCH', 'P_SMART_LIGHT', '开关', 'switch', 'boolean', NULL, NULL, NULL, 'read_write', NOW(), NOW()),
('PROP_BRIGHTNESS', 'P_SMART_LIGHT', '亮度', 'brightness', 'int', '0', '100', '%', 'read_write', NOW(), NOW())
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    data_type = VALUES(data_type),
    updated_time = VALUES(updated_time);

INSERT INTO thing_service (id, product_id, name, identifier, input_params, output_params, description, created_time, updated_time) VALUES
('SVC_SET_SWITCH', 'P_SMART_LIGHT', '开关控制', 'setSwitch',
 '[{"name":"开关","identifier":"switch","dataType":"boolean"}]',
 '[{"name":"执行结果","identifier":"success","dataType":"boolean"}]',
 '控制智能灯开关', NOW(), NOW()),
('SVC_SET_BRIGHTNESS', 'P_SMART_LIGHT', '设置亮度', 'setBrightness',
 '[{"name":"亮度","identifier":"brightness","dataType":"int","min":0,"max":100}]',
 '[{"name":"执行结果","identifier":"success","dataType":"boolean"}]',
 '设置智能灯亮度', NOW(), NOW())
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    updated_time = VALUES(updated_time);

INSERT INTO thing_event (id, product_id, name, identifier, event_type, description, created_time, updated_time) VALUES
('EVT_HIGH_TEMP', 'P_TEMP_SENSOR', '高温事件', 'highTemperature', 'warn', '设备检测到温度过高', NOW(), NOW()),
('EVT_LOW_BATTERY', 'P_TEMP_SENSOR', '低电量事件', 'lowBattery', 'warn', '设备检测到电量不足', NOW(), NOW())
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    event_type = VALUES(event_type),
    updated_time = VALUES(updated_time);

INSERT INTO device (device_id, product_id, node_id, device_name, location, secret, status, last_online_time, activated_time, created_time, updated_time) VALUES
('DVC_TEMP_001', 'P_TEMP_SENSOR', 'TEMP-MOCK-001', '演示温湿度设备', '教学楼A区', 'temp-secret-001', 'offline', NULL, NULL, NOW(), NOW()),
('DVC_LIGHT_001', 'P_SMART_LIGHT', 'LIGHT-MOCK-001', '演示智能灯设备', '实验室B区', 'light-secret-001', 'offline', NULL, NULL, NOW(), NOW())
ON DUPLICATE KEY UPDATE
    device_name = VALUES(device_name),
    location = VALUES(location),
    secret = VALUES(secret),
    updated_time = VALUES(updated_time);

INSERT INTO device_shadow (device_id, shadow_data, version, updated_time) VALUES
('DVC_TEMP_001', JSON_OBJECT('state', JSON_OBJECT('reported', JSON_OBJECT(), 'desired', JSON_OBJECT(), 'delta', JSON_OBJECT())), 1, NOW()),
('DVC_LIGHT_001', JSON_OBJECT('state', JSON_OBJECT('reported', JSON_OBJECT('switch', false, 'brightness', 0), 'desired', JSON_OBJECT(), 'delta', JSON_OBJECT())), 1, NOW())
ON DUPLICATE KEY UPDATE
    shadow_data = VALUES(shadow_data),
    version = VALUES(version),
    updated_time = VALUES(updated_time);

INSERT INTO telemetry_latest (device_id, product_id, payload, reported_time) VALUES
('DVC_TEMP_001', 'P_TEMP_SENSOR', JSON_OBJECT('temperature', 24.2, 'humidity', 59.1), NOW()),
('DVC_LIGHT_001', 'P_SMART_LIGHT', JSON_OBJECT('switch', true, 'brightness', 80), NOW())
ON DUPLICATE KEY UPDATE
    payload = VALUES(payload),
    reported_time = VALUES(reported_time);

INSERT INTO telemetry_record (id, device_id, product_id, payload, reported_time) VALUES
(900001, 'DVC_TEMP_001', 'P_TEMP_SENSOR', JSON_OBJECT('temperature', 22.4, 'humidity', 64.2), DATE_SUB(NOW(), INTERVAL 6 HOUR)),
(900002, 'DVC_TEMP_001', 'P_TEMP_SENSOR', JSON_OBJECT('temperature', 22.8, 'humidity', 63.7), DATE_SUB(NOW(), INTERVAL 4 HOUR)),
(900003, 'DVC_TEMP_001', 'P_TEMP_SENSOR', JSON_OBJECT('temperature', 23.5, 'humidity', 61.9), DATE_SUB(NOW(), INTERVAL 2 HOUR)),
(900004, 'DVC_TEMP_001', 'P_TEMP_SENSOR', JSON_OBJECT('temperature', 24.2, 'humidity', 59.1), NOW()),
(900005, 'DVC_LIGHT_001', 'P_SMART_LIGHT', JSON_OBJECT('switch', true, 'brightness', 40), DATE_SUB(NOW(), INTERVAL 3 HOUR)),
(900006, 'DVC_LIGHT_001', 'P_SMART_LIGHT', JSON_OBJECT('switch', true, 'brightness', 80), NOW())
ON DUPLICATE KEY UPDATE
    payload = VALUES(payload),
    reported_time = VALUES(reported_time);

INSERT INTO device_shadow_log (id, device_id, version, change_type, before_state, after_state, created_time) VALUES
(900001, 'DVC_LIGHT_001', 2, 'desired',
 JSON_OBJECT('state', JSON_OBJECT('desired', JSON_OBJECT())),
 JSON_OBJECT('state', JSON_OBJECT('desired', JSON_OBJECT('switch', true, 'brightness', 80))),
 DATE_SUB(NOW(), INTERVAL 10 MINUTE)),
(900002, 'DVC_LIGHT_001', 3, 'reported',
 JSON_OBJECT('state', JSON_OBJECT('reported', JSON_OBJECT('switch', false, 'brightness', 0))),
 JSON_OBJECT('state', JSON_OBJECT('reported', JSON_OBJECT('switch', true, 'brightness', 80))),
 NOW())
ON DUPLICATE KEY UPDATE
    version = VALUES(version),
    change_type = VALUES(change_type),
    before_state = VALUES(before_state),
    after_state = VALUES(after_state),
    created_time = VALUES(created_time);

INSERT INTO alert_rule (id, product_id, property_identifier, operator, threshold, alert_content, enabled, created_time, updated_time) VALUES
('RULE_HIGH_TEMP', 'P_TEMP_SENSOR', 'temperature', '>', '30', '温度超过30℃，触发高温告警', 1, NOW(), NOW())
ON DUPLICATE KEY UPDATE
    threshold = VALUES(threshold),
    alert_content = VALUES(alert_content),
    enabled = VALUES(enabled),
    updated_time = VALUES(updated_time);

INSERT INTO device_connect_log (id, device_id, event_type, event_time, client_id, reason) VALUES
(900001, 'DVC_TEMP_001', 'online', DATE_SUB(NOW(), INTERVAL 20 MINUTE), 'DVC_TEMP_001', 'MQTT.fx connected'),
(900002, 'DVC_TEMP_001', 'offline', DATE_SUB(NOW(), INTERVAL 5 MINUTE), 'DVC_TEMP_001', 'client disconnected'),
(900003, 'DVC_LIGHT_001', 'auth_failed', DATE_SUB(NOW(), INTERVAL 3 MINUTE), 'DVC_LIGHT_001', 'invalid secret')
ON DUPLICATE KEY UPDATE
    event_type = VALUES(event_type),
    event_time = VALUES(event_time),
    reason = VALUES(reason);

INSERT INTO command_log (command_id, device_id, service_identifier, command_name, command_params, status, result, request_time, response_time) VALUES
('CMD_DEMO_001', 'DVC_LIGHT_001', 'setBrightness', '设置亮度', JSON_OBJECT('brightness', 80), 'success', JSON_OBJECT('message', 'brightness updated'), DATE_SUB(NOW(), INTERVAL 2 MINUTE), DATE_SUB(NOW(), INTERVAL 1 MINUTE))
ON DUPLICATE KEY UPDATE
    status = VALUES(status),
    result = VALUES(result),
    response_time = VALUES(response_time);

INSERT INTO alert_record (id, device_id, product_id, rule_id, property_identifier, actual_value, alert_content, status, alert_time, confirmed_time, remark) VALUES
(900001, 'DVC_TEMP_001', 'P_TEMP_SENSOR', 'RULE_HIGH_TEMP', 'temperature', '31.5', '温度超过30℃，触发高温告警', 'pending', DATE_SUB(NOW(), INTERVAL 1 MINUTE), NULL, NULL)
ON DUPLICATE KEY UPDATE
    actual_value = VALUES(actual_value),
    alert_content = VALUES(alert_content),
    status = VALUES(status),
    alert_time = VALUES(alert_time);

INSERT INTO device_event_log (id, device_id, product_id, event_identifier, event_type, payload, event_time) VALUES
(900001, 'DVC_TEMP_001', 'P_TEMP_SENSOR', 'highTemperature', 'warn', JSON_OBJECT('temperature', 31.5), DATE_SUB(NOW(), INTERVAL 1 MINUTE))
ON DUPLICATE KEY UPDATE
    payload = VALUES(payload),
    event_time = VALUES(event_time);
