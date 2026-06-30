USE iot_platform;

INSERT INTO product (id, name, type, description, created_time, updated_time) VALUES
('P_TEMP_SENSOR', '温湿度传感器', 'sensor', '用于上报温度和湿度数据的传感器产品', NOW(), NOW()),
('P_SMART_LIGHT', '智能灯', 'actuator', '支持开关和亮度控制的智能灯产品', NOW(), NOW());

INSERT INTO thing_property (id, product_id, name, identifier, data_type, min_value, max_value, unit, access_mode, created_time, updated_time) VALUES
('PROP_TEMP', 'P_TEMP_SENSOR', '温度', 'temperature', 'double', '-20', '50', '℃', 'read', NOW(), NOW()),
('PROP_HUMIDITY', 'P_TEMP_SENSOR', '湿度', 'humidity', 'int', '0', '100', '%', 'read', NOW(), NOW()),
('PROP_SWITCH', 'P_SMART_LIGHT', '开关', 'switch', 'boolean', NULL, NULL, NULL, 'read_write', NOW(), NOW()),
('PROP_BRIGHTNESS', 'P_SMART_LIGHT', '亮度', 'brightness', 'int', '0', '100', '%', 'read_write', NOW(), NOW());

INSERT INTO thing_service (id, product_id, name, identifier, input_params, output_params, description, created_time, updated_time) VALUES
('SVC_SET_SWITCH', 'P_SMART_LIGHT', '开关控制', 'setSwitch',
 '[{"name":"开关","identifier":"switch","dataType":"boolean"}]',
 '[{"name":"执行结果","identifier":"success","dataType":"boolean"}]',
 '控制智能灯开关', NOW(), NOW()),
('SVC_SET_BRIGHTNESS', 'P_SMART_LIGHT', '设置亮度', 'setBrightness',
 '[{"name":"亮度","identifier":"brightness","dataType":"int","min":0,"max":100}]',
 '[{"name":"执行结果","identifier":"success","dataType":"boolean"}]',
 '设置智能灯亮度', NOW(), NOW());

INSERT INTO thing_event (id, product_id, name, identifier, event_type, description, created_time, updated_time) VALUES
('EVT_HIGH_TEMP', 'P_TEMP_SENSOR', '高温事件', 'highTemperature', 'warn', '设备检测到温度过高', NOW(), NOW()),
('EVT_LOW_BATTERY', 'P_TEMP_SENSOR', '低电量事件', 'lowBattery', 'warn', '设备检测到电量不足', NOW(), NOW());

INSERT INTO device (device_id, product_id, node_id, device_name, secret, status, last_online_time, activated_time, created_time, updated_time) VALUES
('DVC_TEMP_001', 'P_TEMP_SENSOR', 'TEMP-MOCK-001', '演示温湿度设备', 'temp-secret-001', 'offline', NULL, NULL, NOW(), NOW()),
('DVC_LIGHT_001', 'P_SMART_LIGHT', 'LIGHT-MOCK-001', '演示智能灯设备', 'light-secret-001', 'offline', NULL, NULL, NOW(), NOW());

INSERT INTO device_shadow (device_id, shadow_data, version, updated_time) VALUES
('DVC_TEMP_001', JSON_OBJECT('state', JSON_OBJECT('reported', JSON_OBJECT(), 'desired', JSON_OBJECT(), 'delta', JSON_OBJECT()), 'version', 1), 1, NOW()),
('DVC_LIGHT_001', JSON_OBJECT('state', JSON_OBJECT('reported', JSON_OBJECT('switch', false, 'brightness', 0), 'desired', JSON_OBJECT(), 'delta', JSON_OBJECT()), 'version', 1), 1, NOW());

INSERT INTO alert_rule (id, product_id, property_identifier, operator, threshold, alert_content, enabled, created_time, updated_time) VALUES
('RULE_HIGH_TEMP', 'P_TEMP_SENSOR', 'temperature', '>', '30', '温度超过30℃，触发高温告警', 1, NOW(), NOW());
