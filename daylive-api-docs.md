# DayLive AI 日记微信小程序 — 接口文档

> **文档版本**：v1.0（对应框架大纲 v2.5）
> **更新日期**：2026-10-13
> **基础路径**：`https://api.yourdomain.com`

---

## 通用约定

| 项 | 说明 |
|----|------|
| 鉴权方式 | 所有需登录接口 Header：`Authorization: Bearer <access_token>` |
| 统一返回格式 | `{ "code": 0, "message": "ok", "data": { ... } }` |
| 分页参数 | `pageNum`（从 1 开始）+ `pageSize` |
| 客户端版本 | 请求头必须携带 `X-Client-Version: <版本号>`（如 `1.2.0`），低于配置中心"最低支持版本"时返回 `40006` |
| 接口版本策略 | 路径不带版本号，遵循「只加不减」原则；破坏性变更新开路径或用 `X-Client-Version` 分流 |
| 越权校验 | 所有写操作必须校验数据归属当前用户 |

### 特殊说明

- **`POST /api/chat/send`** 为 SSE 流式接口，**不适用**统一 JSON 返回格式，详见下方「SSE 事件契约」章节
- **SSE 连接前的失败**（未登录、越权、限流、内容审核不通过）仍返回 JSON + 错误码，不建立 SSE 连接
- **SSE 连接后的失败**只能用 `event: error` 帧表达（HTTP 状态码已是 200）

---

## 错误码表

| code | message | 说明 |
|------|---------|------|
| 0 | ok | 成功 |
| 40000 | 参数错误 | 请求参数校验失败 |
| 40001 | 未登录 / Token 无效 | Token 缺失、过期或格式错误 |
| 40002 | Token 已过期 | access_token 过期，需刷新 |
| 40003 | 无权限 / 越权 | 访问不属于自己的数据 |
| 40004 | 账号被禁用 | 用户状态异常 |
| 40005 | 账号已注销 | 冷静期内可恢复 |
| 40006 | 客户端版本过低 | 低于最低支持版本，需强制更新 |
| 40010 | 内容违规 | msgSecCheck 审核不通过 |
| 40011 | 昵称违规 | 昵称含敏感词 |
| 40020 | 超过配额 | AI 对话次数已用完 |
| 40021 | 请求过于频繁 | 触发限流规则 |
| 40030 | 手机号已绑定 | 该手机号已被其他账号使用 |
| 40031 | 手机号授权失败 | 微信手机号授权异常 |
| 40040 | 时间线不存在 | 指定日期无时间线记录或已删除 |
| 40041 | 消息不存在 | 消息 ID 无效 |
| 40042 | 日记不存在 | 日记 ID 无效或已删除 |
| 40043 | 今日日记已存在 | 当日日记已成功且无重生成需求 |
| 40044 | 当前不可操作 | 消息正在流式生成中，需先停止 |
| 40050 | 文件过大 | 超出大小限制 |
| 40051 | 文件格式不支持 | 图片/语音格式错误 |
| 40052 | OSS 签名失败 | 获取上传凭证失败 |
| 40060 | 订阅额度不足 | 一次性订阅条数已用完 |
| 40061 | 订阅模板无效 | 模板 ID 不存在或未配置 |
| 50000 | 服务器内部错误 | 通用系统异常 |
| 50001 | AI 服务不可用 | 大模型接口调用失败 |
| 50002 | AI 响应超时 | 大模型响应超时 |
| 50003 | ASR 识别失败 | 语音识别异常 |
| 50010 | 微信接口调用失败 | msgSecCheck / 订阅消息等微信 API 异常 |
| 50020 | 数据库操作失败 | DB 异常 |
| 50030 | 系统繁忙 | 服务降级中，请稍后重试 |

---

# 一、C 端接口（小程序）

---

## 1.1 认证模块

### 微信登录

| 项 | 值 |
|----|----|
| **Path** | `/api/auth/login-by-code` |
| **Method** | POST |
| **是否需登录** | ❌ |
| **接口描述** | 用微信 `wx.login()` 拿到的 `code` 换取 `access_token` + `refresh_token` |

**请求参数（Body - JSON）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| code | string | 是 | 微信登录凭证 code |

**返回数据**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| access_token | string | 成功时必填 | 2h 有效期 |
| refresh_token | string | 成功时必填 | 7d 有效期 |
| expires_in | integer | 成功时必填 | access_token 剩余秒数 |
| user | object | 成功时必填 | 用户基础信息（见 UserInfo 简化版） |
| canRestore | boolean | 注销态返回 true | 是否可撤销注销 |
| restore_deadline | string | canRestore=true 时返回 | 冷静期截止日期 `YYYY-MM-DD` |

> **特殊逻辑**：若该 openid 处于注销冷静期（`user.deleted > 0`），返回 `40005` + `canRestore=true` + `restore_deadline`，**不发 Token**，引导调撤销注销接口。

---

### 撤销注销（注销态验证）

| 项 | 值 |
|----|----|
| **Path** | `/api/auth/account/cancel-request` |
| **Method** | POST |
| **是否需登录** | ❌ |
| **接口描述** | 凭 code + 用户二次确认，恢复注销中的账号并直接签发 Token |

**请求参数（Body - JSON）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| code | string | 是 | 微信登录凭证 code（新的） |

**返回数据**：同微信登录（成功时返回 access_token + refresh_token）

---

### 撤销注销（已登录态取消）

| 项 | 值 |
|----|----|
| **Path** | `/api/auth/account/cancel` |
| **Method** | POST |
| **是否需登录** | ✅ |
| **接口描述** | 已登录状态下直接恢复（deleted 重置为 0） |

**返回数据**：`{ "ok": true }`

---

### 刷新 Token

| 项 | 值 |
|----|----|
| **Path** | `/api/auth/refresh` |
| **Method** | POST |
| **是否需登录** | ❌ |
| **接口描述** | 用 refresh_token 换新 access_token |

**请求参数（Body - JSON）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| refresh_token | string | 是 | 刷新令牌 |

**返回数据**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| access_token | string | 是 | 新的 access_token |
| expires_in | integer | 是 | 剩余秒数 |

---

### 退出登录

| 项 | 值 |
|----|----|
| **Path** | `/api/auth/logout` |
| **Method** | POST |
| **是否需登录** | ✅ |
| **接口描述** | access_token + refresh_token 同时加入黑名单 |

**返回数据**：`{ "ok": true }`

---

### 账号注销申请

| 项 | 值 |
|----|----|
| **Path** | `/api/auth/account` |
| **Method** | DELETE |
| **是否需登录** | ✅ |
| **接口描述** | 软删除账号，30 天冷静期 |

**返回数据**：`{ "deadline": "YYYY-MM-DD" }`（冷静期截止日期）

---

## 1.2 对话模块（当天时间线）

### 今日时间线

| 项 | 值 |
|----|----|
| **Path** | `/api/chat/today` |
| **Method** | GET |
| **是否需登录** | ✅ |
| **接口描述** | 获取当天时间线（不存在则自动创建） |

**请求参数**：无

**返回数据**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| sessionId | long | 是 | 时间线 ID |
| belongDate | string | 是 | 归属日期 `YYYY-MM-DD` |
| messageCount | integer | 是 | 当天消息数 |
| diaryStatus | integer | 是 | 日记状态（0生成中/1成功/2失败/3需重算） |
| summaryStatus | integer | 是 | 摘要状态 |
| createdAt | string | 是 | 创建时间 `yyyy-MM-dd HH:mm:ss` |

---

### 历史时间线

| 项 | 值 |
|----|----|
| **Path** | `/api/chat/sessions` |
| **Method** | GET |
| **是否需登录** | ✅ |
| **接口描述** | 按日期分页回看历史时间线（只读） |

**请求参数（Query）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| pageNum | integer | 否 | 默认 1 |
| pageSize | integer | 否 | 默认 20 |

**返回数据**（分页）

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| list | array | 是 | 时间线列表 |
| ├─ belongDate | string | 是 | 归属日期 |
| ├─ messageCount | integer | 是 | 消息数 |
| ├─ diaryStatus | integer | 是 | 日记状态 |
| total | long | 是 | 总数 |

---

### 发送消息（SSE 流式）

| 项 | 值 |
|----|----|
| **Path** | `/api/chat/send` |
| **Method** | POST |
| **是否需登录** | ✅ |
| **Content-Type** | `text/event-stream; charset=utf-8` |
| **接口描述** | 发送消息，SSE 流式返回 AI 回复（详见下方「SSE 事件契约」） |

**请求参数（Body - JSON）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| msg_id | string | 是 | 客户端生成的用户消息 ID（幂等用） |
| turn_id | string | 是 | 轮次 ID（用于取消、记忆关联） |
| content | string | 条件必传 | 文本内容（message_type=text 时） |
| message_type | string | 是 | `text` / `image` / `audio` |
| media_url | string | 条件必传 | 媒体文件 URL（image/audio 时） |

---

### 消息列表

| 项 | 值 |
|----|----|
| **Path** | `/api/chat/messages` |
| **Method** | GET |
| **是否需登录** | ✅ |
| **接口描述** | 指定日期的消息列表（按时间倒序，不含已删除） |

**请求参数（Query）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| belongDate | string | 是 | 归属日期 `YYYY-MM-DD` |
| pageNum | integer | 否 | 默认 1 |
| pageSize | integer | 否 | 默认 20 |

**返回数据**（分页 list，每项结构见 ChatMessage）

---

### 获取消息详情

| 项 | 值 |
|----|----|
| **Path** | `/api/chat/messages/{msgId}` |
| **Method** | GET |
| **是否需登录** | ✅ |
| **接口描述** | 单条消息详情（断流续传 / ASR 结果轮询） |

**路径参数**：`msgId` - 消息 ID

**返回数据（ChatMessage）**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| id | long | 是 | 消息主键 |
| turnId | string | 是 | 轮次 ID |
| role | string | 是 | `user` / `assistant` / `system` |
| messageType | string | 是 | `text` / `image` / `audio` |
| content | string | 否 | 文本内容（已生成时） |
| mediaUrl | string | 否 | 媒体签名访问 URL |
| asrText | string | 否 | 语音 ASR 识别结果 |
| generateStatus | integer | 是 | 生成状态（0生成中/1完成/2失败/3已取消） |
| excludeFromDiary | integer | 是 | 是否不写入日记（0否/1是） |
| aigcMarked | integer | 是 | AI 生成标识（0否/1是） |
| createdAt | string | 是 | 创建时间 |

---

### 删除消息

| 项 | 值 |
|----|----|
| **Path** | `/api/chat/messages/{msgId}` |
| **Method** | DELETE |
| **是否需登录** | ✅ |
| **接口描述** | 删除单条消息（正文清除 + 媒体删除 + 级联回收事件/记忆/摘要） |

**路径参数**：`msgId` - 消息 ID

**返回数据**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| needRegenerateDiary | boolean | 是 | 是否需要重新生成当天日记 |

---

### 不进日记

| 项 | 值 |
|----|----|
| **Path** | `/api/chat/messages/{msgId}/exclude-from-diary` |
| **Method** | POST |
| **是否需登录** | ✅ |
| **接口描述** | 标记该条消息不写入日记/摘要/记忆（不删消息）；若当天日记已生成则置 `diary.status=3`（需重算） |

**路径参数**：`msgId` - 消息 ID

**返回数据**：`{ "ok": true, "diaryStatus": 3 }`（diaryStatus 可能不变）

---

### 取消不进日记

| 项 | 值 |
|----|----|
| **Path** | `/api/chat/messages/{msgId}/include-in-diary` |
| **Method** | POST |
| **是否需登录** | ✅ |
| **接口描述** | 取消标记，恢复该消息进入日记/摘要/记忆 |

**路径参数**：`msgId` - 消息 ID

**返回数据**：`{ "ok": true }`

---

### 取消生成

| 项 | 值 |
|----|----|
| **Path** | `/api/chat/cancel` |
| **Method** | POST |
| **是否需登录** | ✅ |
| **接口描述** | 停止当前流式生成（保留已生成片段）；Java → Python 同步通知 + WebClient 断开 |

**请求参数（Body - JSON）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| turnId | string | 是 | 要取消的轮次 ID |

**返回数据**：`{ "ok": true }`（幂等，即使任务已完成也返回 OK）

---

### 清空上下文

| 项 | 值 |
|----|----|
| **Path** | `/api/chat/context/reset` |
| **Method** | POST |
| **是否需登录** | ✅ |
| **接口描述** | 清 Redis 对话上下文，不删历史消息（替代"新建会话"） |

**返回数据**：`{ "ok": true }`

---

### ASR 重试

| 项 | 值 |
|----|----|
| **Path** | `/api/chat/messages/{msgId}/asr-retry` |
| **Method** | POST |
| **是否需登录** | ✅ |
| **接口描述** | 语音消息 ASR 识别失败时手动重试 |

**路径参数**：`msgId` - 消息 ID

**返回数据**：`{ "ok": true }`（异步，结果通过轮询消息详情获取）

---

## SSE 事件契约（`POST /api/chat/send`）

**响应头**
```
Content-Type: text/event-stream; charset=utf-8
Cache-Control: no-cache
X-Accel-Buffering: no
```

### 帧格式

帧分隔符：`\n\n`；字段行 `event:` / `data:`；`data` 恒为单行 JSON。

---

#### 1. meta 帧（第 1 帧，必发）

前端据此拿到助手消息 ID，助手消息此时已入库（空内容占位）。

```
event: meta
data: {"msgId":"a1b2c3d4","turnId":"t-8f3a","sessionId":1024,"belongDate":"2026-10-13"}
```

| 字段 | 类型 | 说明 |
|------|------|------|
| msgId | string | 助手消息 ID（后端生成） |
| turnId | string | 轮次 ID |
| sessionId | long | 时间线 ID |
| belongDate | string | 归属日期 |

---

#### 2. delta 帧（增量文本，多帧）

```
event: delta
data: {"seq":1,"text":"你好"}

event: delta
data: {"seq":2,"text":"，今天过得怎么样？"}
```

| 字段 | 类型 | 说明 |
|------|------|------|
| seq | integer | 序列号，用于检测丢帧/乱序 |
| text | string | **增量**片段（不是全量），前端自行拼接 |

---

#### 3. keep-alive 心跳帧（每 15s）

```
: keep-alive
```

以 `:` 开头的注释帧，前端必须忽略。

---

#### 4. done 帧（结束帧，必发；与 error 互斥）

```
event: done
data: {"msgId":"a1b2c3d4","finishReason":"stop","tokens":{"prompt":1234,"completion":56},"aigcMarked":1}
```

| 字段 | 类型 | 说明 |
|------|------|------|
| msgId | string | 助手消息 ID |
| finishReason | string | `stop`（正常）/ `length`（截断）/ `timeout`（超时）/ `cancelled`（用户取消） |
| tokens.prompt | integer | prompt token 数 |
| tokens.completion | integer | completion token 数 |
| aigcMarked | integer | AI 生成标识（1=是） |
| replayed | boolean | 幂等重发时为 true（同一 msgId 已完成） |

---

#### 5. error 帧（异常结束帧，可选）

```
event: error
data: {"code":50002,"message":"AI 响应超时","retryable":true}
```

| 字段 | 类型 | 说明 |
|------|------|------|
| code | integer | 错误码（复用 6.1 错误码表） |
| message | string | 错误描述 |
| retryable | boolean | 是否可自动重试 |

**可能的错误码**：40020（配额）/ 40021（限流）/ 50001（AI 不可用）/ 50002（超时）/ 50003（ASR 失败）/ 50030（降级）

---

### SSE 关键约定

| 项 | 约定 |
|---|---|
| 首帧 | 必须先发 `meta`，助手消息已入库占位 |
| 增量拼接 | `delta.text` 是增量片段，前端自行拼接 |
| 取消 | 前端点「停止」→ `POST /api/chat/cancel` → 服务端发 `done(cancelled)` → 前端 abort RequestTask |
| 断线恢复 | 不重连 SSE，改用 `GET /api/chat/messages/{msgId}` 拉最终结果，1s→3s→5s 退避，最多 30s |
| 幂等重发 | 同一 msgId 已完成时只回 `meta` + 单帧 `done`（replayed: true） |

---

## 1.3 日记模块

### 日记列表

| 项 | 值 |
|----|----|
| **Path** | `/api/diaries` |
| **Method** | GET |
| **是否需登录** | ✅ |
| **接口描述** | 分页查询，支持关键词/心情/事件类型筛选 |

**请求参数（Query）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| keyword | string | 否 | 关键词搜索（标题/内容） |
| mood | string | 否 | 心情枚举（见 7.5） |
| eventType | string | 否 | 事件类型枚举 |
| startDate | string | 否 | 起始日期 `YYYY-MM-DD` |
| endDate | string | 否 | 结束日期 |
| pageNum | integer | 否 | 默认 1 |
| pageSize | integer | 否 | 默认 20 |

**返回数据**（分页 list）

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| id | long | 是 | 日记主键 |
| belongDate | string | 是 | 归属日期 |
| title | string | 是 | 标题 |
| mood | string | 否 | 心情 |
| wordCount | integer | 是 | 字数 |
| status | integer | 是 | 状态（0生成中/1成功/2失败/3需重算） |
| eventCount | integer | 是 | 关联事件数 |
| createdAt | string | 是 | 创建时间 |

---

### 日记详情

| 项 | 值 |
|----|----|
| **Path** | `/api/diaries/{id}` |
| **Method** | GET |
| **是否需登录** | ✅ |
| **接口描述** | 日记详情（含事件列表、原始对话摘要） |

**路径参数**：`id` - 日记 ID

**返回数据**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| id | long | 是 | 日记主键 |
| belongDate | string | 是 | 归属日期 |
| title | string | 是 | 标题 |
| content | string | 是 | 正文 |
| mood | string | 否 | 心情枚举 |
| weather | string | 否 | 天气描述 |
| wordCount | integer | 是 | 字数 |
| status | integer | 是 | 状态 |
| aigcMarked | integer | 是 | AI 生成标识 |
| events | array | 否 | 事件列表 |
| ├─ eventType | string | 是 | 事件类型 |
| ├─ eventName | string | 是 | 事件名称 |
| ├─ eventTime | string | 否 | 事件时间 `HH:mm` |
| ├─ location | string | 否 | 地点 |
| ├─ emotion | string | 否 | 情感倾向 |
| ├─ summary | string | 否 | 摘要 |
| generatedAt | string | 否 | AI 生成时间 |
| createdAt | string | 是 | 创建时间 |

---

### 触发日记生成

| 项 | 值 |
|----|----|
| **Path** | `/api/diaries/generate` |
| **Method** | POST |
| **是否需登录** | ✅ |
| **接口描述** | 按 belong_date 聚合当天有效消息异步触发生成，返回任务 ID |

**请求参数（Body - JSON）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| diary_date | string | 否 | 指定日期，默认"昨天" |

**返回数据**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| taskId | string | 是 | 异步任务 ID（`async_retry_task.id`） |
| diaryId | long | 否 | 日记 ID（已存在时） |

---

### 重新生成日记

| 项 | 值 |
|----|----|
| **Path** | `/api/diaries/{id}/regenerate` |
| **Method** | POST |
| **是否需登录** | ✅ |
| **接口描述** | 消息被删除/排除后覆盖重生成 |

**路径参数**：`id` - 日记 ID

**返回数据**：`{ "taskId": "xxx" }`

---

### 生成状态查询

| 项 | 值 |
|----|----|
| **Path** | `/api/diaries/generate/{taskId}` |
| **Method** | GET |
| **是否需登录** | ✅ |
| **接口描述** | 查询生成进度/结果 |

**路径参数**：`taskId` - 异步任务 ID

**返回数据**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| status | string | 是 | `pending` / `processing` / `success` / `failed` |
| progress | integer | 是 | 进度百分比 0-100 |
| diaryId | long | 否 | 成功后返回日记 ID |
| errorMessage | string | 否 | 失败时的错误信息 |

---

### 今日日记状态

| 项 | 值 |
|----|----|
| **Path** | `/api/diaries/today/status` |
| **Method** | GET |
| **是否需登录** | ✅ |
| **接口描述** | 今日是否已生成 + 状态 |

**返回数据**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| hasDiary | boolean | 是 | 今日是否已有日记 |
| status | integer | 是 | 日记状态 |
| diaryId | long | 否 | 日记 ID（hasDiary=true） |

---

### 更新日记

| 项 | 值 |
|----|----|
| **Path** | `/api/diaries/{id}` |
| **Method** | PUT |
| **是否需登录** | ✅ |
| **接口描述** | 编辑日记（标题/内容/心情/天气/事件） |

**路径参数**：`id` - 日记 ID

**请求参数（Body - JSON）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| title | string | 否 | 标题 |
| content | string | 否 | 正文 |
| mood | string | 否 | 心情枚举 |
| weather | string | 否 | 天气描述 |
| events | array | 否 | 事件数组（增删改） |

**返回数据**：`{ "ok": true }`

---

### 删除日记

| 项 | 值 |
|----|----|
| **Path** | `/api/diaries/{id}` |
| **Method** | DELETE |
| **是否需登录** | ✅ |
| **接口描述** | 软删除到回收站 |

**返回数据**：`{ "ok": true }`

---

### 日历数据

| 项 | 值 |
|----|----|
| **Path** | `/api/diaries/calendar` |
| **Method** | GET |
| **是否需登录** | ✅ |
| **接口描述** | 指定年月的日历标记数据（哪些天有日记） |

**请求参数（Query）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| yearMonth | string | 是 | `YYYY-MM` |

**返回数据**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| month | string | 是 | `YYYY-MM` |
| days | array | 是 | 标记列表 |
| ├─ date | string | 是 | `YYYY-MM-DD` |
| ├─ hasDiary | boolean | 是 | 是否有日记 |
| ├─ mood | string | 否 | 心情（有日记时） |

---

### 统计数据

| 项 | 值 |
|----|----|
| **Path** | `/api/diaries/stats` |
| **Method** | GET |
| **是否需登录** | ✅ |
| **接口描述** | 总数、连续打卡、本月统计 |

**返回数据**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| totalCount | long | 是 | 日记总数 |
| currentStreak | integer | 是 | 当前连续打卡天数 |
| maxStreak | integer | 是 | 历史最长连续天数 |
| thisMonthCount | integer | 是 | 本月日记数 |
| thisMonthWordCount | integer | 是 | 本月总字数 |

---

### 回收站列表

| 项 | 值 |
|----|----|
| **Path** | `/api/diaries/recycle` |
| **Method** | GET |
| **是否需登录** | ✅ |
| **接口描述** | 已删除日记列表（30 天冷静期内可恢复） |

**请求参数（Query）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| pageNum | integer | 否 | 默认 1 |
| pageSize | integer | 否 | 默认 20 |

**返回数据**（分页 list，带 `deletedAt` 字段）

---

### 恢复日记

| 项 | 值 |
|----|----|
| **Path** | `/api/diaries/{id}/restore` |
| **Method** | POST |
| **是否需登录** | ✅ |
| **接口描述** | 从回收站恢复 |

**返回数据**：`{ "ok": true }`

---

### 永久删除

| 项 | 值 |
|----|----|
| **Path** | `/api/diaries/{id}/permanent` |
| **Method** | DELETE |
| **是否需登录** | ✅ |
| **接口描述** | 彻底删除（不可恢复） |

**返回数据**：`{ "ok": true }`

---

### 申请导出

| 项 | 值 |
|----|----|
| **Path** | `/api/diaries/{id}/export` |
| **Method** | POST |
| **是否需登录** | ✅ |
| **接口描述** | 提交单篇日记导出任务（长图/PDF/纯文本） |

**路径参数**：`id` - 日记 ID

**请求参数（Body - JSON）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| exportType | string | 是 | `image`（长图）/ `pdf` / `text` |

**返回数据**：`{ "taskId": "xxx" }`

---

### 导出结果

| 项 | 值 |
|----|----|
| **Path** | `/api/diaries/export/{taskId}` |
| **Method** | GET |
| **是否需登录** | ✅ |
| **接口描述** | 查询导出状态；成功返回带签名的临时下载 URL（OSS 私有读，7 天过期） |

**返回数据**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| status | string | 是 | `pending` / `processing` / `success` / `failed` |
| downloadUrl | string | 成功时必填 | 签名下载 URL |
| expireAt | string | 成功时必填 | URL 过期时间 |

---

## 1.4 用户模块

### 用户信息

| 项 | 值 |
|----|----|
| **Path** | `/api/user/info` |
| **Method** | GET |
| **是否需登录** | ✅ |
| **接口描述** | 获取当前用户信息 |

**返回数据（UserInfo）**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| id | long | 是 | 用户主键 |
| openid | string | 是 | 微信 openid（脱敏显示） |
| nickname | string | 是 | 昵称 |
| avatar | string | 否 | 头像签名 URL |
| gender | integer | 否 | 性别（0未知/1男/2女） |
| phoneMasked | string | 否 | 手机号（脱敏） |
| createdAt | string | 是 | 注册时间 |

---

### 更新用户信息

| 项 | 值 |
|----|----|
| **Path** | `/api/user/info` |
| **Method** | PUT |
| **是否需登录** | ✅ |
| **接口描述** | 更新昵称/头像/性别（昵称需 msgSecCheck） |

**请求参数（Body - JSON）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| nickname | string | 否 | 新昵称 |
| avatarUrl | string | 否 | 头像 URL（先通过上传接口） |
| gender | integer | 否 | 性别 |

**返回数据**：`{ "ok": true }`

---

### 上传头像

| 项 | 值 |
|----|----|
| **Path** | `/api/user/avatar` |
| **Method** | POST |
| **是否需登录** | ✅ |
| **接口描述** | 头像上传（multipart/form-data） |

**请求参数**：`file`（multipart 文件）

**返回数据**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| avatarUrl | string | 是 | OSS 对象路径（签名访问另调 signed-url） |

---

### 绑定手机号

| 项 | 值 |
|----|----|
| **Path** | `/api/user/phone` |
| **Method** | POST |
| **是否需登录** | ✅ |
| **接口描述** | 用微信手机号授权 code 绑定 |

**请求参数（Body - JSON）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| code | string | 是 | `wx.getPhoneNumber` 回调的 code |

**返回数据**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| phoneMasked | string | 是 | 脱敏手机号 |

---

### 提醒设置

| 项 | 值 |
|----|----|
| **Path** | `/api/user/remind` |
| **Method** | GET |
| **是否需登录** | ✅ |
| **接口描述** | 获取每日提醒设置 |

**返回数据**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| enabled | boolean | 是 | 是否开启提醒 |
| remindTime | string | 否 | 提醒时间 `HH:mm` |

---

### 更新提醒设置

| 项 | 值 |
|----|----|
| **Path** | `/api/user/remind` |
| **Method** | PUT |
| **是否需登录** | ✅ |
| **接口描述** | 更新提醒开关 + 时间 |

**请求参数（Body - JSON）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| enabled | boolean | 是 | 是否开启 |
| remindTime | string | 条件必传 | 开启时必传，格式 `HH:mm` |

**返回数据**：`{ "ok": true }`

---

### 统计概览

| 项 | 值 |
|----|----|
| **Path** | `/api/user/stats/overview` |
| **Method** | GET |
| **是否需登录** | ✅ |
| **接口描述** | 用户维度统计（日记数/连续打卡/总字数等） |

**返回数据**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| diaryCount | long | 是 | 日记总数 |
| currentStreak | integer | 是 | 当前连续打卡天数 |
| totalWordCount | long | 是 | 历史总字数 |
| memoryCount | integer | 是 | 长期记忆条数 |

---

### 申请全量导出

| 项 | 值 |
|----|----|
| **Path** | `/api/user/data-export` |
| **Method** | POST |
| **是否需登录** | ✅ |
| **接口描述** | 申请导出全部个人数据（PIPL 可携带权） |

**返回数据**：`{ "taskId": "xxx" }`

---

### 全量导出结果

| 项 | 值 |
|----|----|
| **Path** | `/api/user/data-export/{taskId}` |
| **Method** | GET |
| **是否需登录** | ✅ |
| **接口描述** | 查询进度 + 下载 URL |

**返回数据**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| status | string | 是 | `pending` / `processing` / `success` / `failed` |
| downloadUrl | string | 成功时必填 | 签名下载 URL |
| expireAt | string | 成功时必填 | URL 过期时间 |

---

## 1.5 媒体上传模块

### 获取 OSS 签名

| 项 | 值 |
|----|----|
| **Path** | `/api/media/oss-policy` |
| **Method** | GET |
| **是否需登录** | ✅ |
| **接口描述** | 获取 OSS 直传策略（Bucket 私有读） |

**请求参数（Query）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| type | string | 是 | `image` / `audio` |

**返回数据**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| accessKeyId | string | 是 | OSS accessKeyId |
| policy | string | 是 | base64 编码的 policy |
| signature | string | 是 | 签名 |
| host | string | 是 | 上传域名 |
| dir | string | 是 | 用户目录（`user/{userId}/`） |
| expire | long | 是 | 过期时间戳 |

---

### 媒体访问签名

| 项 | 值 |
|----|----|
| **Path** | `/api/media/signed-url` |
| **Method** | GET |
| **是否需登录** | ✅ |
| **接口描述** | 为指定 objectKey 签发临时访问 URL（默认 10 分钟，仅限本人文件） |

**请求参数（Query）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| objectKey | string | 是 | OSS 对象路径 |
| expireSeconds | integer | 否 | 有效期，默认 600 |

**返回数据**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| url | string | 是 | 签名访问 URL |
| expireAt | string | 是 | 过期时间 |

---

## 1.6 订阅消息模块

### 授权记录

| 项 | 值 |
|----|----|
| **Path** | `/api/subscribe/auth` |
| **Method** | POST |
| **是否需登录** | ✅ |
| **接口描述** | 上报用户订阅授权结果（`wx.requestSubscribeMessage` 的 `tmplIds` 回调） |

**请求参数（Body - JSON）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| templateIds | array | 是 | 用户授权的模板 ID 列表 |

**返回数据**：`{ "ok": true }`

---

### 授权状态

| 项 | 值 |
|----|----|
| **Path** | `/api/subscribe/status` |
| **Method** | GET |
| **是否需登录** | ✅ |
| **接口描述** | 查询订阅剩余额度 |

**返回数据**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| remainCount | integer | 是 | 剩余可下发次数 |

---

## 1.7 记忆模块

### 记忆列表

| 项 | 值 |
|----|----|
| **Path** | `/api/memories` |
| **Method** | GET |
| **是否需登录** | ✅ |
| **接口描述** | 分页记忆列表，可按类型/重要度筛选 |

**请求参数（Query）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| memoryType | string | 否 | 记忆类型枚举 |
| importance | integer | 否 | 最低重要度 1-5 |
| pageNum | integer | 否 | 默认 1 |
| pageSize | integer | 否 | 默认 20 |

**返回数据**（分页 list）

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| id | long | 是 | 记忆主键 |
| memoryType | string | 是 | 类型枚举 |
| content | string | 是 | 记忆内容 |
| importance | integer | 是 | 重要度 1-5 |
| relatedEntities | array | 否 | 关联实体（人名/地名等） |
| createdAt | string | 是 | 创建时间 |
| lastRecalledAt | string | 否 | 最后被召回时间 |

---

### 添加记忆

| 项 | 值 |
|----|----|
| **Path** | `/api/memories` |
| **Method** | POST |
| **是否需登录** | ✅ |
| **接口描述** | 手动添加记忆（同步写 MySQL + 异步 embedding） |

**请求参数（Body - JSON）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| memoryType | string | 是 | 类型枚举 |
| content | string | 是 | 记忆内容（需 msgSecCheck） |
| importance | integer | 否 | 重要度，默认 3 |
| relatedEntities | array | 否 | 关联实体 |

**返回数据**：`{ "id": 123, "ok": true }`

---

### 更新记忆

| 项 | 值 |
|----|----|
| **Path** | `/api/memories/{id}` |
| **Method** | PUT |
| **是否需登录** | ✅ |
| **接口描述** | 编辑记忆（重要度/内容，触发向量重建） |

**请求参数（Body - JSON）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| content | string | 否 | 新内容 |
| importance | integer | 否 | 新重要度 |

**返回数据**：`{ "ok": true }`

---

### 删除记忆

| 项 | 值 |
|----|----|
| **Path** | `/api/memories/{id}` |
| **Method** | DELETE |
| **是否需登录** | ✅ |
| **接口描述** | 删除记忆（软删 MySQL + 异步删向量） |

**返回数据**：`{ "ok": true }`

---

## 1.8 分享模块

### 生成分享卡片

| 项 | 值 |
|----|----|
| **Path** | `/api/share/diary/{diaryId}/card` |
| **Method** | POST |
| **是否需登录** | ✅ |
| **接口描述** | 后端生成日记分享卡片图（含 AIGC 标识） |

**路径参数**：`diaryId` - 日记 ID

**返回数据**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| cardUrl | string | 是 | 卡片图签名 URL（7 天过期） |

---

### 分享数据

| 项 | 值 |
|----|----|
| **Path** | `/api/share/diary/{diaryId}` |
| **Method** | GET |
| **是否需登录** | ✅ |
| **接口描述** | 获取 `onShareAppMessage` 需要的标题/图片路径 |

**返回数据**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| title | string | 是 | 分享标题 |
| imageUrl | string | 否 | 分享图片 URL |
| path | string | 是 | 小程序页面路径 |

---

## 1.9 配置下发模块

### 应用配置

| 项 | 值 |
|----|----|
| **Path** | `/api/config/app` |
| **Method** | GET |
| **是否需登录** | ❌ |
| **接口描述** | 动态配置（协议链接/功能开关/客服入口/最低支持版本等） |

**返回数据**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| minSupportVersion | string | 是 | 最低支持版本（低于此版本强制更新） |
| privacyAgreementUrl | string | 是 | 隐私协议链接 |
| userAgreementUrl | string | 是 | 用户协议链接 |
| customerServiceContact | string | 否 | 客服联系方式 |
| features | object | 是 | 功能开关字典 |
| aiDailyLimit | integer | 是 | AI 每日对话次数上限 |

---

## 1.10 微信回调模块

### 消息校验 / 接收

| 项 | 值 |
|----|----|
| **Path** | `/api/wechat/callback` |
| **Method** | GET / POST |
| **是否需登录** | ❌ |
| **接口描述** | 微信服务器回调——`GET` 用于首次 URL 校验（回显 echostr），`POST` 用于接收事件（`wxa_media_check` 图片审核结果、`subscribe_msg_popup_event` 订阅消息点击事件等） |

**安全要求**
- 必须验签（`WxCryptoUtils`）
- 安全模式需 AES 解密
- 必须 5 秒内返回 HTTP 200，处理逻辑异步化（落 `async_retry_task`）

**GET 响应**：直接回显 `echostr`

**POST 响应**：`{ "errcode": 0, "errmsg": "ok" }`

---

## 1.11 埋点与错误上报模块

### 批量事件上报

| 项 | 值 |
|----|----|
| **Path** | `/api/track/events` |
| **Method** | POST |
| **是否需登录** | ⭕ 可选 |
| **接口描述** | 页面曝光/按钮点击/关键动作批量上报（最多 20 条/次） |

**请求参数（Body - JSON）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| events | array | 是 | 事件列表（最多 20 条） |
| ├─ eventName | string | 是 | 事件名 |
| ├─ properties | object | 否 | 事件属性 |
| ├─ timestamp | long | 是 | 客户端时间戳 |

**返回数据**：`{ "ok": true, "acceptedCount": 15 }`

---

### 前端错误上报

| 项 | 值 |
|----|----|
| **Path** | `/api/track/errors` |
| **Method** | POST |
| **是否需登录** | ⭕ 可选 |
| **接口描述** | `App.onError` / `onUnhandledRejection` 捕获的异常 |

**请求参数（Body - JSON）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| traceId | string | 是 | 追踪 ID |
| errorType | string | 是 | `js_error` / `promise_rejection` / `resource_error` |
| message | string | 是 | 错误信息 |
| stack | string | 否 | 堆栈信息 |
| deviceInfo | object | 是 | 设备信息（型号/系统版本/基础库版本） |
| page | string | 否 | 报错页面路径 |

**返回数据**：`{ "ok": true }`

---

# 二、管理后台接口（独立前缀 `/admin-api/**`）

> **与小程序接口物理隔离**：不同前缀、不同 JWT 密钥（`AdminJwtUtils`）、不同拦截器；生产环境配合 IP 白名单 / VPN / 独立内网域名。

---

### 后台登录

| 项 | 值 |
|----|----|
| **Path** | `/admin-api/auth/login` |
| **Method** | POST |
| **接口描述** | 账号密码登录，返回后台 Token（含角色） |

**请求参数（Body - JSON）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| username | string | 是 | 用户名 |
| password | string | 是 | 密码 |

**返回数据**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| access_token | string | 是 | 后台 Token |
| role | string | 是 | 角色（`admin` / `auditor` / `viewer`） |

---

### 后台登出

| 项 | 值 |
|----|----|
| **Path** | `/admin-api/auth/logout` |
| **Method** | POST |
| **接口描述** | Token 加入黑名单 |

**返回数据**：`{ "ok": true }`

---

### 审核工单列表

| 项 | 值 |
|----|----|
| **Path** | `/admin-api/audit/tasks` |
| **Method** | GET |
| **接口描述** | 按 status/source/risk_level 筛选（默认只返回待处理） |

**请求参数（Query）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| status | integer | 否 | 审核状态 |
| source | string | 否 | 来源（`msgSecCheck` / `asyncCheck` / `userReport`） |
| riskLevel | string | 否 | 风险等级（`low` / `medium` / `high`） |
| pageNum | integer | 否 | 默认 1 |
| pageSize | integer | 否 | 默认 20 |

**返回数据**（分页 list，工单详情含内容预览）

---

### 处理工单

| 项 | 值 |
|----|----|
| **Path** | `/admin-api/audit/tasks/{id}/handle` |
| **Method** | POST |
| **接口描述** | 提交处理动作 |

**路径参数**：`id` - 工单 ID

**请求参数（Body - JSON）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| action | string | 是 | `pass` / `block` / `hide` / `delete_content` / `ban_user` / `warn_user` |
| reason | string | 否 | 处理说明 |

**返回数据**：`{ "ok": true }`

---

### 举报列表

| 项 | 值 |
|----|----|
| **Path** | `/admin-api/audit/reports` |
| **Method** | GET |
| **接口描述** | 用户举报队列（source=user_report） |

**返回数据**（分页 list）

---

### 用户查询

| 项 | 值 |
|----|----|
| **Path** | `/admin-api/users` |
| **Method** | GET |
| **接口描述** | 按 openid/昵称/手机号哈希查询（列表脱敏） |

**请求参数（Query）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| keyword | string | 否 | 搜索关键词 |
| status | integer | 否 | 用户状态 |
| pageNum | integer | 否 | 默认 1 |
| pageSize | integer | 否 | 默认 20 |

**返回数据**（分页 list，含脱敏用户信息 + 统计）

---

### 封禁/解封用户

| 项 | 值 |
|----|----|
| **Path** | `/admin-api/users/{id}/status` |
| **Method** | POST |
| **接口描述** | 修改 `user.status` |

**路径参数**：`id` - 用户 ID

**请求参数（Body - JSON）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| status | integer | 是 | 目标状态（0正常/1禁用） |
| reason | string | 否 | 操作原因（记审计日志） |

**返回数据**：`{ "ok": true }`

---

### 内容只读查看

| 项 | 值 |
|----|----|
| **Path** | `/admin-api/contents` |
| **Method** | GET |
| **接口描述** | 审核需要时的只读查看（**所有查看记审计日志**） |

**请求参数（Query）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| type | string | 是 | `diary` / `message` / `memory` |
| id | long | 是 | 内容 ID |

**返回数据**：对应内容详情（脱敏用户信息）

---

### 配置管理

| 项 | 值 |
|----|----|
| **Path** | `/admin-api/config` |
| **Method** | PUT |
| **接口描述** | 功能开关 / 配额 / 公告 / 最低支持版本 |

**请求参数（Body - JSON）**

```jsonc
{
  "minSupportVersion": "1.0.0",
  "aiDailyLimit": 50,
  "features": { "aiImage": true, "voiceInput": true },
  "announcement": "..."
}
```

**返回数据**：`{ "ok": true }`

---

### 统计报表

| 项 | 值 |
|----|----|
| **Path** | `/admin-api/stats` |
| **Method** | GET |
| **接口描述** | DAU、日记数、AI 调用量与成本、Kafka lag 概览 |

**请求参数（Query）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| dateRange | string | 否 | 日期范围 `7d` / `30d` / `custom` |
| startDate | string | 否 | custom 时必填 |
| endDate | string | 否 | custom 时必填 |

**返回数据**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| dau | array | 是 | 日活曲线 |
| diaryCount | array | 是 | 日记生成量 |
| aiCallStats | object | 是 | AI 调用统计（次数/token/成本） |
| kafkaLag | object | 是 | Kafka 各 topic lag |

---

### 审计日志查询

| 项 | 值 |
|----|----|
| **Path** | `/admin-api/audit-logs` |
| **Method** | GET |
| **接口描述** | 分页查询 `admin_audit_log`（支持按操作人/action/target_type/target_id/IP/时间范围过滤；超 6 个月冷数据标记需二次确认） |

**请求参数（Query）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| operator | string | 否 | 操作人用户名 |
| action | string | 否 | 动作类型 |
| targetType | string | 否 | 目标类型 |
| targetId | string | 否 | 目标 ID |
| ip | string | 否 | IP 地址 |
| startTime | string | 否 | 起始时间 |
| endTime | string | 否 | 结束时间 |
| pageNum | integer | 否 | 默认 1 |
| pageSize | integer | 否 | 默认 20 |

**返回数据**（分页 list）

---

### 审计日志导出

| 项 | 值 |
|----|----|
| **Path** | `/admin-api/audit-logs/export` |
| **Method** | POST |
| **接口描述** | 导出指定条件范围的审计日志为 CSV/Excel（写 `export_task` + 记一条 audit_log `action=data_export`） |

**请求参数（Body - JSON）**：同审计日志查询参数 + `exportType: "csv" / "excel"`

**返回数据**：`{ "taskId": "xxx" }`（导出结果同 1.3 导出结果接口）

---

# 三、内部通信接口（Java ↔ Python AI 服务）

> **所有内部接口**均走 **内网 + API Key 鉴权**（Header: `X-Internal-Key`），不对外暴露。
> Python AI 服务**不连业务库、不写业务表、不对外暴露接口**，只做 AI 计算。

基础路径：`http://ai-internal:8000`（内网地址）

---

## 3.1 同步 REST 接口（Java → Python）

### 流式对话

| 项 | 值 |
|----|----|
| **Path** | `/internal/ai/chat/stream` |
| **Method** | POST |
| **调用方** | Java ChatService |
| **接口描述** | Prompt 组装 + LangChain streaming → SSE 事件流（Python→Java→小程序） |

**请求参数（Body - JSON）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| turn_id | string | 是 | 轮次 ID（用于取消） |
| messages | array | 是 | 对话历史 `[{role, content}]` |
| valid_memory_ids | array | 是 | 有效记忆 ID 列表（召回白名单，辅助） |
| valid_turn_ids | array | 是 | 有效 turn ID 列表（排除已删除/排除的消息） |
| model_override | string | 否 | 指定模型（走模型工厂） |

**返回**：SSE 事件流（event: meta / delta / done / error），格式与小程序侧一致

---

### 非流式 AI 回复

| 项 | 值 |
|----|----|
| **Path** | `/internal/ai/chat/complete` |
| **Method** | POST |
| **调用方** | Java |
| **接口描述** | 记忆提取/摘要/事件提取等内部调用 |

**请求参数**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| task_type | string | 是 | 任务类型（`memory_extract` / `summary` / `event_extract` 等） |
| messages | array | 是 | 对话历史 |
| valid_memory_ids | array | 否 | 有效记忆列表 |
| existing_memories | array | 否 | 已有记忆（去重用） |

**返回数据**：结构化 JSON（按 task_type 不同而不同）

---

### 日记生成

| 项 | 值 |
|----|----|
| **Path** | `/internal/ai/diary/generate` |
| **Method** | POST |
| **调用方** | Java DiaryService |
| **接口描述** | 聚合消息 + 召回记忆 + Prompt + 结构化输出 |

**请求参数（Body - JSON）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| diary_id | long | 是 | 日记 ID |
| belong_date | string | 是 | 归属日期 |
| messages | array | 是 | 当天有效消息（已由 Java 过滤 exclude_turn_ids） |
| valid_memory_ids | array | 是 | 有效记忆 ID 白名单 |
| exclude_turn_ids | array | 是 | 需排除的 turn_id 列表 |

**返回数据（结构化 JSON）**

```json
{
  "title": "日记标题",
  "content": "日记正文...",
  "mood": "happy",
  "event_ids": [101, 102, 103],
  "token_usage": { "prompt": 1234, "completion": 567 }
}
```

---

### 记忆混合召回

| 项 | 值 |
|----|----|
| **Path** | `/internal/ai/memory/recall` |
| **Method** | POST |
| **调用方** | Java |
| **接口描述** | 向量 Top20 + 关键词 Top20 → 融合 → Top10 |

**请求参数（Body - JSON）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| query | string | 是 | 当前用户消息 |
| user_id | string | 是 | 用户 ID |
| valid_memory_ids | array | 是 | 有效记忆 ID 白名单 |
| top_k | integer | 否 | 默认 10 |

**返回数据**

```json
[
  { "memory_id": 123, "content": "...", "score": 0.85, "source": "vector" },
  { "memory_id": 456, "content": "...", "score": 0.72, "source": "keyword" }
]
```

---

### 批量 Embedding

| 项 | 值 |
|----|----|
| **Path** | `/internal/ai/memory/embedding` |
| **Method** | POST |
| **调用方** | Java 向量任务 |
| **接口描述** | 批量 embedding（写入 DashVector） |

**请求参数（Body - JSON）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| memories | array | 是 | `[{memory_id, content}]` 最多 100 条 |
| user_id | string | 是 | 用户 ID（用于 DashVector partition） |

**返回数据**

```json
[
  { "memory_id": 123, "embedding_status": 1 },
  { "memory_id": 456, "embedding_status": 1 }
]
```

---

### 取消正在进行的流式生成

| 项 | 值 |
|----|----|
| **Path** | `/internal/ai/cancel` |
| **Method** | POST |
| **调用方** | Java ChatService |
| **接口描述** | 停止正在生成的 LangChain chain（Python 侧维护 `Map<turnId, asyncio.Task>`） |

**请求参数（Body - JSON）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| turn_id | string | 是 | 要取消的轮次 ID |

**返回数据**：`{ "ok": true }`（幂等，即使任务已完成也返回 OK）

---

## 3.2 异步 Kafka Topic（Java 生产 → Python 消费 → Java 回执）

> **统一回执 Topic**：Python 执行完 AI 任务后，**一律**通过 `ai.result.callback` 投递结果，Java 消费后落库/更新状态机。

---

### 每日记忆提取触发

| 项 | 值 |
|----|----|
| **Topic** | `ai.memory.extract.trigger` |
| **生产方** | Java（每日定时） |
| **消费方** | Python |
| **Payload** | `{user_id, belong_date, messages[{turn_id, role, content}]}` |

---

### 每日摘要生成触发

| 项 | 值 |
|----|----|
| **Topic** | `ai.daily.summary.trigger` |
| **生产方** | Java（每日定时） |
| **消费方** | Python |
| **Payload** | `{user_id, belong_date, messages[{turn_id, role, content}]}` |

---

### 事件提取触发（每轮对话后）

| 项 | 值 |
|----|----|
| **Topic** | `ai.event.extract.trigger` |
| **生产方** | Java（每轮对话后） |
| **消费方** | Python |
| **Payload** | `{user_id, belong_date, messages[{turn_id, role, content}]}` |

---

### 批量 Embedding 触发

| 项 | 值 |
|----|----|
| **Topic** | `ai.memory.embedding.trigger` |
| **生产方** | Java |
| **消费方** | Python |
| **Payload** | `[{memory_id, content}]` |

---

### 日记生成触发

| 项 | 值 |
|----|----|
| **Topic** | `ai.diary.generate.trigger` |
| **生产方** | Java |
| **消费方** | Python |
| **Payload** | `{diary_id, user_id, belong_date, messages[{turn_id, role, content, exclude_from_diary}]}` |

---

### 向量删除触发

| 项 | 值 |
|----|----|
| **Topic** | `ai.memory.embedding.delete.trigger` |
| **生产方** | Java |
| **消费方** | Python |
| **Payload** | `[{memory_id, user_id}]` |

---

### ⭐ 统一结果回执 Topic

| 项 | 值 |
|----|----|
| **Topic** | `ai.result.callback` |
| **生产方** | **Python** |
| **消费方** | **Java** |
| **Payload** | 见下 |

**回执 Payload 结构**

```json
{
  "task_type": "diary_generate | memory_extract | summary | event_extract | embedding | embedding_delete",
  "task_id": "async_retry_task.id",
  "biz_id": "diary.id 或 memory.id 或 null",
  "user_id": "xxx",
  "result_json": { ... },          // 成功时的结构化结果
  "error": null,                    // 失败时的错误信息
  "timeout": false,                 // 是否超时
  "token_usage": { "prompt": 123, "completion": 45 }
}
```

> **回执是唯一回传通道**：Python 不直接写 MySQL，所有 AI 结果经此 Topic 回传 Java，Java 校验后落库。
> Python 侧错误处理：AI 调用失败 → 回执带 `error` 字段；超时 → 回执带 `timeout=true`；都不会阻塞，回执必须 5s 内发出。

---

# 四、枚举字典

> 数据库只存英文 code，中文只在展示层映射。

---

### 日记事件类型（`diary_event.event_type`）

| code | 中文 |
|------|------|
| work | 工作 |
| life | 生活 |
| study | 学习 |
| health | 健康 |
| social | 社交 |
| entertainment | 娱乐 |
| travel | 出行 |
| other | 其他 |

---

### 心情 / 情感倾向（`diary.mood` / `diary_event.emotion`）

| code | 中文 |
|------|------|
| happy | 开心 |
| sad | 难过 |
| calm | 平静 |
| angry | 生气 |
| surprised | 惊讶 |
| anxious | 焦虑 |
| moved | 感动 |
| neutral | 平淡 |

---

### 记忆类型（`user_memory.memory_type`）

| code | 中文 |
|------|------|
| person | 人物 |
| preference | 偏好 |
| fact | 事实 |
| event | 事件 |
| other | 其他 |

---

### 消息角色（`chat_message.role`）

| code | 中文 |
|------|------|
| user | 用户 |
| assistant | AI 助手 |
| system | 系统 |

---

### 消息类型（`chat_message.message_type`）

| code | 中文 |
|------|------|
| text | 文本 |
| image | 图片 |
| audio | 语音 |

---

### 日记状态（`diary.status`）

| code | 中文 |
|------|------|
| 0 | 生成中 |
| 1 | 成功 |
| 2 | 失败 |
| 3 | 需重新生成 |

---

### 审核状态（内容安全）

| code | 中文 |
|------|------|
| 0 | 未审核 |
| 1 | 审核中 |
| 2 | 通过 |
| 3 | 驳回 |

---

> **落地位置**：
> - 后端：`common/constant/EnumConstants.java`
> - 前端：`src/config/constants.js`
> - Prompt：直接用英文枚举，模型输出 code，不要求输出中文

---

# 接口清单汇总

## C 端接口（55 个）

| # | 模块 | 方法 | 路径 | 需登录 |
|---|------|------|------|--------|
| 1 | 认证 | POST | /api/auth/login-by-code | ❌ |
| 2 | 认证 | POST | /api/auth/account/cancel-request | ❌ |
| 3 | 认证 | POST | /api/auth/account/cancel | ✅ |
| 4 | 认证 | POST | /api/auth/refresh | ❌ |
| 5 | 认证 | POST | /api/auth/logout | ✅ |
| 6 | 认证 | DELETE | /api/auth/account | ✅ |
| 7 | 对话 | GET | /api/chat/today | ✅ |
| 8 | 对话 | GET | /api/chat/sessions | ✅ |
| 9 | 对话 | POST | /api/chat/send | ✅ |
| 10 | 对话 | GET | /api/chat/messages | ✅ |
| 11 | 对话 | GET | /api/chat/messages/{msgId} | ✅ |
| 12 | 对话 | DELETE | /api/chat/messages/{msgId} | ✅ |
| 13 | 对话 | POST | /api/chat/messages/{msgId}/exclude-from-diary | ✅ |
| 14 | 对话 | POST | /api/chat/messages/{msgId}/include-in-diary | ✅ |
| 15 | 对话 | POST | /api/chat/cancel | ✅ |
| 16 | 对话 | POST | /api/chat/context/reset | ✅ |
| 17 | 对话 | POST | /api/chat/messages/{msgId}/asr-retry | ✅ |
| 18 | 日记 | GET | /api/diaries | ✅ |
| 19 | 日记 | GET | /api/diaries/{id} | ✅ |
| 20 | 日记 | POST | /api/diaries/generate | ✅ |
| 21 | 日记 | POST | /api/diaries/{id}/regenerate | ✅ |
| 22 | 日记 | GET | /api/diaries/generate/{taskId} | ✅ |
| 23 | 日记 | GET | /api/diaries/today/status | ✅ |
| 24 | 日记 | PUT | /api/diaries/{id} | ✅ |
| 25 | 日记 | DELETE | /api/diaries/{id} | ✅ |
| 26 | 日记 | GET | /api/diaries/calendar | ✅ |
| 27 | 日记 | GET | /api/diaries/stats | ✅ |
| 28 | 日记 | GET | /api/diaries/recycle | ✅ |
| 29 | 日记 | POST | /api/diaries/{id}/restore | ✅ |
| 30 | 日记 | DELETE | /api/diaries/{id}/permanent | ✅ |
| 31 | 日记 | POST | /api/diaries/{id}/export | ✅ |
| 32 | 日记 | GET | /api/diaries/export/{taskId} | ✅ |
| 33 | 用户 | GET | /api/user/info | ✅ |
| 34 | 用户 | PUT | /api/user/info | ✅ |
| 35 | 用户 | POST | /api/user/avatar | ✅ |
| 36 | 用户 | POST | /api/user/phone | ✅ |
| 37 | 用户 | GET | /api/user/remind | ✅ |
| 38 | 用户 | PUT | /api/user/remind | ✅ |
| 39 | 用户 | GET | /api/user/stats/overview | ✅ |
| 40 | 用户 | POST | /api/user/data-export | ✅ |
| 41 | 用户 | GET | /api/user/data-export/{taskId} | ✅ |
| 42 | 媒体 | GET | /api/media/oss-policy | ✅ |
| 43 | 媒体 | GET | /api/media/signed-url | ✅ |
| 44 | 订阅 | POST | /api/subscribe/auth | ✅ |
| 45 | 订阅 | GET | /api/subscribe/status | ✅ |
| 46 | 记忆 | GET | /api/memories | ✅ |
| 47 | 记忆 | POST | /api/memories | ✅ |
| 48 | 记忆 | PUT | /api/memories/{id} | ✅ |
| 49 | 记忆 | DELETE | /api/memories/{id} | ✅ |
| 50 | 分享 | POST | /api/share/diary/{diaryId}/card | ✅ |
| 51 | 分享 | GET | /api/share/diary/{diaryId} | ✅ |
| 52 | 配置 | GET | /api/config/app | ❌ |
| 53 | 微信回调 | GET/POST | /api/wechat/callback | ❌ |
| 54 | 埋点 | POST | /api/track/events | ⭕ |
| 55 | 埋点 | POST | /api/track/errors | ⭕ |

## 管理后台接口（12 个）

| # | 模块 | 方法 | 路径 |
|---|------|------|------|
| 1 | 后台认证 | POST | /admin-api/auth/login |
| 2 | 后台认证 | POST | /admin-api/auth/logout |
| 3 | 审核 | GET | /admin-api/audit/tasks |
| 4 | 审核 | POST | /admin-api/audit/tasks/{id}/handle |
| 5 | 审核 | GET | /admin-api/audit/reports |
| 6 | 用户 | GET | /admin-api/users |
| 7 | 用户 | POST | /admin-api/users/{id}/status |
| 8 | 内容 | GET | /admin-api/contents |
| 9 | 配置 | PUT | /admin-api/config |
| 10 | 统计 | GET | /admin-api/stats |
| 11 | 审计日志 | GET | /admin-api/audit-logs |
| 12 | 审计日志 | POST | /admin-api/audit-logs/export |

## 内部 Java ↔ Python 接口（13 个）

| # | 类型 | 方法 | 路径 / Topic | 说明 |
|---|------|------|-------------|------|
| 1 | REST | POST | /internal/ai/chat/stream | 流式对话 |
| 2 | REST | POST | /internal/ai/chat/complete | 非流式 AI 回复 |
| 3 | REST | POST | /internal/ai/diary/generate | 日记生成 |
| 4 | REST | POST | /internal/ai/memory/recall | 记忆混合召回 |
| 5 | REST | POST | /internal/ai/memory/embedding | 批量 embedding |
| 6 | REST | POST | /internal/ai/cancel | 取消生成 |
| 7 | Kafka | → | ai.memory.extract.trigger | 记忆提取触发 |
| 8 | Kafka | → | ai.daily.summary.trigger | 摘要生成触发 |
| 9 | Kafka | → | ai.event.extract.trigger | 事件提取触发 |
| 10 | Kafka | → | ai.memory.embedding.trigger | Embedding 触发 |
| 11 | Kafka | → | ai.diary.generate.trigger | 日记生成触发 |
| 12 | Kafka | → | ai.memory.embedding.delete.trigger | 向量删除触发 |
| 13 | Kafka | ← | **ai.result.callback** | 统一结果回执（Python→Java） |

---

*文档结束 — 基于框架大纲 v2.5 整理*
