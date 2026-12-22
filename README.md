# 支付教学实验室（Payment Reliability Lab）

一个用于教学与课堂演示的支付系统全栈 Demo，围绕「钱不能错」这条主线，把幂等、状态机、Outbox、回调验签、主动查单、复式记账、退款和对账串成一条可运行、可观察的完整链路。

项目默认使用内存数据库和本地模拟渠道，**不依赖 MySQL、Redis、RocketMQ 等外部中间件，克隆后即可启动**；所有渠道均为模拟实现，不会连接真实支付服务。

> 本项目仅用于教学演示，不是生产级支付系统。生产落地前必须完成安全、合规、可靠性和资金控制等专项评审。

## 功能亮点

| 模块 | 说明 |
| --- | --- |
| 服务端计价 | 金额以「分」为单位的整数存储和传输，服务端根据商品目录重新计价，不信任前端金额 |
| 持久化幂等 | `Idempotency-Key` + 请求指纹 + 数据库唯一约束；同键同参返回原单，同键改参返回 409 |
| 支付状态机 | `CREATED → PAYING → PROCESSING → SUCCESS / FAILED / CLOSED`，退款状态独立流转；所有更新使用 CAS + 版本号 |
| 回调安全 | HMAC-SHA256 验签、时间戳窗口、nonce 防重放、金额/商户/交易号校验 |
| 异常场景演示 | 成功、失败、回调丢失、渠道超时、重复回调、乱序回调六种场景一键触发 |
| Outbox 模式 | 业务状态、账本、Outbox 事件在同一本地事务提交；定时 Relay 投递，消费端按事件 ID 幂等 |
| 主动查单与关单 | 回调丢失或结果未知时主动查询渠道；关单前先查渠道，已支付订单不会被误关 |
| 复式记账 | 支付成功写入等额借贷两条分录，唯一约束防止重复入账；余额渠道使用条件更新防超扣 |
| 独立退款 | 退款单独立幂等键，支持部分/全额退款，累计退款金额不得超过原单 |
| T+1 对账 | 按订单号归并比对，输出「仅渠道有」「仅本地有」「金额不一致」三类差异 |
| 动态收银台 | 渠道配置由后端下发并经 Zod 运行期校验，渠道组件懒加载，新增渠道无需改动主流程 |
| 前端可靠性 | 幂等键存 `sessionStorage` 跨刷新复用、请求级去重、指数退避 + 抖动轮询、页面可见性感知、取消在途请求防竞态 |

## 技术栈

| 端 | 技术 | 许可证 |
| --- | --- | --- |
| 后端 | Java 17、Spring Boot 3.3.6、Spring Web、Validation、Spring Data JPA、Actuator、H2 | Apache-2.0 / EPL-2.0 / MPL-2.0 |
| 前端 | Vue 3、TypeScript、Vite、Pinia、Axios、Zod | MIT / Apache-2.0 |
| 测试 | JUnit 5、Spring Boot Test、Vitest | EPL-2.0 / MIT |

完整依赖许可说明见 [NOTICE](NOTICE)，项目代码采用 [Apache License 2.0](LICENSE)。项目未引入闭源支付 SDK、外部图片、图标字体或商业 UI 素材。

## 项目结构

```text
payment-demo/
├── backend/                         # Spring Boot 3 后端
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/rain/paymentdemo/
│       │   ├── config/              # Clock、CORS、演示数据初始化
│       │   ├── domain/              # 支付单、渠道单、账本、Outbox、退款等实体
│       │   ├── repository/          # JPA 仓储与 CAS / 条件更新
│       │   ├── service/             # 状态机、幂等、回调、查单、关单、退款、对账、Relay
│       │   └── web/                 # Controller、DTO、RFC7807 异常处理
│       ├── main/resources/application.yml
│       └── test/                    # 集成测试
├── frontend/                        # Vue 3 + TypeScript 前端
│   ├── package.json
│   ├── vite.config.ts               # 开发代理 /api、/actuator → 8080
│   └── src/
│       ├── api/                     # Axios 实例、Zod 契约、接口封装
│       ├── components/              # 收银台、支付结果、教学观测面板、渠道组件
│       ├── composables/             # 退避轮询 Hook
│       ├── lib/                     # 金额工具、状态机、会话幂等键
│       └── stores/                  # Pinia 支付 Store
├── start-demo.ps1                   # Windows 一键启动
├── start-demo.sh                    # Linux / macOS 一键启动
├── verify-demo.ps1                  # 一键运行全部测试与构建
├── LICENSE
└── NOTICE
```

## 环境要求

- JDK 17+
- Maven 3.8+
- Node.js 18+（建议 20+）与 npm

## 快速开始

### 方式一：一键启动

Windows（PowerShell）：

```powershell
# 在项目根目录（payment-demo）下执行
.\start-demo.ps1
```

Linux / macOS：

```bash
cd payment-demo
sh start-demo.sh
```

脚本会在两个独立终端中启动后端和前端；首次运行会自动执行前端 `npm install`。Windows 脚本支持 `-SkipInstall` 跳过依赖安装。

### 方式二：手动启动

后端（终端 1）：

```bash
cd backend
mvn spring-boot:run
```

前端（终端 2）：

```bash
cd frontend
npm install
npm run dev
```

启动后访问：

| 地址 | 说明 |
| --- | --- |
| http://localhost | 支付教学实验室页面（80 端口） |
| http://localhost:8080 | 后端 API |
| http://localhost:8080/actuator/health | 后端健康检查 |

> 前端开发服务器通过 Vite 将 `/api` 和 `/actuator` 代理到 `http://localhost:8080`，默认端口为 `80`（在 `frontend/vite.config.ts` 中配置）。后端 CORS 允许 `http://localhost` 与 `http://127.0.0.1`。
>
> 提示：在 Linux / macOS 上监听 80 端口通常需要 `sudo` 或为 Node 进程授予低端口绑定权限；Windows 下若 80 端口已被 IIS 等程序占用，请先释放端口或调整 `vite.config.ts` 中的端口配置。

## 课堂演示指南

页面左侧是收银台，右侧展示服务端支付视图，下方「教学观测」区域实时展示状态流转、Outbox、渠道回调、内部通知、借贷账本和退款记录。

### 演示场景

选择商品和渠道后点击「创建并发起支付」，在 Mock 渠道下可选择以下场景：

| 场景 | 演示效果 | 观察重点 |
| --- | --- | --- |
| `SUCCESS` | 渠道回调成功，订单变为 `SUCCESS` | 状态流转、两条借贷分录、Outbox 事件与内部通知 |
| `FAILED` | 渠道明确失败，订单变为 `FAILED` | 失败不会产生账本记录 |
| `DUPLICATE_CALLBACK` | 同一成功回调投递两次 | 渠道回调按 nonce 去重后只保留一条，账本仍只有两条 |
| `OUT_OF_ORDER` | 先收到成功回调，再收到迟到的失败回调 | 成功状态不被覆盖，终态不可逆 |
| `CALLBACK_LOST` | 渠道已成功但回调未送达，本地仍为 `PAYING` | 先点「发起对账」看到渠道单边差异，再点「主动查单」收敛为 `SUCCESS` |
| `TIMEOUT` | 渠道超时、结果未知，本地进入 `PROCESSING` | 超时不等于失败；点「主动查单」确认最终结果 |

推荐课堂顺序：`SUCCESS` → `DUPLICATE_CALLBACK` → `OUT_OF_ORDER` → `CALLBACK_LOST`（配合对账与查单）→ 退款 → 余额支付。

### 退款与关单

- 支付成功后，在「退款演示」区域输入元金额或点击「全额退款」，页面会精确转换为分字符串提交，并携带独立的退款幂等键。
- 未支付的订单可点击「安全关单」；后端会先查询渠道状态，若渠道已支付成功则推进为 `SUCCESS`，不会误关。
- 支付成功订单的「安全关单」按钮不可用。

### 余额渠道

选择 `BALANCE` 渠道时，系统使用数据库条件更新 `balance_fen >= amount` 原子扣款，并写入借贷账本。演示用户 `demo-user` 启动时默认余额为 10,000.00 元（`1,000,000` 分）。余额渠道不提供故障场景，异常场景请使用 Mock 渠道演示。

### 签名回调（可选演示）

除内置场景外，后端还提供手动回调入口 `POST /api/demo/channels/callbacks`，用于演示验签和防重放。请求需携带以下请求头：

| 请求头 | 说明 |
| --- | --- |
| `X-Timestamp` | Unix 秒级时间戳，默认允许前后 300 秒偏差 |
| `X-Nonce` | 单次回调唯一随机串 |
| `X-Signature` | 小写十六进制 HMAC-SHA256 签名 |

签名内容为 `timestamp + "\n" + nonce + "\n" + rawBody`，使用配置项 `payment.hmac-secret` 作为密钥。请求体字段：

```json
{
  "orderNo": "支付订单号",
  "channelTradeNo": "渠道交易号",
  "amountFen": "1990",
  "result": "SUCCESS"
}
```

## API 说明

所有错误响应采用 RFC 7807 `application/problem+json` 格式，包含 `code`、`title`、`detail` 等字段，便于前端统一处理。

### 商品与渠道

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| `GET` | `/api/products` | 查询商品目录，返回 `code`、`name`、`priceFen` |
| `GET` | `/api/payments/channels` | 查询支付渠道，返回 `code`、`label`、`description`、`enabled`、`minFen`、`maxFen`、`kind` |

内置商品：

| 商品编码 | 名称 | 价格（分） |
| --- | --- | --- |
| `PAYMENT_BASICS` | 支付核心概念教学包 | 1990 |
| `IDEMPOTENCY_GUIDE` | 幂等与状态机实战指南 | 4990 |
| `OUTBOX_WORKSHOP` | Outbox 与对账实验手册 | 9900 |

内置渠道：`MOCK_WECHAT`（模拟微信支付）、`MOCK_ALIPAY`（模拟支付宝）、`BALANCE`（余额支付）。

### 支付主流程

| 方法 | 路径 | 请求头 / 请求体 | 说明 |
| --- | --- | --- | --- |
| `POST` | `/api/payments` | `Idempotency-Key`；`{merchantOrderNo, userId, productCode, quantity, channel}` | 创建支付单；服务端计价，同键同参幂等，同键改参返回 409 |
| `GET` | `/api/payments/{orderNo}` | — | 查询支付单 |
| `GET` | `/api/payments/{orderNo}/details` | — | 查询支付单及账本、Outbox、回调、通知、渠道状态、退款等详情 |
| `POST` | `/api/payments/{orderNo}/prepay` | — | 预支付；`CREATED → PAYING`；余额渠道在此完成扣款并成功 |
| `POST` | `/api/payments/{orderNo}/query` | — | 主动向渠道查单，并复用回调处理路径推进状态 |
| `POST` | `/api/payments/{orderNo}/close` | — | 安全关单；先查渠道，已成功则推进为成功，不覆盖 |
| `POST` | `/api/payments/{orderNo}/refunds` | `Idempotency-Key`；`{amountFen}` | 独立幂等退款，支持部分/全额退款，禁止超退 |

### 演示与对账接口

| 方法 | 路径 | 请求体 | 说明 |
| --- | --- | --- | --- |
| `POST` | `/api/demo/channels/{orderNo}/execute` | `{scenario}` | 执行 Mock 渠道场景，`scenario` 取值见上表 |
| `POST` | `/api/demo/channels/callbacks` | 原始回调 JSON | 手动签名回调，校验 `X-Timestamp`、`X-Nonce`、`X-Signature` |
| `POST` | `/api/demo/reconcile` | — | 执行对账，返回 `onlyInChannel`、`onlyInLocal`、`amountDiff` |

### 调用示例

```bash
# 1. 创建支付单
curl -X POST http://localhost:8080/api/payments \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: demo-key-001" \
  -d '{
    "merchantOrderNo": "M-DEMO-001",
    "userId": "demo-user",
    "productCode": "PAYMENT_BASICS",
    "quantity": 1,
    "channel": "MOCK_WECHAT"
  }'

# 2. 预支付
curl -X POST http://localhost:8080/api/payments/{orderNo}/prepay

# 3. 触发“重复回调”场景
curl -X POST http://localhost:8080/api/demo/channels/{orderNo}/execute \
  -H "Content-Type: application/json" \
  -d '{"scenario":"DUPLICATE_CALLBACK"}'

# 4. 查看支付详情（账本、Outbox、回调、通知）
curl http://localhost:8080/api/payments/{orderNo}/details

# 5. 退款 5.00 元
curl -X POST http://localhost:8080/api/payments/{orderNo}/refunds \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: refund-key-001" \
  -d '{"amountFen":"500"}'
```

## 核心设计说明

### 状态机

```text
CREATED ──prepay──▶ PAYING ──回调成功/查单成功──▶ SUCCESS ──退款──▶ REFUNDING ──▶ REFUNDED
   │                  │  │                          │                    │
   │                  │  └──明确失败──▶ FAILED       └──部分退款成功──▶ SUCCESS
   │                  └──渠道超时──▶ PROCESSING ──查单──▶ SUCCESS / FAILED / CLOSED
   └──安全关单──▶ CLOSED
```

- 所有状态推进使用 `WHERE status = ? AND version = ?` 的 CAS 条件更新，影响行数为 1 才生效。
- `SUCCESS`、`FAILED`、`CLOSED`、`REFUNDED` 为终态，不会被重复或乱序回调覆盖。
- 迟到的成功回调若遇到已关闭订单，不会直接改账，差异会被对账识别并保留处理痕迹。

### 幂等与回调

- 创建支付单时，数据库对 `idempotencyKey`、`merchantOrderNo` 建唯一约束，并保存请求指纹；并发插入冲突后回读原单并校验指纹。
- 渠道回调先验签、校验时间窗和金额，再按 `nonce` 持久化去重，最后通过 CAS 推进状态。
- 状态变更、借贷分录和 Outbox 事件在同一个本地事务中提交，避免「订单成功但消息丢失」。

### Outbox 与最终一致

- Outbox 事件与业务写入同事务落库，默认每秒由 Relay 扫描待发送事件。
- Relay 投递后标记 `SENT`；若投递后标记前宕机，下轮会重发，消费端按 `eventId` 唯一约束幂等。
- 回调丢失或结果未知时，定时任务会扫描超过阈值的 `PAYING` / `PROCESSING` 订单主动查单。

### 金额与账本

- 金额全程使用整数「分」，后端 `long`，前端字符串 + `BigInt` 格式化，禁止浮点运算。
- 支付成功写入 `CHANNEL_CLEARING` 借方和 `MERCHANT:{userId}` 贷方两条等额分录，唯一约束防止重复入账。
- 余额支付使用 `balance_fen >= amount` 条件更新防超扣；退款与支付使用独立的幂等记录。

## 配置项

配置文件位于 `backend/src/main/resources/application.yml`，可通过 Spring Boot 标准方式（环境变量或启动参数）覆盖：

| 配置项 | 默认值 | 说明 |
| --- | --- | --- |
| `server.port` | `8080` | 后端端口 |
| `spring.datasource.url` | `jdbc:h2:mem:paymentdemo;...` | H2 内存数据库，重启后数据清空 |
| `payment.hmac-secret` | `local-demo-only-change-me-in-production` | 回调 HMAC 密钥，**仅用于本地演示，生产必须替换** |
| `payment.callback-max-skew-seconds` | `300` | 回调时间戳允许偏差（秒） |
| `payment.auto-query-after-seconds` | `10` | 订单停留在 `PAYING` / `PROCESSING` 超过该秒数后触发自动查单 |
| `payment.scheduling.enabled` | `true` | 是否开启 Outbox Relay 与自动查单定时任务 |
| `payment.scheduling.outbox-fixed-delay-ms` | `1000` | Outbox Relay 扫描间隔（毫秒） |
| `payment.scheduling.auto-query-fixed-delay-ms` | `5000` | 自动查单扫描间隔（毫秒） |

例如关闭定时任务（测试或手动演示场景）：

```bash
mvn spring-boot:run -Dspring-boot.run.arguments="--payment.scheduling.enabled=false"
```

## 测试与验证

Windows 一键验证：

```powershell
.\verify-demo.ps1
```

或分别执行：

```bash
cd backend && mvn clean test
cd frontend && npm run test && npm run build
```

当前测试覆盖：

- 后端 18 项集成测试：幂等创建与请求指纹、回调验签与防重放、重复回调只记一次账、乱序回调不覆盖成功、提前到达的成功回调、丢回调对账与主动查单收敛、超时不判失败、安全关单、余额条件扣减、退款独立幂等与防超退、Outbox 投递与消费端幂等、CORS 预检、RFC 7807 错误响应。
- 前端 11 项单元测试：金额格式化与元分转换、支付状态机合法与非法流转。
- 前端 `vue-tsc --noEmit` 类型检查与 Vite 生产构建。

## 已知边界与生产注意事项

- 仅使用 H2 内存库和本地模拟渠道，重启后数据清空；生产需要替换为持久化数据库、真实消息队列和渠道适配实现。
- 默认使用 `create-drop` 自动建表，生产应改为 Flyway / Liquibase 等迁移方案。
- 当前对账接口只输出差异，不自动补单或改账；真实系统需配套差错池、人工审核与审计留痕。
- 演示用 `payment.hmac-secret` 写在配置文件中，生产必须使用 KMS 等密钥管理方案，并开启 HTTPS。
- 未实现真实渠道 SDK、分布式锁、分库分表、热点账户拆分、多活容灾等生产级能力；这些是课堂延伸讨论内容，不在本 Demo 范围内。
- 本项目不构成任何支付、合规或资金安全建议，请勿直接用于生产环境。

## 关于作者

- 更多项目，请关注公众号：**Rain的Java大神之路**
- 技术主站：<https://www.javadashen.com>

Copyright (c) 2026 Rain的Java大神之路
