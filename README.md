# IoT Platform

物联网设备接入与管理平台（Spring Boot + Vue 3）。

## Backend Startup

1. Create MySQL database `iot_platform`.
2. Run `iot-platform-backend/src/main/resources/schema.sql`.
3. Run `iot-platform-backend/src/main/resources/data.sql`.
4. Start backend:

```bash
cd iot-platform-backend
./mvnw spring-boot:run
```

Swagger: http://localhost:8080/swagger-ui.html

## MQTT.fx Demo

Broker:

- Host: `localhost`
- Port: `1883`
- Protocol: MQTT 3.1.1

Temperature sensor:

- Client ID: `DVC_TEMP_001`
- Username: `DVC_TEMP_001`
- Password: `temp-secret-001`
- Publish topic: `iot/P_TEMP_SENSOR/DVC_TEMP_001/telemetry`
- Payload:

```json
{"temperature":31.5,"humidity":66}
```

Smart light:

- Client ID: `DVC_LIGHT_001`
- Username: `DVC_LIGHT_001`
- Password: `light-secret-001`
- Subscribe: `iot/P_SMART_LIGHT/DVC_LIGHT_001/command/+`
- Response topic: `iot/P_SMART_LIGHT/DVC_LIGHT_001/command/response`
- Response payload:

```json
{"commandId":"CMD_DEMO_001","status":"success","result":{"message":"ok"}}
```

## WebSocket Topics

Endpoint: `ws://localhost:8080/ws`

STOMP topics:

- `/topic/telemetry`
- `/topic/shadow`
- `/topic/alerts`
- `/topic/commands`
- `/topic/dashboard`

## API Overview

| Area | Endpoint |
|------|----------|
| Auth | `POST /api/auth/login` |
| Devices | `GET/POST/PUT/DELETE /api/devices` |
| Shadow | `GET /api/devices/{id}/shadow`, `PUT /api/devices/{id}/shadow/desired` |
| Telemetry | `GET /api/telemetry/latest/{deviceId}`, `GET /api/telemetry/history/{deviceId}` |
| Alerts | `GET/POST/PUT/DELETE /api/alerts/rules`, `GET /api/alerts/records`, `PUT /api/alerts/records/{id}/confirm` |
| Commands | `POST /api/commands/devices/{deviceId}`, `GET /api/commands`, `GET /api/commands/{commandId}` |
| Dashboard | `GET /api/dashboard/summary` |

Default admin: `admin` / `admin123`
