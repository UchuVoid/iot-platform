# IoT Platform Frontend

Vue 3 + Vite frontend for the IoT device management platform.

## Quick Start

```bash
npm install
npm run dev
```

Dev server: `http://localhost:5173` (API proxied to backend).

## Environment Variables

| Variable | Default | Description |
|---|---|---|
| `VITE_API_BASE_URL` | `/api` | API base URL (use proxy in dev) |
| `VITE_BACKEND_TARGET` | `http://127.0.0.1:8080` | Vite proxy target for `/api` and `/ws` |
| `VITE_WS_URL` | `{origin}/ws` | SockJS/STOMP endpoint |
| `VITE_DEMO_MODE` | `false` | When `true`, login falls back to mock token if backend is down |

## Build

```bash
npm run build
npm run preview
```

## Demo Flow (3–5 min)

1. Start backend on `:8080`, then `npm run dev`.
2. Login: `admin` / `admin123`.
3. **产品** `/products` → **物模型** `/products/P_TEMP_SENSOR/model`.
4. **设备** `/devices` → register device, copy `deviceId` + `secret`.
5. **MQTT 接入** `/access` → copy MQTT.fx config and topics.
6. MQTT.fx connect `localhost:1883`, publish telemetry JSON.
7. **控制台** `/dashboard`, **遥测** `/data`, **影子** `/shadow`, **告警** `/alerts/records`.
8. **命令** `/logs/commands` → send command to `DVC_LIGHT_001`.
9. **连接日志** `/logs/connect` → verify online/offline.

## Key Routes

| Path | Description |
|---|---|
| `/dashboard` | Backend summary + ECharts |
| `/products` | Product CRUD |
| `/products/:id/model` | Thing model CRUD |
| `/devices` | Device list + registration credentials |
| `/devices/:id` | Device detail (8 tabs) |
| `/shadow` | Shadow reported/desired/delta |
| `/access` | MQTT.fx guide from backend |
| `/alerts/rules` | Alert rules |
| `/alerts/records` | Alert records + confirm |
| `/data` | Telemetry latest/history |
| `/logs/commands` | Command dispatch + logs |
| `/logs/connect` | Connect logs |

## Tech Stack

Vue 3, Pinia, Vue Router, Element Plus, Axios, ECharts, @stomp/stompjs, sockjs-client, Vite.
