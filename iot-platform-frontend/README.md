# IoT Platform Frontend

Vue 3 + Vite frontend for the IoT device management platform.

## Quick Start

```bash
npm install
npm run dev
```

The dev server starts at `http://localhost:5173` by default.

## Environment Variables

Create a `.env` or `.env.local` file in the project root:

| Variable | Default | Description |
|---|---|---|
| `VITE_API_BASE_URL` | `http://localhost:8080/api` | Backend API base URL |
| `VITE_BACKEND_TARGET` | `http://localhost:8080` | Backend target for proxy |
| `VITE_WS_URL` | `ws://localhost:8080/ws` | WebSocket endpoint for realtime telemetry |

## Build

```bash
npm run build
npm run preview   # preview the production build locally
```

## Route List

| Path | View | Description |
|---|---|---|
| `/login` | LoginView | User authentication |
| `/dashboard` | DashboardView | System overview with metrics, gauges, MQTT stats |
| `/visual` | VisualView | Device topology visualization |
| `/category` | CategoryView | Device category management |
| `/products` | ProductsView | Product CRUD |
| `/products/:id/model` | ThingModelView | Product thing model (properties, services, events) |
| `/devices` | DevicesView | Device list with create/delete |
| `/devices/:id` | DeviceDetailView | Device detail with telemetry gauges |
| `/shadow` | ShadowView | Device shadow (reported / desired / delta) |
| `/access` | MqttAccessView | MQTT connection guide for MQTT.fx |
| `/alerts/rules` | AlertRulesView | Alert rule CRUD |
| `/alerts/records` | AlertRecordsView | Alert record list |
| `/data` | DataView | Telemetry data records |
| `/logs` | LogsView | Log center landing page |
| `/logs/commands` | CommandsView | Command dispatch and history |
| `/logs/connect` | ConnectLogsView | Device connect/disconnect logs |

## MQTT.fx Demo

1. Open `/access` in the browser and copy the connection settings.
2. In MQTT.fx, connect to `localhost:1883` with client ID `DVC_TEMP_001`, username `DVC_TEMP_001`, password `temp-secret-001`.
3. Publish telemetry to topic `devices/DVC_TEMP_001/telemetry`:
   ```json
   {"temperature":31.5,"humidity":66}
   ```
4. Subscribe to `devices/DVC_TEMP_001/telemetry/accepted` to see the platform response.
5. Open `/shadow` to view reported state updates.
6. Open `/alerts/records` to verify high-temperature alert generation.

## Tech Stack

- Vue 3 (Composition API, `<script setup>`)
- Pinia (state management)
- Vue Router 4
- Element Plus (UI confirmations)
- Axios (HTTP client)
- Vite 8 (build tool)
