# IoT Platform - 物联网设备接入与管理平台

基于 Spring Boot 3 + Vue 3 的全栈物联网平台，内嵌 MQTT Broker，支持设备接入、物模型管理、设备影子、命令下发、告警引擎、实时数据推送与统计看板。

## 技术栈

| 层级 | 技术 |
|------|------|
| 后端框架 | Spring Boot 3.3.5, Java 17 |
| ORM | MyBatis-Plus 3.5.9 |
| 数据库 | MySQL 8.x |
| MQTT Broker | 内嵌 Moquette 0.17（端口 1883 + WebSocket 8083） |
| 安全认证 | Spring Security + JWT (jjwt 0.12.6), BCrypt |
| 实时通信 | Spring WebSocket STOMP + SockJS |
| API 文档 | SpringDoc OpenAPI 2.6.0 (Swagger UI) |
| 前端框架 | Vue 3 (Composition API + `<script setup>`) |
| UI 组件库 | Element Plus |
| 图表库 | ECharts 6.1.0 |
| HTTP 客户端 | Axios（统一拦截器） |
| 状态管理 | Pinia（双 Store: 用户认证 + 实时数据） |
| 测试 | JUnit 5, Mockito, MockMvc, H2 内存数据库 |

## 核心功能

### 产品管理与物模型
- 产品增删改查，删除保护（关联设备时禁止删除）
- 物模型三要素完整 CRUD：属性（支持 int/double/boolean/string 四种数据类型、读写模式、范围约束）、服务（输入/输出参数 JSON）、事件（info/warn/error 级别）
- 标识符唯一性校验（同一产品下不允许重复 identifier）

### 设备管理
- 设备注册自动生成 16 字节密钥 + 自动创建空设备影子
- 设备列表支持多字段筛选（名称、ID、状态、产品），卡片式布局含实时遥测预览
- 设备详情 9 个 Tab：基本信息、运行状态、数据采集（含图表）、监控统计、事件日志、设备影子（交互控件）、命令下发、告警记录、连接时间线

### MQTT 设备接入
- 内嵌 Moquette Broker，无需外部 MQTT 服务
- 设备认证：clientId = username = deviceId，password = 设备密钥
- 上下线自动记录到 `device_connect_log`，认证失败同样记录
- Topic 路由：`iot/{productId}/{deviceId}/telemetry|event|command/response`
- REST API 提供完整连接信息和 5 种模拟器（上下线、遥测、事件、命令响应）

### 设备影子
- 三态模型：`reported`（设备上报）、`desired`（期望状态）、`delta`（差异）
- 版本号乐观锁，每次变更记录审计日志（before/after 状态）
- Delta 自动计算，支持 BigDecimal 精度的数值比较
- 离线配置同步：desired 持久化在数据库，设备上线后可读取 delta

### 命令下发与响应
- 验证设备存在 + 服务标识符属于设备产品
- 通过 MQTT internalPublish 发布命令（QoS AT_LEAST_ONCE）
- 设备响应后更新命令状态和响应时间
- 策略模式：`MqttCommandPublisher` 接口 + 双实现（Moquette 真实发布 / NoOp 空实现）

### 遥测数据
- 入库前按物模型校验：属性存在性、数据类型、数值范围
- 处理链路：校验 -> upsert 最新数据 -> 插入历史记录 -> 更新影子 reported -> 重算 delta -> 评估告警规则 -> WebSocket 推送

### 告警引擎
- 告警规则 CRUD，支持 6 种比较运算符（>, >=, <, <=, ==, !=）
- 遥测入库时自动评估所有启用规则，命中则生成告警记录
- 告警确认机制（状态变更 + 备注 + 确认时间）

### 设备事件
- 通过 MQTT topic 上报事件，支持 info/warn/error 三种级别
- 按设备或全局查询事件日志

### 实时推送（WebSocket STOMP）
- 6 个 STOMP topic：`/topic/telemetry`, `/topic/shadow`, `/topic/alerts`, `/topic/commands`, `/topic/devices`, `/topic/dashboard`
- SockJS 降级支持，5 秒自动重连
- 连接状态指示器显示在前端顶栏

### 统计看板
- 设备总数、在线设备数、产品总数、今日告警数
- ECharts 中国地图设备分布散点图（在线设备涟漪效果）
- 产品类型饼图、7 日上下线趋势折线图
- 最新遥测、告警、命令实时数据流

### 网络拓扑可视化
- SVG 绘制 Broker -> Product -> Device 层级拓扑
- 可点击节点查看详情，设备在线/离线状态标识

## 数据库设计

15 张表，完整外键约束：

```
sys_user                          系统管理员
product                           产品定义
├── thing_property                物模型属性 (FK CASCADE)
├── thing_service                 物模型服务 (FK CASCADE)
├── thing_event                   物模型事件 (FK CASCADE)
├── device                        设备 (FK CASCADE)
│   ├── device_shadow             设备影子 1:1 (FK CASCADE)
│   ├── device_shadow_log         影子变更审计 (FK CASCADE)
│   ├── telemetry_latest          最新遥测 (FK CASCADE)
│   ├── telemetry_record          遥测历史 (FK CASCADE)
│   ├── device_connect_log        连接日志 (FK CASCADE)
│   ├── command_log               命令记录 (FK CASCADE)
│   └── device_event_log          事件日志 (FK CASCADE)
└── alert_rule                    告警规则 (FK CASCADE)
    └── alert_record              告警记录 (FK SET NULL on rule delete)
```

设计亮点：
- `alert_record.rule_id` 使用 `ON DELETE SET NULL`，规则删除后保留历史告警（有 SchemaSqlContractTest 验证）
- 业务实体使用前缀 ID（`P_`, `DVC_`, `RULE_`, `CMD_`, `PROP_`, `SVC_`, `EVT_`），便于日志追踪
- 高频写入表使用 BIGINT AUTO_INCREMENT 主键
- JSON 字段存储灵活载荷（shadow_data, payload, command_params, result）
- 复合索引覆盖常用查询场景

## 错误处理

- `GlobalExceptionHandler` 统一处理 6 类异常，返回标准 `ApiResponse` 格式
- DTO 层使用 `@NotBlank`、`@Size`、`@Pattern` 注解做输入校验
- 安全层 401/403 响应格式与业务异常一致（`SecurityResponseWriter`）
- 全局异常处理器测试验证不泄漏内部信息

## 测试

39 个测试文件，154 个 `@Test` 方法，覆盖所有业务模块：

- Controller 层：`@WebMvcTest` + MockMvc，验证成功路径和校验失败路径
- Service 层：`@ExtendWith(MockitoExtension.class)`，验证业务规则和异常处理
- 安全层：JWT 令牌生成/解析/篡改检测、角色授权
- Schema 契约测试：程序化验证数据库设计意图（如 `ON DELETE SET NULL`）
- 异常处理器测试：验证 catch-all 不泄漏内部信息

## 前端页面

| 路由 | 页面 | 功能 |
|------|------|------|
| `/login` | 登录页 | 左右分栏布局，Demo 模式降级 |
| `/dashboard` | 统计看板 | 指标卡片、中国地图、饼图、趋势图、实时数据流 |
| `/visual` | 网络拓扑 | SVG 拓扑图，Broker-Product-Device 层级 |
| `/products` | 产品管理 | 卡片式列表，搜索筛选，CRUD 对话框 |
| `/products/:id/model` | 物模型管理 | 三 Tab（属性/服务/事件），完整 CRUD |
| `/devices` | 设备管理 | 卡片式列表，多字段筛选，实时遥测预览 |
| `/devices/:id` | 设备详情 | 9 Tab 全景视图 |
| `/shadow` | 设备影子 | reported/desired/delta JSON 面板，同步流程图 |
| `/access` | MQTT 接入 | 连接指南 + 5 种模拟器 |
| `/data` | 数据管理 | 遥测历史 + 影子 JSON |
| `/logs/commands` | 命令日志 | 命令表单、管线可视化、日志表格 |
| `/logs/connect` | 连接日志 | 统计卡片、事件类型筛选 |
| `/alerts/rules` | 告警规则 | 规则 CRUD，启用/禁用切换 |
| `/alerts/records` | 告警记录 | 统计卡片、状态筛选、确认操作 |

## 快速启动

### 后端

```bash
# 前提：MySQL 8.x 运行中
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS iot_platform"
mysql -u root -p iot_platform < iot-platform-backend/src/main/resources/schema.sql

cd iot-platform-backend
./mvnw spring-boot:run
# Swagger UI: http://localhost:8080/swagger-ui.html
```

### 前端

```bash
cd iot-platform-frontend
npm install
npm run dev
# 访问: http://localhost:5173
# 登录: admin / admin123
```

### MQTT.fx 设备模拟

**温湿度传感器：**
- Broker: `localhost:1883`
- Client ID / Username: `DVC_TEMP_001`
- Password: `temp-secret-001`
- 发布主题: `iot/P_TEMP_SENSOR/DVC_TEMP_001/telemetry`
- 报文: `{"temperature":31.5,"humidity":66}`

**智能灯：**
- Client ID / Username: `DVC_LIGHT_001`
- Password: `light-secret-001`
- 订阅: `iot/P_SMART_LIGHT/DVC_LIGHT_001/command/+`
- 响应主题: `iot/P_SMART_LIGHT/DVC_LIGHT_001/command/response`
- 响应报文: `{"commandId":"CMD_DEMO_001","status":"success","result":{"message":"ok"}}`

### 演示流程

1. 使用 `admin / admin123` 登录平台
2. 查看产品（温湿度传感器、智能灯）及其物模型配置
3. 查看设备列表，观察在线/离线状态
4. 使用 MQTT 模拟器发送遥测数据 -> 看板实时更新
5. 下发命令到智能灯 -> 命令日志显示管线可视化
6. 编辑设备影子期望状态 -> 观察 delta 计算
7. 高温遥测触发告警规则 -> 告警记录实时推送
8. 查看网络拓扑可视化

## API 一览

| 模块 | 端点 | 说明 |
|------|------|------|
| 认证 | `POST /api/auth/login` | 登录获取 JWT |
| 产品 | `GET/POST /api/products` | 产品列表/创建 |
| 产品 | `GET/PUT/DELETE /api/products/{id}` | 产品详情/更新/删除 |
| 物模型 | `GET /api/products/{id}/thing-model` | 获取完整物模型 |
| 物模型 | `POST /api/products/{id}/properties` | 创建属性 |
| 物模型 | `PUT/DELETE /api/properties/{id}` | 更新/删除属性 |
| 物模型 | `POST /api/products/{id}/services` | 创建服务 |
| 物模型 | `PUT/DELETE /api/services/{id}` | 更新/删除服务 |
| 物模型 | `POST /api/products/{id}/events` | 创建事件 |
| 物模型 | `PUT/DELETE /api/events/{id}` | 更新/删除事件 |
| 设备 | `GET/POST /api/devices` | 设备列表/注册 |
| 设备 | `GET/PUT/DELETE /api/devices/{id}` | 设备详情/更新/删除 |
| 影子 | `GET /api/devices/{id}/shadow` | 获取设备影子 |
| 影子 | `PUT /api/devices/{id}/shadow/desired` | 更新期望状态 |
| 遥测 | `GET /api/telemetry/latest/{deviceId}` | 最新遥测 |
| 遥测 | `GET /api/telemetry/history/{deviceId}` | 遥测历史 |
| 命令 | `POST /api/commands/devices/{deviceId}` | 下发命令 |
| 命令 | `GET /api/commands` | 命令列表 |
| 命令 | `GET /api/commands/{commandId}` | 命令详情 |
| 告警 | `GET/POST /api/alerts/rules` | 告警规则列表/创建 |
| 告警 | `PUT/DELETE /api/alerts/rules/{id}` | 规则更新/删除 |
| 告警 | `GET /api/alerts/records` | 告警记录列表 |
| 告警 | `PUT /api/alerts/records/{id}/confirm` | 确认告警 |
| 事件 | `GET /api/events` | 全部事件日志 |
| 事件 | `GET /api/devices/{id}/events` | 设备事件日志 |
| 连接日志 | `GET /api/connect-logs` | 连接日志列表 |
| MQTT | `GET /api/mqtt/access/{deviceId}` | MQTT 连接信息 |
| MQTT | `POST /api/mqtt/simulate/{deviceId}/*` | 5 种模拟器 |
| 看板 | `GET /api/dashboard/summary` | 统计摘要 |
| 健康 | `GET /api/health` | 健康检查 |
