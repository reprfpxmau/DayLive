# DayLive AI 日记微信小程序 — 接口文档

> **文档版本**：v1.4（对应框架大纲 v2.6）
> **更新日期**：2026-11-16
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
| 40043 | 今日日记已存在 | 当日日记 `status=1`；请调用 `regenerate` 或先删除 |
| 40044 | 当前不可操作 | 消息正在流式生成中，需先停止 |
| 40045 | 任务不存在 | 异步任务 ID 无效或不属于当前用户 |
| 40046 | 当天无可生成消息 | 指定日期没有可写入日记的有效消息 |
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

### 微信登录✅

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
| token | string | 成功时必填 | 2h 有效期 |
| refreshToken | string | 成功时必填 | 7d 有效期；服务端同时写入刷新白名单 `auth:refresh:{userId}` |
| expiresIn | integer | 成功时必填 | access_token 剩余秒数 |
| user | object | 成功时必填 | 用户基础信息（见 UserInfo 简化版） |

**处理逻辑**

1. **取入参**：`code` 来自请求体，由小程序 `wx.login()` 生成。
2. **换 openid**：Java 调微信 `jscode2session`，数据去向为微信接口；返回 `openid`、`session_key`。`openid` 为空或微信报错 → `50010`。
3. **查用户**：读 `user`，条件 `openid = ? AND deleted = 0`。命中则执行第 5 步；未命中走第 4 步。
4. **建用户**：写 `user`，`openid` 取第 2 步结果，`status=1`，`ai_daily_quota` 用数据库默认 50，`deleted=0`，`nickname/avatar_url` 留空。
5. **更新登录时间**：写 `user.last_login_at = NOW()`；若 `status=0` → `40004`。
6. **签发令牌**：accessToken 携带 `uid + type=access + exp`（2h），refreshToken 携带 `type=refresh`（7d）；数据来源为用户 ID。
7. **写登录态**：写 Redis `daylive:auth:refresh:{userId} = refreshToken`，TTL 7d，覆盖旧值（单设备登录）。
8. **出参**：返回 `token`、`refreshToken`、`expiresIn`、`user`；用户信息中手机号解密后脱敏。

> 读配置：`jwt.secret/access-expire/refresh-expire`、微信 `appid/secret`。涉及表：`user`。幂等：`uk_openid`，并发新建捕获唯一键冲突后重查。

---

### 刷新 Token✅

| 项 | 值 |
|----|----|
| **Path** | `/api/auth/refresh` |
| **Method** | POST |
| **是否需登录** | ❌ |
| **接口描述** | 用 refresh_token 换新 access_token（白名单校验：比对 `auth:refresh:{userId}` 中存的 refresh 是否匹配） |

**请求参数（Body - JSON）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| refreshToken | string | 是 | 刷新令牌 |

**返回数据**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| token | string | 是 | 新的 access_token |
| expiresIn | integer | 是 | 剩余秒数 |

**处理逻辑**

1. **取入参**：`refreshToken` 来自请求体，前端从本地存储读取。
2. **验签解析**：解析 JWT 得到 `uid`、`type`、`exp`；签名/格式错误 → `40001`，已过期 → `40002`。
3. **校验类型**：`type` 必须为 `refresh`，否则 `40001`（防止 access 冒充 refresh）。
4. **校验白名单**：读 Redis `daylive:auth:refresh:{uid}`；不存在或值与入参不一致 → `40001`。
5. **校验用户**：读 `user`（`id=uid AND deleted=0`）；不存在 → `40001`，`status=0` → `40004`。
6. **轮换令牌**：重新签发 access（2h）与 refresh（7d）。
7. **覆盖登录态**：写 Redis `daylive:auth:refresh:{uid} = 新 refreshToken`，TTL 7d；旧 refresh 立即失效。
8. **出参**：返回新的 `token`、`refreshToken`、`expiresIn`、`user`。

> 读配置：`jwt.*`。涉及表：`user`；Redis：`auth:refresh:{uid}`。并发刷新时后到者失败，属预期。

---

### 退出登录✅

| 项 | 值 |
|----|----|
| **Path** | `/api/auth/logout` |
| **Method** | POST |
| **是否需登录** | ✅ |
| **接口描述** | ①access_token 加入黑名单（TTL=剩余有效期，作废本次会话）②删除 refresh_token 白名单（禁止续期）。**幂等**：token 已失效/过期也返回成功，不报登录态错误 |

**返回数据**：`{ "ok": true }`

> **鉴权说明（双 token）**：
>
> - **业务访问面**：每个请求带 `Authorization: Bearer <access_token>`，服务端校验 = 验签 + 看 `exp` + 查黑名单（`auth:blacklist:<token>` 在否）。被登出 → 黑名单位，接口拒绝。
> - **换新面**：refresh_token 仅在 `/api/auth/refresh` 使用，走白名单校验（`auth:refresh:<userId>` 匹配）。
> - 登出同时黑当前 access + 删 refresh 白名单，删白名单后 refresh 无法换新，用户只能重新登录。

**处理逻辑**

1. **取入参**：原始 accessToken 来自请求头 `Authorization: Bearer <token>`；缺失 → `40001`。
2. **解析令牌**：取 `uid`、`exp`；若令牌已过期，从过期异常的 claims 中取 `uid`，继续第 4 步。
3. **写黑名单**：计算剩余有效期 `remaining = exp - now`；`remaining > 0` 时写 Redis `daylive:auth:blacklist:{token} = 1`，TTL 为 `remaining`。数据来源为请求头 token 与本机时间。
4. **删刷新白名单**：删 Redis `daylive:auth:refresh:{uid}`，使 refresh 无法再换新。
5. **出参**：返回 `{ ok: true }`；token 已失效、白名单不存在都视为成功。

> 读配置：`jwt.secret`。涉及表：无；Redis：两个 key。幂等：重复登出结果一致。

---

## 1.2 对话模块（当天时间线）

### 今日时间线✅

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
| title | string | 否 | 时间线标题（首条消息摘要） |
| messageCount | integer | 是 | 当天消息数 |
| diaryStatus | integer | 是 | 日记状态（0生成中/1成功/2失败/3需重算） |
| diaryId | long | 否 | 当天日记 ID（无日记时为空） |
| createdAt | string | 是 | 创建时间 `yyyy-MM-dd HH:mm:ss` |

**处理逻辑**

1. **取用户**：`userId` 来自鉴权拦截器解析的 accessToken。
2. **算归属日期**：`today = DateUtils.toBelongDate(now)`，按 04:00 日切。
3. **查时间线**：读 `chat_session`，条件 `user_id = ? AND diary_date = ? AND deleted = 0`，同时左连 `diary` 取 `id/status`。
4. **补建时间线**：未命中则写 `chat_session`（`user_id`、`diary_date`、`status=0`、`message_count=0`）；并发冲突捕获唯一键异常后重查。
5. **二次查询**：仍为空 → `50000`「时间线创建失败」。
6. **出参**：`sessionId`、`belongDate`、`title`、`messageCount`、`diaryStatus`、`diaryId`；`messageCount` 读冗余字段，不实时统计。

> 涉及表：`chat_session`、`diary`。写入仅发生在时间线缺失时；其余为只读。

---

### 历史时间线✅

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
| ├─ sessionId | long | 是 | 时间线 ID |
| ├─ belongDate | string | 是 | 归属日期 |
| ├─ title | string | 否 | 时间线标题 |
| ├─ messageCount | integer | 是 | 消息数 |
| ├─ diaryStatus | integer | 是 | 日记状态 |
| ├─ diaryId | long | 否 | 日记 ID |
| ├─ mood | string | 否 | 当天心情 |
| total | long | 是 | 总数 |

**处理逻辑**

1. **取用户**：`userId` 来自鉴权上下文。
2. **算今天**：`today = DateUtils.toBelongDate(now)`，用于排除当天。
3. **分页**：`PageHelper.startPage(pageNum, pageSize)`，默认 1/20。
4. **查历史**：读 `chat_session`，条件 `user_id = ? AND diary_date < today AND deleted = 0`，左连 `diary` 取 `status/mood`，按 `diary_date DESC` 排序。
5. **出参**：返回 `total + list`，每项含 `sessionId`、`belongDate`、`title`、`messageCount`、`diaryStatus`、`diaryId`、`mood`。

> 涉及表：`chat_session`、`diary`。只读。

---

### 发送消息（SSE 流式）✅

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
| msgId | string | 是 | 客户端生成的用户消息 ID（幂等用） |
| turnId | string | 是 | 轮次 ID（用于取消、记忆关联） |
| content | string | 条件必传 | 文本内容（`messageType=text` 时） |
| messageType | string | 是 | `text` / `image` / `audio` |
| mediaUrl | string | 条件必传 | 媒体文件 URL（image/audio 时） |

**处理逻辑**

1. **取用户与入参**：`userId` 来自 accessToken；`msgId`、`turnId` 来自请求体（客户端生成），按 `messageType` 校验 `content` 或 `mediaUrl`。
2. **幂等检查**：读 Redis `daylive:chat:msgid:{msgId}`（`msgId` 为客户端用户消息 ID）；命中则回放已完成的助手消息（`meta + done`），不再调用 AI。
3. **取时间线**：调用「今日时间线」逻辑，得到 `sessionId`、`belongDate`；首次发言写 `chat_session`。
4. **内容审核**：`text` 同步调 `msgSecCheck`，不通过 → `40010` 且不建 SSE；图片/语音异步审核，先把 `trace_id` 写入 `chat_message.audit_trace_id`。
5. **取上下文**：先读 `chat_message` 最近 20 条（`session_id + deleted=0 + content 非空`，按 `id DESC` 取再反转），只保留 `user/assistant`。**此时当前用户消息尚未落库**，所以上下文天然不包含当前 `msgId`；若实现顺序改为先落库，查询必须加 `msg_id != msgId` 排除当前消息。
6. **落用户消息**：写 `chat_message`，`role=user`、`msg_id=msgId`、`turn_id`、`belong_date`、`content/media_url`；唯一键冲突视为重复提交并忽略。
7. **插助手占位**：生成 `aiMsgId=UUID`，写 `chat_message`（`role=assistant`、`msg_id=aiMsgId`、`turn_id`、`content=NULL`、`generate_status=0`）；`meta.msgId` 使用该值。
8. **调 AI**：把 `userId`、`turnId`、`content`、`messages` 发给 Python `/internal/ai/chat/stream`；数据从 Java 内存 → 内网 HTTP → Python。
9. **转发流**：Python 的 `meta/delta/done/error` 帧逐条写入 `SseEmitter`，数据去向为小程序；`delta` 只累积在内存，不逐帧落库。
10. **完成收尾**：`done` 时更新占位行：`content=fullText`、`tokens`、`generate_status=1`；写 `chat_session.message_count += 2`、`last_message_at`。
11. **失败/取消**：`error` 时 `generate_status=2`；用户取消或客户端断开时 `generate_status=3`，并调 `/internal/ai/cancel`；已产生的片段保留。
12. **幂等与事件**：写 Redis `daylive:chat:msgid:{msgId} = aiMsgId`（24h）；事务提交后发 Kafka `ai.event.extract.trigger`。

> 读配置：`ai.proxy.*`、SSE 超时 10min、上下文 20 条。涉及表：`chat_session`、`chat_message`、`ai_call_log`；Redis：`chat:msgid:{msgId}`。幂等键：客户端 `msgId`；助手 `msg_id` 为服务端 UUID。

---

### 消息列表✅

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

**处理逻辑**

1. **取用户**：`userId` 来自 accessToken；校验 `belongDate` 格式。
2. **分页**：`PageHelper.startPage(pageNum, pageSize)`，默认 1/20。
3. **查消息**：读 `chat_message`，条件 `user_id = ? AND belong_date = ? AND deleted = 0`，按 `created_at DESC`。
4. **转 VO**：逐条组装；`media_url` 是 OSS objectKey，调签名服务换成临时 URL（数据去向为响应体）；`generateStatus` 按 5.5.3 推导；语音消息附 `asrText`。
5. **出参**：返回 `total + list`。

> 涉及表：`chat_message`；OSS 签名。只读。

---

### 获取消息详情✅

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
| id | long | 是 | 消息主键（内部使用，不作为接口路径） |
| msgId | string | 是 | 消息业务 ID；`{msgId}` 路径参数取此值 |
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

**处理逻辑**

1. **取用户**：`userId` 来自 accessToken。
2. **查消息**：`{msgId}` 指 `chat_message.msg_id`（不是主键 `id`）；读 `chat_message`，条件 `user_id = ? AND msg_id = ? AND deleted = 0`；未命中 → `40041`。
3. **转 VO**：`media_url` 换成 OSS 签名 URL；语音消息把识别文本放入 `asrText`；`generateStatus` 按 5.5.3 推导。
4. **出参**：返回单条消息详情，供断流续传与 ASR 轮询。

> 涉及表：`chat_message`。只读。

---

### 删除消息✅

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

**处理逻辑**

1. **取用户与消息**：`userId` 来自 accessToken；`{msgId}` 指 `chat_message.msg_id`。读 `chat_message`（`user_id + msg_id + deleted=0`）；不存在或不属于当前用户 → 统一 `40041`（不区分，避免泄露存在性）。
2. **判断影响**：读当天 `diary`；若 `diary.status=1` 且该消息 `exclude_from_diary != 1`，记 `needRegenerateDiary=true`。
3. **软删消息**：写 `chat_message`，`deleted = UNIX_TIMESTAMP()`、`content = NULL`、`media_url = NULL`。
4. **扣减计数**：写 `chat_session.message_count = GREATEST(message_count-1, 0)`。
5. **级联事件**：写 `diary_event`，按 `source_turn_id` 软删该轮抽出的事件，并标记 `deleted_source = 2`。
6. **级联记忆**：写 `user_memory`，按 `source_msg_id` 软删；把被删记忆 ID 发 Kafka `ai.memory.embedding.delete.trigger`，数据去向为 Python。
7. **标记摘要**：写 `daily_summary.recalc_status = 1`，下次摘要重算时排除该消息。
8. **标记日记**：若第 2 步为真，写 `diary.status 1 → 3`（需重算）。
9. **出参**：返回 `needRegenerateDiary`。

> 涉及表：`chat_message`、`chat_session`、`diary`、`diary_event`、`user_memory`、`daily_summary`。幂等：重复删除返回成功。当前仅实现第 3、4 步，其余为设计目标（见 5.11）。

---

### 不进日记✅

| 项 | 值 |
|----|----|
| **Path** | `/api/chat/messages/{msgId}/exclude-from-diary` |
| **Method** | POST |
| **是否需登录** | ✅ |
| **接口描述** | 标记该条消息不写入日记/摘要/记忆（不删消息）；若当天日记 `status=1` 则置 `3`（需重算），`0/2/3` 不变 |

**路径参数**：`msgId` - 消息 ID

**返回数据**：`{ "ok": true, "diaryStatus": 3 }`（diaryStatus 可能不变）

**处理逻辑**

1. **取用户与消息**：`userId` 来自 accessToken；读 `chat_message`（`user_id + msg_id + deleted=0`）；不存在 → `40041`。
2. **标记排除**：写 `chat_message.exclude_from_diary 0 → 1`；消息本身保留。
3. **标记日记**：读当天 `diary`；若 `status=1`，写 `diary.status 1 → 3`。
4. **标记摘要**：写 `daily_summary.recalc_status 0 → 1`。
5. **出参**：返回 `{ ok, diaryStatus }`；无日记时 `diaryStatus=0`。

> 涉及表：`chat_message`、`diary`、`daily_summary`。幂等：已标记再调用状态不变。

---

### 取消不进日记✅

| 项 | 值 |
|----|----|
| **Path** | `/api/chat/messages/{msgId}/include-in-diary` |
| **Method** | POST |
| **是否需登录** | ✅ |
| **接口描述** | 取消标记，恢复该消息进入日记/摘要/记忆 |

**路径参数**：`msgId` - 消息 ID

**返回数据**：`{ "ok": true }`

**处理逻辑**

1. **取用户与消息**：`userId` 来自 accessToken；读 `chat_message`；不存在 → `40041`。
2. **取消标记**：写 `chat_message.exclude_from_diary 1 → 0`。
3. **标记日记**：读当天 `diary`；若 `status=1`，写 `diary.status 1 → 3`。
4. **标记摘要**：写 `daily_summary.recalc_status 0 → 1`。
5. **出参**：返回 `{ ok: true }`。

> 涉及表：`chat_message`、`diary`、`daily_summary`。幂等。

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

**处理逻辑**

1. **取用户与轮次**：`userId` 来自 accessToken；`turnId` 来自请求体。
2. **校验归属**：读 `chat_message`，确认该 `turn_id` 属于当前用户；不属于 → `40003`。
3. **通知 Python**：调 `/internal/ai/cancel`，请求体 `turn_id`；Python 从 `Map<turnId, Task>` 找到任务并取消，数据去向为内网 HTTP。
4. **关闭流**：关闭对应 `SseEmitter`；已落库的助手片段保留，未落库片段丢弃。
5. **出参**：返回 `{ ok: true }`；任务已完成或不存在也返回成功。

> 读配置：`ai.proxy.*`；超时 3s。涉及表：`chat_message`（只读校验归属）。幂等。

---

### 清空上下文

| 项 | 值 |
|----|----|
| **Path** | `/api/chat/context/reset` |
| **Method** | POST |
| **是否需登录** | ✅ |
| **接口描述** | 清 Redis 对话上下文，不删历史消息（替代"新建会话"） |

**返回数据**：`{ "ok": true }`

**处理逻辑**

1. **取用户**：`userId` 来自 accessToken。
2. **删缓存**：删 Redis `daylive:chat:context:{userId}`；数据去向为 Redis。
3. **不动历史**：`chat_message`、`chat_session` 保持不变，当天日记仍聚合全部历史消息。
4. **出参**：返回 `{ ok: true }`。

> Redis：`chat:context:{userId}`。只影响下一轮 AI 上下文。幂等。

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

**处理逻辑**

1. **取用户与消息**：`userId` 来自 accessToken；读 `chat_message`；不存在 → `40041`。
2. **校验类型**：`message_type` 必须为 `audio`，否则 `40000`。
3. **防重复**：读 `async_retry_task`，查 `task_type=asr_retry AND biz_id=msgId AND status IN (0,1)`；命中则直接返回成功。
4. **建任务**：写 `async_retry_task`，`status=0`、`max_retry=3`、`payload={msgId, mediaUrl}`。
5. **异步识别**：任务 `0→1`；从 OSS 下载音频 → 调微信/Python ASR → 写 `chat_message.content`（识别文本），保留 `media_url`；成功 `1→2`，失败 `1→3` 并退避重试。
6. **出参**：立即返回 `{ ok: true }`，前端轮询消息详情取 `asrText`。

> 涉及表：`chat_message`、`async_retry_task`。幂等键：`msgId` + 进行中任务。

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

前端据此拿到助手消息 ID。此时助手消息已入库占位：`content=NULL`、`generate_status=0`，因此断流期间也能用该 `msgId` 查到「生成中」状态。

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
| 首帧 | 必须先发 `meta`，助手消息已入库占位（`content=NULL`、`generate_status=0`） |
| 增量拼接 | `delta.text` 是增量片段，前端自行拼接 |
| 取消 | 前端点「停止」→ `POST /api/chat/cancel` → 服务端发 `done(cancelled)` → 前端 abort RequestTask |
| 断线恢复 | 不重连 SSE，改用 `GET /api/chat/messages/{msgId}` 轮询；占位行已存在，按 `generateStatus` 判断：0 继续轮询，1 取内容，2/3 终止。1s→3s→5s 退避，最多 30s |
| 幂等重发 | 同一 msgId 已完成时只回 `meta` + 单帧 `done`（replayed: true） |

---

## 1.3 日记模块

### 日记列表✅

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

**处理逻辑**

1. **取用户**：`userId` 来自 accessToken。
2. **分页**：`PageHelper.startPage(pageNum, pageSize)`，默认 1/20。
3. **查日记**：读 `diary`，固定条件 `user_id = ? AND deleted = 0`；按入参追加：
   - `startDate/endDate` → `diary_date BETWEEN ? AND ?`
   - `mood` → `mood = ?`
   - `eventType` → `EXISTS (SELECT 1 FROM diary_event e WHERE e.diary_id=d.id AND e.event_type=? AND e.deleted=0)`
   - `keyword` → `MATCH(title, content) AGAINST(?)`（`ft_content` ngram 索引）
4. **排序与出参**：`diary_date DESC`，返回 `total + list`。

> 涉及表：`diary`、`diary_event`。只读。

---

### 日记详情✅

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
| events | array | 否 | 事件列表（AI 抽取 + 手动编辑） |
| ├─ eventId | long | 是 | 事件 ID |
| ├─ eventType | string | 是 | 事件类型 |
| ├─ eventName | string | 是 | 事件名称 |
| ├─ eventTime | string | 否 | 事件时间 `HH:mm` |
| ├─ location | string | 否 | 地点 |
| ├─ peopleInvolved | array | 否 | 涉及人物（内部 `people_involved` JSON 数组转驼峰） |
| ├─ emotion | string | 否 | 情感倾向 |
| ├─ summary | string | 否 | 摘要 |
| ├─ source | string | 是 | `auto`（AI 抽取，只读）/ `manual`（用户编辑，可改） |
| └─ sourceTurnIds | array | 否 | 来源 turn_id（用于回溯原始对话） |
| generatedAt | string | 否 | AI 生成时间 |
| createdAt | string | 是 | 创建时间 |

**处理逻辑**

1. **取用户**：`userId` 来自 accessToken。
2. **查日记**：读 `diary`，条件 `id = ? AND user_id = ? AND deleted = 0`；未命中 → `40042`。
3. **查事件**：读 `diary_event`，条件 `diary_id = ? AND deleted = 0`，按 `event_time ASC, id ASC`。
4. **组装出参**：`belongDate=diary_date`、`wordCount`、`status`、`aigcMarked=1`；事件 `eventTime` 由 `DATETIME` 取 `HH:mm`，`location` 取 `event_location`，`peopleInvolved` 由 `people_involved` JSON 数组反序列化，`source` 由 `source_turn_id` 推导（`manual` → manual，其余 → auto）。
5. **隐藏字段**：`raw_transcript` 不对外返回。

> 涉及表：`diary`、`diary_event`。只读；越权与不存在统一 `40042`。

---

### 触发日记生成✅

| 项 | 值 |
|----|----|
| **Path** | `/api/diaries/generate` |
| **Method** | POST |
| **是否需登录** | ✅ |
| **接口描述** | 按 belong_date 聚合当天有效消息异步触发生成，返回任务 ID |

**请求参数（Body - JSON）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| diaryDate | string | 否 | 指定日期，默认"昨天" |

**返回数据**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| taskId | string | 是 | 异步任务 ID（`async_retry_task.id`） |
| diaryId | long | 是 | 日记 ID（新建或已存在均返回） |

**处理逻辑**

1. **取用户与日期**：`userId` 来自 accessToken；`diaryDate` 来自请求体。为空时取最后一个已结束日期，即 `DateUtils.toBelongDate(now - 1d)`。
2. **统计有效消息**：读 `chat_message`，条件 `user_id = ? AND belong_date = ? AND deleted = 0 AND exclude_from_diary = 0 AND content 非空`，且只统计「有效 turn」——该 turn 的 `user` 消息仍满足 `deleted=0 AND exclude_from_diary=0`。数量为 0 → `40046`。
3. **查已有日记**：读 `diary`，条件 `user_id + diary_date + deleted = 0`。
   - 命中且 `status=1` → `40043`「今日日记已存在，请调用 regenerate 或先删除」。
   - 命中且 `status ∈ {0,2,3}` → 暂存 `diaryId`，准备重新置 0。
   - 未命中 → `diaryId=null`，准备插入。
4. **防重复任务**：拼 `bizId = userId + ":" + date`；读 `async_retry_task`，条件 `task_type = diary_generate AND biz_id = ? AND status IN (0,1)`。命中 → 复用该 `taskId`，不新建任务。
5. **置生成中**：无日记 → 写 `diary`（`status=0`、`generate_type`、`diary_date`），回填自增主键到 `diaryId`；已有 `status ∈ {0,2,3}` → 写 `diary.status = 0`，`diaryId` 取已有 ID。**这一步必须在建任务前完成**，否则异步回执没有可更新的行。
6. **新建任务**：写 `async_retry_task`，`status=0`、`retry_count=0`、`max_retry=3`、`payload={userId, diaryDate}`；回填 `taskId`。
7. **投递异步**：任务状态 `0 → 1`；读当天有效消息 → 调 Python `/internal/ai/diary/generate` → 更新 `diary`（`status 0→1`、`generated_at`、`word_count`、`raw_transcript`）→ 先软删该日记旧的 `auto` 事件（`deleted_source=3`），再按 `events[]` upsert → 写 `chat_session.status 0→1` → 任务 `1→2`。
8. **失败处理**：任务 `1 → 3`，写 `error_msg`、`retry_count+1`、`next_retry_at`；`diary.status 0 → 2`。用户点「重新生成」时由 `regenerate` 写回 `0` 再重试。
9. **出参**：返回 `taskId` 与 `diaryId`（新建或已有都返回）。

> 读配置：`ai.proxy.*`。涉及表：`chat_message`、`diary`、`async_retry_task`、`chat_session`、`diary_event`。幂等键：`userId:date` + 进行中任务。

---

### 重新生成日记✅

| 项 | 值 |
|----|----|
| **Path** | `/api/diaries/{id}/regenerate` |
| **Method** | POST |
| **是否需登录** | ✅ |
| **接口描述** | 消息被删除/排除后覆盖重生成 |

**路径参数**：`id` - 日记 ID

**返回数据**：`{ "taskId": "xxx" }`

**处理逻辑**

1. **取用户与日记**：`userId` 来自 accessToken；读 `diary`（`id + user_id + deleted=0`）；不存在 → `40042`。
2. **防重复**：拼 `bizId = userId + ":" + diary.diaryDate`；读 `async_retry_task`（`task_type=diary_generate`、`biz_id`、`status IN (0,1)`）；命中直接返回其 `taskId`。
3. **置生成中**：`diary.status ∈ {0,1,2,3}` 一律写 `0`；旧正文保留，等新结果成功后再覆盖。`status=0` 且无进行中任务时同样允许重试。
4. **新建任务**：写 `async_retry_task`（`status=0`、`max_retry=3`、`payload={userId, diaryDate}`）。
5. **投递异步**：同「触发日记生成」第 7-8 步，最终 upsert `diary`、`diary_event`，更新 `chat_session`，任务 `1→2` 或 `1→3`。
6. **出参**：返回 `{ taskId }`。

> 涉及表：`diary`、`async_retry_task`、`diary_event`、`chat_session`。幂等：进行中任务拦截。

---

### 生成状态查询✅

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
| taskId | string | 是 | 回显任务 ID |
| status | string | 是 | `pending` / `processing` / `success` / `failed` |
| progress | integer | 是 | 进度百分比 0-100 |
| diaryId | long | 否 | 成功后返回日记 ID |
| errorMessage | string | 否 | 失败时的错误信息 |
| belongDate | string | 否 | 失败时的兜底字段（`yyyy-MM-dd`） |

**处理逻辑**

1. **取用户与任务**：`userId` 来自 accessToken；按 `taskId` 读 `async_retry_task`。
2. **校验归属**：任务不存在，或 `biz_id` 不以 `userId:` 开头 → `40045`。
3. **状态映射**：`0→pending`、`1→processing`、`2→success`、`3→failed`，数据来源为 `async_retry_task.status`。
4. **进度映射**：`0→0`、`1→50`、`2→100`、`3→0`。
5. **回填日记**：`status=2` 时，从 `biz_id` 解析日期，读 `diary`（`user_id + diary_date + deleted=0`），把 `diary.id` 写入 `diaryId`。
6. **出参**：返回 `taskId`、`status`、`progress`、`diaryId`、`errorMessage`、`belongDate`。

> 涉及表：`async_retry_task`、`diary`。只读。

---

### 今日日记状态✅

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

**处理逻辑**

1. **取用户**：`userId` 来自 accessToken。
2. **算今天**：`today = DateUtils.toBelongDate(now)`，04:00 日切。
3. **查日记**：读 `diary`，条件 `user_id + diary_date + deleted=0`。
4. **出参**：未命中返回 `hasDiary=false`、`status=0`、`diaryId=null`；命中返回 `hasDiary=true`、`status`、`diaryId`。

> 涉及表：`diary`。只读。

---

### 更新日记✅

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
| events | array | 否 | 手动事件数组；每项含 `eventType/eventName/eventTime/location/emotion/summary/peopleInvolved`，全量替换 `source_turn_id='manual'` 的事件，AI 事件不受影响 |

**返回数据**：`{ "ok": true }`

**处理逻辑**

1. **取用户与日记**：`userId` 来自 accessToken；读 `diary`（`id + user_id + deleted=0`）；不存在 → `40042`。
   - `diary.status=0`（正在生成）→ `40044`，避免覆盖进行中的任务。
   - `status=1/2/3` 均允许编辑。
2. **重算字数**：若入参 `content` 非空，`wordCount = 去除所有空白字符后的长度`；数据来源为请求体。
3. **更新正文**：写 `diary` 的 `title/content/mood/weather/word_count`，并 `version = version + 1`；更新条件带 `id + user_id + deleted=0`，建议带旧 `version` 做乐观锁。
4. **替换手动事件**：若入参 `events` 非空：
   - 只软删 `source_turn_id='manual'` 的旧事件：`deleted=UNIX_TIMESTAMP()`、`deleted_source=3`
   - **AI 抽取事件（`source_turn_id != 'manual'`）保留**
   - 批量写新手动事件：`source_turn_id='manual'`、`event_date=diary_date`、`event_time` 由 `diary_date + HH:mm` 拼成 `DATETIME`，时间非法则置 null
5. **不改变日记状态**：用户编辑视为最终态，`diary.status` 保持不变，也不触发重算；如需重算由用户显式调用 `regenerate`。
6. **出参**：返回 `{ ok: true }`。

> 涉及表：`diary`、`diary_event`。事务保证正文与手动事件同成败；乐观锁防并发覆盖。

---

### 删除日记✅

| 项 | 值 |
|----|----|
| **Path** | `/api/diaries/{id}` |
| **Method** | DELETE |
| **是否需登录** | ✅ |
| **接口描述** | 软删除到回收站 |

**返回数据**：`{ "ok": true }`

**处理逻辑**

1. **取用户与日记**：`userId` 来自 accessToken；读 `diary`（`id + user_id + deleted=0`）；不存在或非本人 → `40042`。任何 `status`（0/1/2/3）均可删除。
2. **软删日记**：写 `diary.deleted = UNIX_TIMESTAMP()`，数据进入回收站。
3. **软删事件**：写 `diary_event.deleted = UNIX_TIMESTAMP()`、`deleted_source = 1`，条件 `diary_id + deleted=0`。
4. **回退时间线**：写 `chat_session.status 1 → 0`，条件 `user_id + diary_date + deleted=0`。
5. **出参**：返回 `{ ok: true }`；保留 30 天，可恢复。

> 涉及表：`diary`、`diary_event`、`chat_session`。幂等：已删除再调用返回成功。

---

### 日历数据✅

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

**处理逻辑**

1. **取用户与年月**：`userId` 来自 accessToken；`yearMonth` 来自查询参数，格式 `yyyy-MM`，非法 → `40000`。
2. **算边界**：得到当月第一天与最后一天。
3. **查日记**：读 `diary`，条件 `user_id + diary_date BETWEEN 首日 AND 末日 + deleted=0`。
4. **建日期映射**：把查询结果按 `diary_date` 放入 Map，数据来源为 MySQL。
5. **补齐整月**：遍历当月每一天，组装 `{ date, hasDiary, mood, diaryId, status }`；无日记的日期也返回。
6. **出参**：返回 `{ month, days[] }`。

> 涉及表：`diary`。只读；一次查询覆盖整月，避免按天 N+1。

---

### 统计数据✅

| 项 | 值 |
|----|----|
| **Path** | `/api/diaries/stats` |
| **Method** | GET |
| **是否需登录** | ✅ |
| **接口描述** | 总数、连续打卡、本月统计 |

**返回数据**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| totalCount | long | 是 | 成功日记总数（`status=1`） |
| currentStreak | integer | 是 | 当前连续打卡天数 |
| maxStreak | integer | 是 | 历史最长连续天数 |
| thisMonthCount | integer | 是 | 本月成功日记数（`status=1`） |
| thisMonthWordCount | integer | 是 | 本月成功日记总字数（`status=1`） |

**处理逻辑**

1. **取用户**：`userId` 来自 accessToken；计算当月首日与末日。
2. **查总数**：读 `diary`，`COUNT(*)`（`user_id + deleted=0 AND status=1`）。
3. **查本月**：读 `diary`，当月 `COUNT(*)` 与 `SUM(word_count)`（`status=1`）。
4. **查日期列表**：读 `diary`，取 `status=1` 的 `diary_date`，按升序。
5. **算连续天数**：遍历日期，相邻差 1 天则连续计数 +1，否则重置；记录最大值 `maxStreak`。
6. **算当前连续**：最后一天是今天或昨天时，`currentStreak = 当前连续计数`，否则为 0。
7. **出参**：返回 `totalCount`、`thisMonthCount`、`thisMonthWordCount`、`currentStreak`、`maxStreak`。

> 涉及表：`diary`。只读；统计口径统一为 **`status=1` 的成功日记**，生成中/失败/需重算不计入总数和连续天数。

---

### 回收站列表✅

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

**处理逻辑**

1. **取用户**：`userId` 来自 accessToken。
2. **分页**：`PageHelper.startPage(pageNum, pageSize)`，默认 1/20。
3. **查回收站**：读 `diary`，条件 `user_id = ? AND deleted > 0 AND deleted >= UNIX_TIMESTAMP(now - 30d)`，按 `deleted DESC`。
4. **转出参**：把 `deleted`（秒级时间戳）格式化为 `deletedAt`。
5. **出参**：返回 `total + list`；超过 30 天的记录由清理任务物理删除，不在列表展示。

> 涉及表：`diary`。只读。

---

### 恢复日记✅

| 项 | 值 |
|----|----|
| **Path** | `/api/diaries/{id}/restore` |
| **Method** | POST |
| **是否需登录** | ✅ |
| **接口描述** | 从回收站恢复 |

**返回数据**：`{ "ok": true }`

**处理逻辑**

1. **取用户与日记**：`userId` 来自 accessToken；读 `diary`，条件 `id + user_id + deleted > 0`；不存在 → `40042`。
2. **校验期限**：`deleted` 早于 30 天前 → `40000`「已超过恢复期限」。
3. **检查冲突**：读 `diary`，条件 `user_id + diary_date + deleted=0`；已存在 → `40043`（同日只能一篇）。
4. **恢复日记**：写 `diary.deleted = 0`。
5. **恢复事件**：只恢复**因删日记而软删**的事件：写 `diary_event.deleted = 0`，条件 `diary_id = ? AND deleted_source = 1`；因删消息（2）或重生成（3）软删的事件不恢复。
6. **恢复时间线**：`diary.status=1` 时写 `chat_session.status = 1`；`0/2/3` 时写 `0`。
7. **出参**：返回 `{ ok: true }`。

> 涉及表：`diary`、`diary_event`、`chat_session`。唯一键兜底并发。

---

### 永久删除✅

| 项 | 值 |
|----|----|
| **Path** | `/api/diaries/{id}/permanent` |
| **Method** | DELETE |
| **是否需登录** | ✅ |
| **接口描述** | 彻底删除（不可恢复） |

**返回数据**：`{ "ok": true }`

**处理逻辑**

1. **取用户与日记**：`userId` 来自 accessToken；读 `diary`，条件 `id + user_id + deleted > 0`；不存在 → `40042`。
2. **物理删事件**：删 `diary_event`，条件 `diary_id = ?`。
3. **物理删日记**：删 `diary`，条件 `id + user_id`。
4. **不级联记忆**：`user_memory` 独立于日记，保留由用户单独管理。
5. **出参**：返回 `{ ok: true }`；不可恢复。

> 涉及表：`diary`、`diary_event`。仅允许删除回收站中的日记。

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

**处理逻辑**

1. **取用户与日记**：`userId` 来自 accessToken；读 `diary`（`id + user_id + deleted=0`）；不存在或不属于当前用户 → `40042`。
2. **校验状态与类型**：`diary.status` 必须为 `1`（只有成功日记可导出），否则 `40044`；`exportType` 必须为 `image/pdf/text`，否则 `40000`。
3. **防重复**：读 `export_task`，条件 `user_id + biz_id + export_type + status IN (0,1)`；命中直接返回已有 `taskId`。
4. **建任务**：写 `export_task`，`task_id=UUID`、`export_type`、`biz_id=diaryId`、`status=0`。
5. **异步生成**：读 `diary + diary_event` → 渲染长图/PDF/文本 → 上传 OSS → 写 `file_url`、`file_size`、`expire_at=now+7d`、`status=2`；失败 `status=3`、`error_msg`。
6. **出参**：返回 `{ taskId }`。

> 涉及表：`diary`、`diary_event`、`export_task`。幂等键：`user_id + biz_id + export_type`。

---

### 导出结果

| 项 | 值 |
|----|----|
| **Path** | `/api/diaries/export/{taskId}` |
| **Method** | GET |
| **是否需登录** | ✅ |
| **接口描述** | 查询导出状态；文件保留 7 天，成功时返回 10 分钟有效的临时下载 URL |

**返回数据**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| status | string | 是 | `pending` / `processing` / `success` / `failed` |
| downloadUrl | string | 成功时必填 | 签名下载 URL（10 分钟有效） |
| urlExpireAt | string | 成功时必填 | 下载 URL 过期时间 |
| fileExpireAt | string | 成功时必填 | 导出文件保留截止时间（生成后 7 天） |

**处理逻辑**

1. **取用户与任务**：`userId` 来自 accessToken；按 `task_id` 读 `export_task`。
2. **校验归属**：任务不存在或 `user_id` 不匹配 → `40045`。
3. **状态映射**：`0→pending`、`1→processing`、`2→success`、`3→failed`。
4. **生成下载链接**：`status=2` 时，把 `file_url`（OSS objectKey）签成 10 分钟临时 URL；数据去向为响应体。
5. **过期处理**：文件已过期或被清理 → 按 `failed` 返回，提示重新导出。
6. **出参**：返回 `status`、`downloadUrl`、`urlExpireAt`（10 分钟）、`fileExpireAt`（文件 7 天）、`errorMessage`。

> 涉及表：`export_task`；OSS 签名。只读；下载 URL 不落库。

---

## 1.4 用户模块

### 用户信息✅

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

**处理逻辑**

1. **取用户**：`userId` 来自 accessToken。
2. **查用户**：读 `user`，条件 `id = ? AND deleted = 0`；未命中 → `40001`。
3. **解密手机号**：若 `phone_encrypted` 非空，用 `encrypt.key` 做 AES-256-GCM 解密，数据来源为 `user.phone_encrypted`。
4. **组装出参**：`id/nickname/avatarUrl/gender/phone/remindEnabled/remindTime/createdAt`；手机号中间四位脱敏。
5. **头像**：返回 `avatar_url` 的 objectKey，展示时另调签名接口。

> 读配置：`encrypt.key`。涉及表：`user`。只读。

---

### 更新用户信息✅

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

**处理逻辑**

1. **取用户**：`userId` 来自 accessToken；读 `user` 确认存在；不存在 → `40001`。
2. **校验入参**：`nickname` ≤ 50 字、`gender ∈ {0,1,2}`、`avatarUrl` 必须以 `user/{userId}/` 开头，否则 `40003`。
3. **昵称审核**：`nickname` 变更时调 `msgSecCheck`，不通过 → `40011`。
4. **写用户**：更新 `user.nickname/avatar_url/gender`，只写非空字段，条件 `id + deleted=0`；不覆盖手机号相关列。
5. **出参**：返回 `{ ok: true }`。

> 涉及表：`user`。昵称/头像变更建议写 `content_audit_task`，便于追溯。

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

**处理逻辑**

1. **取用户与文件**：`userId` 来自 accessToken；`file` 来自 multipart 表单。
2. **校验文件**：非空、≤ 2MB、类型 `jpg/jpeg/png/webp`，并校验 magic number；超限 → `40050`，类型不符 → `40051`。
3. **生成对象名**：`objectKey = user/{userId}/avatar/{UUID}.{ext}`，数据来源为用户 ID 与文件类型。
4. **上传 OSS**：文件数据去向为 OSS 私有桶；失败 → `40052`。
5. **写用户**：更新 `user.avatar_url = objectKey`，条件 `id + deleted=0`。
6. **清理旧头像**：异步删除旧 objectKey；失败只记日志。
7. **出参**：返回 `{ avatarUrl: objectKey }`。

> 读配置：OSS `endpoint/bucket/accessKey`。涉及表：`user`。每次上传生成新对象，天然幂等。

---

### 绑定手机号✅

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

**处理逻辑**

1. **取用户**：`userId` 来自 accessToken；读 `user`；不存在 → `40001`。
2. **换手机号**：`code` 来自请求体，调微信手机号接口换明文；失败 → `40031`。
3. **查重**：对明文算 `sha256Hex`，读 `user`（`phone_hash = ? AND deleted=0`）；命中且不是当前用户 → `40030`。
4. **加密**：用 `encrypt.key` 做 AES 加密，数据来源为微信返回的明文。
5. **写用户**：更新 `user.phone_encrypted = 密文`、`user.phone_hash = 哈希`，条件 `id + deleted=0`。
6. **出参**：返回脱敏手机号。

> 读配置：`encrypt.key`、微信 `appid/secret`。涉及表：`user`。唯一键 `uk_phone` 兜底并发。

---

### 提醒设置✅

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

**处理逻辑**

1. **取用户**：`userId` 来自 accessToken。
2. **查设置**：读 `user` 的 `remind_enabled`、`remind_time`；不存在 → `40001`。
3. **出参**：返回 `{ enabled: remind_enabled == 1, remindTime }`；未开启且未设置时 `remindTime=null`。

> 涉及表：`user`。只读；`remind_time` 是用户时区下的 `HH:mm`。

---

### 更新提醒设置✅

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

**处理逻辑**

1. **取用户**：`userId` 来自 accessToken。
2. **校验入参**：`enabled=true` 时 `remindTime` 必填；格式必须 `HH:mm` 且在 `00:00~23:59`，否则 `40000`。
3. **写用户**：更新 `user.remind_enabled`（`0/1`）与 `user.remind_time`，条件 `id + deleted=0`。
4. **出参**：返回 `{ ok: true }`。

> 涉及表：`user`。关闭提醒时保留 `remind_time`，便于下次直接开启。

---

### 统计概览✅

| 项 | 值 |
|----|----|
| **Path** | `/api/user/stats/overview` |
| **Method** | GET |
| **是否需登录** | ✅ |
| **接口描述** | 用户维度统计（日记数/连续打卡/总字数等） |

**返回数据**

| 名称 | 类型 | 是否必填 | 说明 |
|------|------|---------|------|
| diaryCount | long | 是 | 成功日记总数（`status=1`） |
| currentStreak | integer | 是 | 当前连续打卡天数 |
| totalWordCount | long | 是 | 历史总字数 |
| memoryCount | integer | 是 | 长期记忆条数 |

**处理逻辑**

1. **取用户**：`userId` 来自 accessToken。
2. **查日记数**：读 `diary`，`COUNT(*)`，条件 `user_id + deleted=0 AND status=1`。
3. **查连续天数**：读 `diary.diary_date`（`status=1`）倒序，计算以今天/昨天为起点的连续天数。
4. **查总字数**：读 `diary`，`SUM(word_count)`（`status=1`），空值按 0。
5. **查记忆数**：读 `user_memory`，`COUNT(*)`，条件 `user_id + deleted=0`。
6. **出参**：返回 `diaryCount`、`currentStreak`、`totalWordCount`、`memoryCount`。

> 涉及表：`diary`、`user_memory`。只读。

---

### 申请全量导出

| 项 | 值 |
|----|----|
| **Path** | `/api/user/data-export` |
| **Method** | POST |
| **是否需登录** | ✅ |
| **接口描述** | 申请导出全部个人数据（PIPL 可携带权） |

**返回数据**：`{ "taskId": "xxx" }`

**处理逻辑**

1. **取用户**：`userId` 来自 accessToken。
2. **防重复**：读 `export_task`，条件 `user_id + export_type=full_data + status IN (0,1)`；命中直接返回已有 `taskId`。
3. **建任务**：写 `export_task`，`task_id=UUID`、`export_type=full_data`、`status=0`。
4. **异步打包**：读 `user` / `diary` / `diary_event` / `user_memory` / `chat_message`，生成 JSON + 媒体清单 ZIP，数据去向为临时文件。
5. **上传与回写**：ZIP 上传 OSS，写 `file_url`、`file_size`、`expire_at=now+7d`、`status=2`；失败 `status=3`、`error_msg`。
6. **出参**：返回 `{ taskId }`。

> 涉及表：`user`、`diary`、`diary_event`、`user_memory`、`chat_message`、`export_task`。合规：文件 7 天后清理。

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
| downloadUrl | string | 成功时必填 | 签名下载 URL（10 分钟有效） |
| urlExpireAt | string | 成功时必填 | 下载 URL 过期时间 |
| fileExpireAt | string | 成功时必填 | 导出文件保留截止时间（生成后 7 天） |

**处理逻辑**

1. **取用户与任务**：`userId` 来自 accessToken；按 `task_id` 读 `export_task`。
2. **校验归属**：任务不存在或 `user_id` 不匹配 → `40045`。
3. **状态映射**：`0→pending`、`1→processing`、`2→success`、`3→failed`。
4. **生成下载链接**：`status=2` 时把 `file_url` 签成 10 分钟临时 URL，数据去向为响应体。
5. **过期处理**：文件已被清理 → 按 `failed` 返回，提示重新申请。
6. **出参**：返回 `status`、`downloadUrl`、`urlExpireAt`（10 分钟）、`fileExpireAt`（文件 7 天）。

> 涉及表：`export_task`；OSS 签名。只读。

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
| dir | string | 是 | 上传目录（`user/{userId}/chat/{type}/`） |
| expire | long | 是 | 过期时间戳 |

**处理逻辑**

1. **取用户与类型**：`userId` 来自 accessToken；`type` 来自查询参数，必须为 `image/audio`，否则 `40000`。
2. **读配置**：读取 OSS `endpoint/bucket/accessKeyId/accessKeySecret` 与上传域名。
3. **生成目录**：`dir = user/{userId}/chat/{type}/`（图片 `chat/image/`、语音 `chat/audio/`），数据来源为用户 ID 与类型。
4. **构造 policy**：有效期 10 分钟；限制大小（图片 10MB / 音频 20MB）；`starts-with key` 限定到本用户目录。
5. **签名**：`policy = base64(JSON)`，`signature = base64(HMAC-SHA1(secret, policy))`，数据去向为响应体。
6. **出参**：返回 `accessKeyId`、`policy`、`signature`、`host`、`dir`、`expire`；不返回 secret。

> 读配置：`oss.*`。涉及表：无。建议后续改 STS 临时凭证。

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

**处理逻辑**

1. **取用户与对象名**：`userId` 来自 accessToken；`objectKey` 来自查询参数。
2. **校验归属**：`objectKey` 必须以 `user/{userId}/` 开头，否则 `40003`；允许 `avatar/`、`chat/image/`、`chat/audio/`、`share/`、`export/` 全部子目录。
3. **校验有效期**：`expireSeconds` 默认 600，上限 3600；非法值回退默认。
4. **生成签名**：按 OSS 规则为 `GET` 生成带 `Expires + Signature` 的临时 URL，数据去向为响应体。
5. **出参**：返回 `{ url, expireAt }`。

> 读配置：`oss.*`。涉及表：无。只读；签名 URL 不缓存。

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

**处理逻辑**

1. **取用户与模板**：`userId` 来自 accessToken；`templateIds` 来自请求体，数量 ≤ 5，否则 `40000`。
2. **校验模板**：与配置 `subscribe.templates` 比对；非法模板忽略或返回 `40061`。
3. **累加额度**：逐个写 `subscribe_record`（唯一键 `user_id + template_id`）：`quota + 1`、`total_authorized + 1`、`last_authorized_at = NOW()`。
4. **出参**：返回 `{ ok: true }`。

> 读配置：订阅模板白名单。涉及表：`subscribe_record`。同一次授权重复上报会多加额度，前端应避免重复提交。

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

**处理逻辑**

1. **取用户**：`userId` 来自 accessToken。
2. **汇总额度**：读 `subscribe_record`，`SUM(quota)`，条件 `user_id = ? AND quota > 0`。
3. **出参**：返回 `{ remainCount }`；无记录时为 0。

> 涉及表：`subscribe_record`。只读；推送成功后由推送任务扣减 `quota`。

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

**处理逻辑**

1. **取用户**：`userId` 来自 accessToken。
2. **分页**：`PageHelper.startPage(pageNum, pageSize)`，默认 1/20。
3. **查记忆**：读 `user_memory`，固定条件 `user_id + deleted=0`；按入参追加 `memory_type = ?`、`importance >= ?`。
4. **排序**：`importance DESC, last_recalled_at DESC, id DESC`。
5. **转出参**：`related_entities` 从 JSON 解析为数组；`lastRecalledAt` 为空不返回。
6. **出参**：返回 `total + list`。

> 涉及表：`user_memory`。只读。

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

**处理逻辑**

1. **取用户**：`userId` 来自 accessToken。
2. **校验入参**：`memoryType` 在枚举内；`content` 1~500 字；`importance ∈ 1..5`，默认 3；否则 `40000`。
3. **内容审核**：`content` 调 `msgSecCheck`，不通过 → `40010`。
4. **写记忆**：写 `user_memory`，`source='manual'`、`embedding_status=0`、`deleted=0`、`related_entities` 存 JSON。
5. **写白名单**：`SADD daylive:user:valid_memories:{userId} {memoryId}`，数据去向为 Redis。
6. **触发向量化**：事务提交后发 Kafka `ai.memory.embedding.trigger`，数据去向为 Python。
7. **出参**：返回 `{ id, ok: true }`；向量化失败不回滚业务，`embedding_status=2` 由补偿任务重试。

> 读配置：`ai.proxy.*`。涉及表：`user_memory`；Redis：`user:valid_memories:{userId}`。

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

**处理逻辑**

1. **取用户与记忆**：`userId` 来自 accessToken；读 `user_memory`（`id + user_id + deleted=0`）；不存在 → `40000`。
2. **校验入参**：`content` 变更时重新 `msgSecCheck`（不通过 → `40010`）；`importance ∈ 1..5`。
3. **写记忆**：更新 `user_memory.content/importance/updated_at`。
4. **重建向量**：若 `content` 变更，写 `embedding_status = 0`；发 Kafka 删除旧向量，再发 Kafka 重建新向量，数据去向为 Python。
5. **出参**：返回 `{ ok: true }`。

> 涉及表：`user_memory`。向量重建为最终一致，短暂窗口内可能命中旧向量。

---

### 删除记忆

| 项 | 值 |
|----|----|
| **Path** | `/api/memories/{id}` |
| **Method** | DELETE |
| **是否需登录** | ✅ |
| **接口描述** | 删除记忆（软删 MySQL + 异步删向量） |

**返回数据**：`{ "ok": true }`

**处理逻辑**

1. **取用户与记忆**：`userId` 来自 accessToken；读 `user_memory`（`id + user_id + deleted=0`）；不存在或已删直接返回成功。
2. **软删记忆**：写 `user_memory.deleted = UNIX_TIMESTAMP()`。
3. **移出白名单**：`SREM daylive:user:valid_memories:{userId} {memoryId}`，数据去向为 Redis。
4. **删向量**：事务提交后发 Kafka `ai.memory.embedding.delete.trigger`（`memory_id + user_id`），数据去向为 Python。
5. **出参**：返回 `{ ok: true }`；向量删除失败由补偿任务重试。

> 涉及表：`user_memory`；Redis 白名单。幂等。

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

**处理逻辑**

1. **取用户与日记**：`userId` 来自 accessToken；读 `diary`（`id + user_id + deleted=0`），且 `status=1`；否则 `40042`。
2. **查缓存**：objectKey 为 `user/{userId}/share/{diaryId}-v{version}.png`；存在且未过期则直接签名返回。
3. **渲染卡片**：数据来源为 `diary` + `diary_event`；渲染标题、日期、心情、正文摘要、AIGC 标识。
4. **上传 OSS**：文件数据去向为 OSS 私有桶；失败 → `40052`。
5. **版本控制**：以 `diary.version` 作为缓存版本，日记编辑后版本变化，旧卡片自动失效。
6. **出参**：返回 7 天有效的签名 `cardUrl`。

> 读配置：`oss.*`、卡片模板。涉及表：`diary`、`diary_event`。幂等键：`diaryId + version`；并发渲染加分布式锁。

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

**处理逻辑**

1. **取用户与日记**：`userId` 来自 accessToken；读 `diary`（`id + user_id + deleted=0`），且 `status=1`；否则 `40042`。
2. **生成标题**：优先 `diary.title`；为空则用「YYYY年M月D日 日记」。
3. **生成图片**：优先已生成的分享卡片签名 URL；无卡片取日记首图；仍无则为 null。
4. **生成路径**：`/pages/diary/detail?id={diaryId}`。
5. **出参**：返回 `{ title, imageUrl, path }`。

> 涉及表：`diary`。只读；`imageUrl` 使用临时签名。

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

**处理逻辑**

1. **读缓存**：读 Redis `daylive:config:app`；命中直接返回，TTL 60s。
2. **读默认配置**：未命中时读 `app-config.yml`，得到最低支持版本、协议链接、客服入口、功能开关、AI 每日上限。
3. **读覆盖配置**：若接入配置中心/后台配置，用其覆盖默认值；数据来源为配置存储。
4. **回写缓存**：写 Redis `daylive:config:app`，TTL 60s。
5. **出参**：返回 `minSupportVersion`、`privacyAgreementUrl`、`userAgreementUrl`、`customerServiceContact`、`features`、`aiDailyLimit`。
6. **版本策略**：本接口不拦截版本；客户端拿 `minSupportVersion` 自行比较，其他业务接口才由拦截器按 `X-Client-Version` 返回 `40006`。

> 读配置：`app-config.yml`、配置中心。Redis：`config:app`。公开接口，不下发敏感配置。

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

**处理逻辑**

1. **GET 校验**：`signature`、`timestamp`、`nonce` 来自查询参数；按微信规则计算签名，通过则原样返回 `echostr`，失败返回 403。
2. **POST 验签**：同样校验签名；安全模式下用 `WxCryptoUtils` 做 AES 解密，数据来源为微信推送的 XML/密文。
3. **解析事件**：读取 `MsgType`/`Event`/`MsgId`/`EventKey`。
4. **落任务**：把事件写入 `async_retry_task`（`status=0`），数据去向为 MySQL；业务处理异步执行。
5. **分发处理**：`wxa_media_check` 回调携带 `trace_id`；Java 按 `chat_message.audit_trace_id` 定位消息（提交审核时已写入），更新 `audit_status`；定位不到则写 `content_audit_task` 人工处理。`subscribe_msg_popup_event` 更新 `subscribe_record` 统计；其他事件记日志后忽略。
6. **幂等**：按 `MsgId`/`EventKey` 在 Redis `SETNX`（5 分钟），重复推送直接返回成功。
7. **响应**：5 秒内返回 `{ "errcode": 0, "errmsg": "ok" }`，避免微信重试。

> 读配置：微信 `token/encodingAesKey/appid`。涉及表：`chat_message`、`content_audit_task`、`subscribe_record`、`async_retry_task`；Redis：幂等 key。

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

**处理逻辑**

1. **取用户**：有 accessToken 则解析出 `userId`，无 token 记为匿名。
2. **校验批次**：`events` 非空且 ≤ 20 条；单条 `eventName` 为空则丢弃该条，不整批失败。
3. **补全字段**：服务端补 `userId/IP/UA/X-Client-Version/serverTime`；客户端 `timestamp` 仅作参考，数据来源为请求头与请求体。
4. **异步写入**：数据去向为 Kafka `track.events` 或分析日志表，不阻塞响应。
5. **出参**：返回 `{ ok: true, acceptedCount }`，`acceptedCount` 为实际接收条数。

> 读配置：埋点开关。涉及表：无（分析存储）。允许重复上报，不做严格幂等。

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

**处理逻辑**

1. **取用户**：有 accessToken 则解析 `userId`，无 token 记为匿名。
2. **校验入参**：`errorType ∈ {js_error, promise_rejection, resource_error}`、`message` 非空，否则 `40000`。
3. **限流**：按 `userId` 或 IP 计数（如 10 次/分钟），超限 → `40021`；计数写 Redis `daylive:rate_limit:track_error:{userId/IP}`。
4. **截断字段**：`stack ≤ 10KB`、`message ≤ 1KB`，防止日志膨胀。
5. **异步写入**：数据去向为错误日志/Kafka `track.errors`，包含 `traceId/deviceInfo/page/userId`。
6. **出参**：返回 `{ ok: true }`；上报失败不影响客户端。

> 涉及 Redis 限流 key；表：无（日志存储）。

---

# 二、管理后台接口（独立前缀 `/admin-api/**`）

> **与小程序接口物理隔离**：不同前缀、不同 JWT 密钥（`AdminJwtUtils`）、不同拦截器；生产环境配合 IP 白名单 / VPN / 独立内网域名。

**角色与权限（唯一口径）**

| 角色 | 权限范围 |
|------|---------|
| `super_admin` | 全部权限：审核、用户封禁、配置、统计、审计查询与导出 |
| `auditor` | 审核工单/举报、内容只读、审计日志查询 |
| `operator` | 用户查询/封禁、配置管理、统计报表 |
| `viewer` | 只读：统计报表、审计日志查询 |

> 所有后台接口按角色校验；无权限 → `40003`。不再使用 `admin` 这个旧角色名。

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
| role | string | 是 | 角色（`super_admin` / `auditor` / `operator` / `viewer`） |

**处理逻辑**

1. **取入参**：`username`、`password` 来自请求体。
2. **查账号**：读 `admin_user`，条件 `username = ? AND deleted = 0`；不存在或密码不匹配统一 `40001`，不区分原因。
3. **验密码**：用 BCrypt 比对 `password_hash`；`status=0` → `40004`。
4. **签发后台 Token**：数据来源为 `admin_user.id` 与 `role`，使用独立 `admin.jwt.secret`，有效期 2h。
5. **写登录信息**：更新 `admin_user.last_login_at`、`last_login_ip`，数据来源为请求 IP。
6. **写审计日志**：写 `admin_audit_log`，`action=login`、`result=0/1`、`ip`、`user_agent`。
7. **出参**：返回 `access_token`、`role`。

> 读配置：`admin.jwt.secret`、`admin.ip-whitelist`。涉及表：`admin_user`、`admin_audit_log`。

---

### 后台登出

| 项 | 值 |
|----|----|
| **Path** | `/admin-api/auth/logout` |
| **Method** | POST |
| **接口描述** | Token 加入黑名单 |

**返回数据**：`{ "ok": true }`

**处理逻辑**

1. **取令牌**：从请求头取后台 Token；缺失或解析失败也继续执行。
2. **写黑名单**：计算剩余有效期，写 Redis `daylive:admin:blacklist:{token} = 1`，TTL 为剩余秒数。
3. **写审计日志**：写 `admin_audit_log`，`action=logout`。
4. **出参**：返回 `{ ok: true }`；重复登出结果一致。

> Redis：`admin:blacklist:{token}`；表：`admin_audit_log`。幂等。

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
| source | string | 否 | 来源（`ai_output` / `media_check` / `user_report` / `manual`） |
| riskLevel | integer | 否 | 风险等级（1 低 / 2 中 / 3 高） |
| pageNum | integer | 否 | 默认 1 |
| pageSize | integer | 否 | 默认 20 |

**返回数据**（分页 list，工单详情含内容预览）

**处理逻辑**

1. **取筛选条件**：`status/source/riskLevel/pageNum/pageSize` 来自查询参数；`status` 默认 0（待处理）。
2. **查工单**：读 `content_audit_task`，按条件过滤，按 `risk_level DESC, created_at ASC` 排序并分页。
3. **取内容预览**：按 `biz_type` 回读 `chat_message` / `diary` / `diary_event` / `user`，只取前 200 字。
4. **脱敏**：关联 `reporter_user_id` 取举报人昵称，手机号/openid 脱敏。
5. **出参**：返回 `total + list`，每项含工单字段与内容预览。

> 涉及表：`content_audit_task`、`chat_message`、`diary`、`diary_event`、`user`。只读。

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

**处理逻辑**

1. **取入参**：`id`、`action`、`reason` 来自路径与请求体；校验角色 `auditor/super_admin`。
2. **查工单**：读 `content_audit_task`；`status` 必须为 `0/1`，否则 `40044`。
3. **执行动作**：按 `action` 写对应业务表：
   - `pass`：不改内容
   - `block`：写 `chat_message.audit_status = 3` 或日记隐藏标记
   - `hide`：写内容隐藏标记
   - `delete_content`：软删 `chat_message/diary/diary_event`
   - `ban_user`：写 `user.status = 0`，并删 Redis `auth:refresh:{userId}`
   - `warn_user`：记录预警，可发订阅消息
4. **关闭工单**：写 `content_audit_task.status = 2`、`handle_action`、`handler_id`、`handled_at`、`reason`。
5. **写审计日志**：写 `admin_audit_log`，含 `before/after` 脱敏快照、操作人、IP。
6. **出参**：返回 `{ ok: true }`。

> 涉及表：`content_audit_task`、`chat_message`、`diary`、`diary_event`、`user`、`admin_audit_log`。幂等：已处理工单再提交 `40044`。

---

### 举报列表

| 项 | 值 |
|----|----|
| **Path** | `/admin-api/audit/reports` |
| **Method** | GET |
| **接口描述** | 用户举报队列（source=user_report） |

**返回数据**（分页 list）

**处理逻辑**

1. **取条件**：固定 `source='user_report'`，`status` 默认 0，分页参数来自查询。
2. **查工单**：读 `content_audit_task`，按 `risk_level DESC, created_at ASC` 排序。
3. **出参**：返回 `id`、`biz_type`、`biz_id`、`reason_code`、`description`、`risk_level`、`reporter_user_id`（脱敏）、`created_at`；可附内容摘要。

> 涉及表：`content_audit_task`、`user`。只读；处理入口复用「处理工单」。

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

**处理逻辑**

1. **取条件**：`keyword/status/pageNum/pageSize` 来自查询参数；校验后台角色。
2. **解析关键词**：11 位手机号 → 服务端算 `sha256Hex`，数据去向为 `user.phone_hash`；否则按 `openid` 精确或 `nickname LIKE`。
3. **查用户**：读 `user`，条件 `deleted=0` + 上述条件，按 `created_at DESC` 分页。
4. **补统计**：批量查 `diary`、`user_memory` 计数，避免 N+1。
5. **脱敏出参**：手机号中间四位掩码、openid 只展示前 6 位。

> 涉及表：`user`、`diary`、`user_memory`。只读；建议记录查询审计。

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
| status | integer | 是 | 目标状态（0 禁用 / 1 正常） |
| reason | string | 否 | 操作原因（记审计日志） |

**返回数据**：`{ "ok": true }`

**处理逻辑**

1. **取入参**：`id`、`status`、`reason` 来自路径与请求体；校验角色 `operator/super_admin`。
2. **查用户**：读 `user`（`id + deleted=0`）；不存在 → `40004`。
3. **写状态**：更新 `user.status`（0 禁用 / 1 正常）。
4. **强制下线**：禁用时删 Redis `daylive:auth:refresh:{userId}`；鉴权拦截器还需校验 `user.status`，否则 access 在有效期内仍可用。
5. **写审计日志**：写 `admin_audit_log`，`action=update_user_status`、前后值、`reason`、IP。
6. **出参**：返回 `{ ok: true }`。

> 涉及表：`user`、`admin_audit_log`；Redis：`auth:refresh:{userId}`。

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

**处理逻辑**

1. **取入参**：`type ∈ {diary, message, memory}`、`id` 来自查询参数；非法 → `40000`。
2. **读内容**：按类型读 `diary` / `chat_message` / `user_memory`，允许读已软删数据用于审核取证。
3. **关联用户**：读 `user`，昵称、手机号、openid 脱敏。
4. **写审计日志**：必须写 `admin_audit_log`，`action=view_content`、`target_type=type`、`target_id=id`、操作人、IP、UA。
5. **出参**：返回内容详情；接口只读。

> 涉及表：`diary`、`chat_message`、`user_memory`、`user`、`admin_audit_log`。查看行为不可省略审计。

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

**处理逻辑**

1. **取入参**：配置 JSON 来自请求体；校验角色 `super_admin/operator`。
2. **读旧值**：读当前配置存储，作为审计 `before` 快照。
3. **校验**：`minSupportVersion` 为语义化版本、`aiDailyLimit ∈ 1..1000`、`features` 仅允许白名单 key。
4. **写配置**：写配置存储（表或配置中心），版本号 +1。
5. **失效缓存**：删 Redis `daylive:config:app`，下次读取立即生效。
6. **写审计日志**：写 `admin_audit_log`，`action=update_config`、前后快照、`reason`。
7. **出参**：返回 `{ ok: true }`。

> 涉及表：配置存储、`admin_audit_log`；Redis：`config:app`。变更保留版本，支持回滚。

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
| diaryCount | array | 是 | 成功日记生成量（`status=1`，按日聚合） |
| aiCallStats | object | 是 | AI 调用统计（次数/token/成本） |
| kafkaLag | object | 是 | Kafka 各 topic lag |

**处理逻辑**

1. **取条件**：`dateRange` 默认 `7d`；`custom` 时 `startDate/endDate` 必填，跨度 ≤ 180 天。
2. **查 DAU**：按日聚合 `user.last_login_at` 或登录埋点。
3. **查日记量**：读 `diary`，按 `diary_date` 分组计数（`deleted=0`）。
4. **查 AI 统计**：读 `ai_call_log`，按日聚合次数、`prompt_tokens/completion_tokens/total_tokens/cost`。
5. **查 Kafka lag**：Kafka AdminClient 读取各 topic consumer lag。
6. **出参与缓存**：按日期升序返回；结果缓存 5 分钟。

> 涉及表：`user`、`diary`、`ai_call_log`。只读；大数据量走预聚合。

---

### 审计日志查询

| 项 | 值 |
|----|----|
| **Path** | `/admin-api/audit-logs` |
| **Method** | GET |
| **接口描述** | 分页查询 `admin_audit_log`（支持按操作人/action/target_type/target_id/IP/时间范围过滤；超过 180 天标记冷数据，需二次确认） |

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

**处理逻辑**

1. **取条件**：`operator/action/targetType/targetId/ip/startTime/endTime` 来自查询参数；校验角色 `auditor/super_admin`。
2. **校验时间**：默认最近 7 天，最大 180 天；超过 180 天标记冷数据，需二次确认（与留存 ≥ 6 个月一致）。
3. **查日志**：读 `admin_audit_log`，按条件过滤，`created_at DESC` 分页。
4. **脱敏出参**：`before/after_snapshot` 已脱敏；返回 `total + list`。
5. **记录查询**：建议写一条 `action=query_audit_log`，追溯查询行为。

> 涉及表：`admin_audit_log`。只读；日志不软删、不物理删除，留存 ≥ 6 个月。

---

### 审计日志导出

| 项 | 值 |
|----|----|
| **Path** | `/admin-api/audit-logs/export` |
| **Method** | POST |
| **接口描述** | 导出指定条件范围的审计日志为 CSV/Excel（写 `export_task` + 记一条 audit_log `action=data_export`） |

**请求参数（Body - JSON）**：同审计日志查询参数 + `exportType: "csv" / "excel"`

**返回数据**：`{ "taskId": "xxx" }`（导出结果同 1.3 导出结果接口）

**处理逻辑**

1. **取条件**：同审计日志查询 + `exportType ∈ {csv, excel}`；校验角色。
2. **建任务**：写 `export_task`，`task_id=UUID`、`export_type=audit_log_csv/excel`、`status=0`、`payload` 存筛选条件。
3. **异步导出**：分页 1000 条流式读 `admin_audit_log`，写 CSV/Excel，最多 10 万行；数据去向为临时文件 → OSS。
4. **回写任务**：写 `file_url`、`file_size`、`expire_at`、`status=2`；失败 `status=3`。
5. **写审计日志**：写 `admin_audit_log`，`action=data_export`、`target_type=audit_log`、筛选条件、操作人、IP。
6. **出参**：返回 `{ taskId }`；结果查询复用「导出结果」。

> 涉及表：`admin_audit_log`、`export_task`。文件 7 天后清理。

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

**处理逻辑**

1. **Java 组装请求**：`ChatService` 把 `turn_id`、最近 20 条 `messages`、`valid_memory_ids`、`valid_turn_ids` 放入请求体，数据来源为 `chat_message` 与当前用户输入。
2. **Java 发起调用**：`aiWebClient` POST `/internal/ai/chat/stream`，Header `X-Internal-Key`，数据去向为 Python 内网服务。
3. **Python 生成**：校验 API Key → 组装 Prompt（系统提示 + 记忆 + 上下文）→ 调大模型流式输出。
4. **Python 输出帧**：按 `meta → delta* → done|error` 写 SSE，数据来源为大模型增量结果。
5. **Java 转发**：逐帧解析并写入 `SseEmitter`，数据去向为小程序；Java 不解析业务 JSON。
6. **取消**：客户端断开时 Java 调 `/internal/ai/cancel`；Python 从 `Map<turnId, Task>` 取消任务。
7. **落库边界**：Python 不写业务库；token 用量随 `done` 返回，由 Java 写 `chat_message.tokens` 与 `ai_call_log`。

> 读配置：`ai.proxy.*`。超时：连接 5s、响应 120s。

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

**处理逻辑**

1. **Java 组装**：按 `task_type` 准备 `messages`、`valid_memory_ids`、`existing_memories`，数据来源为业务表。
2. **Python 分发**：按 `task_type` 选择 Prompt 模板：`memory_extract` / `summary` / `event_extract`。
3. **Python 输出**：调模型生成结构化 JSON，数据去向为响应体。
4. **Java 校验**：按 `task_type` 反序列化为对应 DTO，校验必填字段与枚举。
5. **失败处理**：schema 不合法重试 1 次；仍失败写 `ai_call_log.status=1`。
6. **落库边界**：本接口不落库，由记忆/摘要/事件的业务 Handler 写表。

> 读配置：`ai.proxy.*`。超时 60s。Python 不直连业务库。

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
  "weather": "晴",
  "events": [
    {
      "event_type": "work",
      "event_name": "产品评审会",
      "event_time": "15:00",
      "location": "公司",
      "people_involved": ["张三"],
      "emotion": "calm",
      "summary": "与产品部评审需求",
      "source_turn_ids": ["t_001"]
    }
  ],
  "token_usage": { "prompt": 1234, "completion": 567 }
}
```

**处理逻辑**

1. **Java 组装**：`diary_id`、`belong_date`、当天有效消息、`valid_memory_ids`。有效消息 = `exclude_from_diary=0`、剔除 `exclude_turn_ids`，且所属 turn 的 `user` 消息 `deleted=0 AND exclude_from_diary=0`；不满足的 turn 连 assistant 消息一起排除。
2. **Python 生成**：聚合时间线 → 召回有效记忆 → 组装 Prompt → 输出 `{title, content, mood, weather, events[], token_usage}`；`events[]` 的结构与事件抽取一致，Python 不返回数据库 ID。
3. **Java 校验**：`content` 非空、`mood` 在枚举内，`word_count` 由 Java 重算。
4. **Java 落库**：`diary_id` 存在则覆盖更新，不存在则插入；写 `diary.status=1`、`generated_at`、`raw_transcript`。
5. **写事件**：先软删该日记旧的 `auto` 事件（`deleted_source=3`，保留 `manual`），再按 `events[]` 逐条 upsert `diary_event`，去重键为 `user_id + event_date + event_type + event_name + event_time`；命中则补全并绑定 `diary_id`，不新增；无事件为空数组。
6. **更新状态**：成功写 `diary.status=1`、`chat_session.status=1`、`async_retry_task.status=2`；失败写 `diary.status=2`、`async_retry_task.status=3` 并退避。
7. **出参**：结构化日记 JSON，数据去向为 Java 回执消费者。

> 读配置：`ai.proxy.*`。涉及表：`diary`、`diary_event`、`chat_session`、`async_retry_task`。幂等键：`diary_id`。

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

**处理逻辑**

1. **Java 传参**：`query`、`user_id`、`valid_memory_ids`、`top_k`（默认 10），数据来源为当前用户消息与 Redis 白名单。
2. **Python 向量召回**：对 `query` 做 embedding，从 DashVector 取 Top20，并按 `valid_memory_ids` 过滤。
3. **Python 关键词召回**：通过内部检索服务/只读副本取 Top20，不直连业务主库。
4. **融合排序**：RRF 或加权分数合并两路结果，截断 TopK。
5. **Java 回写**：收到结果后异步更新 `user_memory.last_recalled_at`、`recall_count+1`，数据去向为 MySQL。
6. **降级**：向量库异常时仅返回关键词召回；白名单为空直接返回空数组。

> 读配置：`ai.proxy.*`、`dashvector.collection`。超时 5s。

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

**处理逻辑**

1. **Java 组批**：读 `user_memory`（`embedding_status IN (0,2)`），按 100 条组装 `[{memory_id, content}]`，数据来源为 MySQL。
2. **Python 向量化**：调 embedding 模型，按 `user_id` 分区写入 DashVector，主键为 `memory_id`。
3. **返回状态**：逐条返回 `{memory_id, embedding_status}`，数据去向为 Java。
4. **Java 回写**：更新 `user_memory.embedding_status`、`embedding_id`、`embedding_model`。
5. **失败重试**：失败条目保持 `2`，由定时任务重扫；重试 3 次后告警。

> 读配置：`ai.proxy.*`、embedding 模型名。涉及表：`user_memory`。幂等：主键覆盖写入。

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

**处理逻辑**

1. **Java 传参**：`turn_id` 来自请求体，数据去向为 Python。
2. **Python 查任务**：从 `Map<turnId, asyncio.Task>` 取任务并取消；数据来源为 Python 内存。
3. **释放资源**：关闭大模型流与连接，停止向 Java 推送。
4. **返回结果**：返回 `{ ok: true }`；任务不存在或已完成也返回成功。
5. **Java 收尾**：关闭 `SseEmitter`，已落库片段保留。

> 超时 3s；Python 无响应时 Java 仍返回成功。幂等。

---

### 事件抽取（`task_type=event_extract`）

> **说明**：事件抽取**不单独开 REST 端点**，复用 `/internal/ai/chat/complete` 并将 `task_type` 置为 `event_extract`。
> 正常链路走 Kafka `ai.event.extract.trigger`（每轮对话后异步）；失败重试、手动补抽时走本接口同步兜底。

| 项 | 值 |
|----|----|
| **Path** | `/internal/ai/chat/complete` |
| **Method** | POST |
| **调用方** | Java EventExtractService |
| **接口描述** | 从对话消息中抽取结构化事件，结果写入 `diary_event` |

**请求参数（Body - JSON）**

| 参数名 | 类型 | 是否必传 | 说明 |
|--------|------|---------|------|
| task_type | string | 是 | 固定 `event_extract` |
| user_id | long | 是 | 用户 ID |
| belong_date | string | 是 | 归属日期 `yyyy-MM-dd`（按 04:00 日切） |
| messages | array | 是 | 待抽取消息 `[{turn_id, role, content}]`，仅取 `user` 角色 |
| existing_events | array | 否 | 当日已有事件，用于去重 `[{event_type, event_name, event_time}]`；`people_involved` 不参与去重，可不传 |

**请求示例**

```json
{
  "task_type": "event_extract",
  "user_id": 10001,
  "belong_date": "2026-11-07",
  "messages": [
    { "turn_id": "t_001", "role": "user", "content": "今天下午三点和产品部开了需求评审会" }
  ],
  "existing_events": []
}
```

**返回数据（`result_json` 结构）**

> 内部契约统一 snake_case；Java 落库后由 C 端接口转为驼峰暴露（见「1.3 日记详情」）。

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| events | array | 是 | 抽取结果，无事件时返回 `[]` |
| ├─ event_type | string | 是 | 事件类型，见「日记事件类型」枚举 |
| ├─ event_name | string | 是 | 事件名称（≤50 字） |
| ├─ event_time | string | 否 | 事件时间 `HH:mm`；无法确定时为 null |
| ├─ location | string | 否 | 地点 |
| ├─ people_involved | array | 否 | 涉及人物（字符串数组，去重，≤10 个，每个 ≤50 字） |
| ├─ emotion | string | 否 | 情感倾向，见「心情 / 情感倾向」枚举 |
| ├─ summary | string | 否 | 事件摘要（≤200 字） |
| ├─ source_turn_ids | array | 是 | 来源 `turn_id` 列表，供删除消息时级联回收 |
| └─ confidence | number | 否 | 置信度 0~1；`< 0.6` 时 Java 侧不入库 |

**返回示例**

```json
{
  "events": [
    {
      "event_type": "work",
      "event_name": "产品部需求评审会",
      "event_time": "15:00",
      "location": "公司",
      "people_involved": ["张三", "李四"],
      "emotion": "calm",
      "summary": "与产品部开会评审新一轮需求",
      "source_turn_ids": ["t_001"],
      "confidence": 0.92
    }
  ]
}
```

**去重与合并规则**

- 去重键：`user_id + belong_date + event_type + event_name + event_time`
- 命中已存在的去重键时**更新**原 `diary_event`（补全 summary / location / people_involved / emotion），不新增行
- `confidence < 0.6` 的结果丢弃，不入库
- 单次最多返回 10 条事件，超出部分截断

**幂等与重试**

- Kafka 消费侧以 `turn_id` 为幂等键，同一 `turn_id` 重复投递只处理一次
- REST 兜底调用按 `user_id + belong_date` 幂等（重复调用不产生重复事件）
- 失败由 Java 写入 `async_retry_task`，按指数退避重试，超过 3 次标记失败并告警

**回执**

- `task_type` = `event_extract`
- `biz_id` = `userId:belongDate`（Python 无法预知 `diary_event.id`；事件 ID 由 Java 落库后生成）

**处理逻辑**

1. **Java 组装**：`messages`（仅 `user` 角色）、`existing_events`（当日已有事件），数据来源为 `chat_message` 与 `diary_event`。
2. **Python 抽取**：按固定 JSON Schema 输出 `events[]`，包含 `event_type/event_name/event_time/location/people_involved/emotion/summary/source_turn_ids/confidence`。
3. **Python 校验**：`event_type` 必须在枚举内；`event_name` ≤ 50 字；`event_time` 必须 `HH:mm`，否则置 null；`people_involved` 去重、≤10 个、每个 ≤50 字；`confidence < 0.6` 丢弃。
4. **Java 去重**：键为 `user_id + belong_date + event_type + event_name + event_time`；命中则更新，不新增。
5. **Java 落库**：写 `diary_event`，`source_turn_id` 取 `source_turn_ids[0]` 作为主来源；完整列表建议新增 JSON 列。
6. **后置影响**：仅当 `diary.status=1`、`diary.diary_date=belongDate`，且触发消息的 `created_at > diary.generated_at` 时，写 `diary.status=3`（日记已过期）；`0/2/3` 不变。写 `daily_summary.recalc_status=1`。
7. **出参/回执**：`task_type=event_extract`，`biz_id=userId:belongDate`；`task_id` 每轮触发时填 `turn_id`（不建 `async_retry_task`），REST 兜底触发时填 `async_retry_task.id`。事件 ID 由 Java 落库后生成，回执不携带。

> 涉及表：`diary_event`、`diary`、`daily_summary`。幂等：Kafka 按 `turn_id`，REST 按 `user_id + belong_date`。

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

**处理逻辑**

1. **定时任务**：每日 **04:10**（04:00 日切完成后，时区 Asia/Shanghai）扫描前一个归属日有消息的用户，数据来源为 `chat_message`。02:00 执行会漏掉 02:00-04:00 的消息。
2. **投递 Kafka**：写 `ai.memory.extract.trigger`，payload 为 `{user_id, belong_date, messages[]}`，数据去向为 Python。
3. **Python 抽取**：生成记忆列表，经 `ai.result.callback` 返回。
4. **Java 消费**：按 `memory_type + content` 去重，写 `user_memory`（`source='auto'`、`source_msg_id`、`embedding_status=0`）。
5. **后续动作**：把新记忆 ID 写入 Redis 白名单，并发 `ai.memory.embedding.trigger`。
6. **幂等**：`biz_id=userId:belongDate`，同日期重复投递只处理一次。

> 涉及表：`chat_message`、`user_memory`、`async_retry_task`；Redis：`user:valid_memories:{userId}`。

---

### 每日摘要生成触发

| 项 | 值 |
|----|----|
| **Topic** | `ai.daily.summary.trigger` |
| **生产方** | Java（每日定时） |
| **消费方** | Python |
| **Payload** | `{user_id, belong_date, messages[{turn_id, role, content}]}` |

**处理逻辑**

1. **定时任务**：按用户/日期投递，payload 含当天有效消息，数据来源为 `chat_message`。
2. **Python 生成**：输出 `{summary_content, key_events, mood_overall}`，经回执返回。
3. **Java 消费**：按 `(user_id, summary_date)` upsert `daily_summary`，写 `recalc_status=0`。
4. **重算触发**：消息删除/排除时 `recalc_status=1`；每日 04:10 的摘要任务扫描 `recalc_status=1` 的日期并重算覆盖，手动 `regenerate` 前也会先重算。
5. **幂等**：唯一键 `uk_user_date`。

> 涉及表：`daily_summary`、`chat_message`。摘要作为日记生成的参考上下文。

---

### 事件提取触发（每轮对话后）

| 项 | 值 |
|----|----|
| **Topic** | `ai.event.extract.trigger` |
| **生产方** | Java（每轮对话后） |
| **消费方** | Python |
| **Payload** | `{user_id, belong_date, messages[{turn_id, role, content}]}` |

**处理逻辑**

1. **触发**：SSE `done` 后，Java 事务提交后投递，payload 为 `{user_id, belong_date, messages[]}`，数据来源为 `chat_message`。
2. **Python 抽取**：只处理本轮 `turn_id` 的 `user` 消息，输出 `events[]`。
3. **Java 消费**：过滤低置信度，按去重键 upsert `diary_event`，数据去向为 MySQL。
4. **后置影响**：仅当 `diary.status=1`、`diary.diary_date=belongDate`，且触发消息 `created_at > diary.generated_at` 时，写 `diary.status=3`；`0/2/3` 不变。写 `daily_summary.recalc_status=1`。
5. **幂等**：同一 `turn_id` 只处理一次（Redis `SETNX` 或 `source_turn_id` 查重）。

> 涉及表：`diary_event`、`diary`、`daily_summary`。单轮最多 10 条。

---

### 批量 Embedding 触发

| 项 | 值 |
|----|----|
| **Topic** | `ai.memory.embedding.trigger` |
| **生产方** | Java |
| **消费方** | Python |
| **Payload** | `[{memory_id, content}]` |

**处理逻辑**

1. **Java 汇总**：读 `user_memory`（`embedding_status IN (0,2)`），按 100 条分批，数据来源为 MySQL。
2. **投递 Kafka**：写 `ai.memory.embedding.trigger`，payload 为 `[{memory_id, content}]`，数据去向为 Python。
3. **Python 写入**：写 DashVector，按 `user_id` 分区，主键 `memory_id`。
4. **Java 回写**：按回执更新 `embedding_status`、`embedding_id`。
5. **重试**：失败 3 次后保持 `2` 并告警。

> 涉及表：`user_memory`。幂等：主键覆盖。

---

### 日记生成触发

| 项 | 值 |
|----|----|
| **Topic** | `ai.diary.generate.trigger` |
| **生产方** | Java |
| **消费方** | Python |
| **Payload** | `{diary_id, user_id, belong_date, messages[{turn_id, role, content, exclude_from_diary}]}` |

**处理逻辑**

1. **触发源**：用户手动生成、定时自动生成、重新生成。
2. **投递 Kafka**：payload 为 `{diary_id, user_id, belong_date, messages[]}`，消息已过滤 `exclude_from_diary` 与 `exclude_turn_ids`。
3. **Python 生成**：输出结构化日记，经 `ai.result.callback` 返回。
4. **Java 消费**：校验 `task_id` → 写 `diary`（存在覆盖，不存在插入）→ 写 `diary_event` → 写 `chat_session.status=1` → 任务 `status=2`。
5. **幂等**：`task_id` 已成功则跳过；同一 `diary_id` 覆盖不新增。

> 涉及表：`diary`、`diary_event`、`chat_session`、`async_retry_task`。

---

### 向量删除触发

| 项 | 值 |
|----|----|
| **Topic** | `ai.memory.embedding.delete.trigger` |
| **生产方** | Java |
| **消费方** | Python |
| **Payload** | `[{memory_id, user_id}]` |

**处理逻辑**

1. **触发源**：删除记忆、删除消息级联、注销账号。
2. **投递 Kafka**：payload 为 `[{memory_id, user_id}]`，数据去向为 Python。
3. **Python 删除**：按 `user_id` 分区删除 DashVector 中对应主键。
4. **Java 回执**：`task_type=embedding_delete`，标记状态或记日志。
5. **幂等**：向量不存在也返回成功；失败重试 3 次。

> 涉及表：`user_memory`；向量库：DashVector。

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
  "biz_id": "diary.id / memory.id / userId:belongDate / null",
  "user_id": "xxx",
  "result_json": { ... },          // 成功时的结构化结果
  "error": null,                    // 失败时的错误信息
  "timeout": false,                 // 是否超时
  "token_usage": { "prompt": 123, "completion": 45 }
}
```

> **回执是唯一回传通道**：Python 不直接写 MySQL，所有 AI 结果经此 Topic 回传 Java，Java 校验后落库。
> Python 侧错误处理：AI 调用失败 → 回执带 `error` 字段；超时 → 回执带 `timeout=true`；都不会阻塞，回执必须 5s 内发出。

**`task_type` → `biz_id` 取值对照**

| task_type | biz_id 取值 |
|-----------|------------|
| diary_generate | `diary.id` |
| memory_extract | `memory.id`（批量时为首条） |
| summary | `diary.id` |
| event_extract | `userId:belongDate`（事件 ID 由 Java 落库后生成，Python 不可知） |
| embedding / embedding_delete | null（结果按 `memory_id` 数组回传） |

> `event_extract` 每轮触发不建 `async_retry_task`，`task_id` 用 `turn_id`；其余 `task_type` 的 `task_id` 用任务表主键。

**处理逻辑**

1. **Python 投递**：任务完成后 5s 内写 `ai.result.callback`，字段含 `task_type/task_id/biz_id/user_id/result_json/error/timeout/token_usage`。
2. **Java 校验**：消费入口校验 `task_type` 合法、`task_id` 存在、`biz_id` 归属一致。
3. **幂等检查**：读 `async_retry_task.status`，已为 `2` 直接跳过。
4. **分发 Handler**：按 `task_type` 分发：
   - `diary_generate` → DiaryHandler
   - `memory_extract` → MemoryHandler
   - `summary` → SummaryHandler
   - `event_extract` → EventHandler
   - `embedding` / `embedding_delete` → EmbeddingHandler
5. **事务落库**：Handler 在同一事务内写业务表 + 更新 `async_retry_task`；成功 `status=2`，失败 `status=3` + `error_msg`。
6. **超时处理**：`timeout=true` 按失败处理，进入退避重试。
7. **出参**：无（Kafka 消费），结果数据去向为各业务表。

> 涉及表：`async_retry_task` 及各业务表。消费必须幂等，`result_json` 必须做 schema 校验。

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

# 五、详细设计（数据流 × 状态机）

> 前面的章节回答「**怎么调**」（Path / 入参 / 出参），本章回答「**数据怎么流动**」：
> 谁调用、入参从哪来、出参给谁用、改了哪些数据、失败怎么办。
> 写代码前先在本章找到对应链路；找不到，说明需求还没想清楚，不要直接打开 IDE。

---

## 5.1 全局数据流

```
┌──────────────┐
│ 微信小程序    │
└──────┬───────┘
       │ HTTPS + JWT（Authorization: Bearer <token>）
       ▼
┌──────────────────────────────────────────────────────────────┐
│ Java 服务（Spring MVC）                                       │
│                                                              │
│  Controller ──► Service ──► Mapper ──► MySQL                  │
│                   │                                          │
│                   ├──► Redis（上下文 / 黑名单 / 幂等 / 限流）    │
│                   ├──► OSS（媒体 / 分享卡片）                   │
│                   ├──► 微信 API（code2session / msgSecCheck）   │
│                   ├──► Python AI（同步 REST）                  │
│                   └──► Kafka（异步触发）                       │
└──────────────────────────────────────────────────────────────┘
       ▲                                   │
       │ ai.result.callback（统一回执）      │ ai.*.trigger
       │                                   ▼
┌──────────────────────────────────────────────────────────────┐
│ Python AI 服务                                                │
│  LangChain / 大模型 / ASR / DashVector                        │
└──────────────────────────────────────────────────────────────┘
```

**分层职责（写代码时的落点）**

| 层 | 只做 | 不做 |
|----|------|------|
| Controller | 收参、校验、调 Service、包装 `Result` / `SseEmitter` | 业务判断、直接查库 |
| Service | 业务规则、事务边界、状态流转、组装调用 | 拼 SQL、处理 HTTP 细节 |
| Mapper | 单表 CRUD、条件查询 | 跨表业务编排 |
| Integration | 封装微信 / OSS / Python / Kafka 的协议细节 | 业务规则 |
| Scheduler | 定时扫描、补偿、重试 | 同步请求链路里的逻辑 |

**两条调用链的区别**

| 链路 | 场景 | 特点 |
|------|------|------|
| 同步 | 登录、列表、详情、编辑、SSE 建流 | 有明确返回值；错误立刻返回错误码 |
| 异步 | 日记生成、记忆提取、事件抽取、摘要、Embedding | 立即返回 `taskId`；结果走 Kafka 回执，状态落 `async_retry_task` |

---

## 5.2 数据所有权（谁写、谁读、怎么删）

| 数据对象 | 唯一键 | 写入方 | 读取方 | 删除方式 |
|---------|--------|--------|--------|---------|
| `user` | `openid` | 登录、用户资料接口 | 全局 | 注销软删 |
| `chat_session`（当天时间线） | `(user_id, diary_date, deleted)` | 首条消息、日切任务 | 时间线接口 | 软删 |
| `chat_message` | `(user_id, msg_id)` | SSE 发送、ASR 回调 | 消息列表/详情、日记聚合 | `deleted` 时间戳 + `content=NULL` |
| `diary` | `(user_id, diary_date, deleted)` | 日记生成回执、编辑接口 | 列表/详情/统计 | 软删到回收站，可物理删 |
| `diary_event` | 无（按 `diary_id` + `source_turn_id` 关联） | 事件抽取回执、日记编辑 | 日记详情 | 随消息/日记软删；`deleted_source` 标记 1 日记 / 2 消息 / 3 重生成 |
| `user_memory` | 无（`embedding_id` 对应向量库主键） | 记忆提取回执、手动增改 | 记忆列表、召回白名单 | 软删 + 异步删向量 |
| `daily_summary` | `(user_id, summary_date)` | 摘要回执 | 日记生成时参考 | 无软删，`recalc_status` 标记重算 |
| `async_retry_task` | `id` | 所有异步触发点 | 状态查询、补偿任务 | 归档/不删 |
| `ai_call_log` | `id` | AI 调用封装层 | 统计、成本分析 | 不删 |
| `subscribe_record` | `(user_id, template_id)` | 订阅授权、推送 | 订阅状态接口 | 不删 |
| `export_task` | `task_id` | 导出接口 | 导出结果轮询 | 过期清理 |

**Redis Key（完整 key 均带 `daylive:` 前缀）**

| Key | 值 | TTL | 写入方 | 读取方 |
|-----|----|-----|--------|--------|
| `daylive:auth:refresh:{userId}` | 当前有效 refreshToken | 7d | 登录 / 刷新 | 刷新、登出 |
| `daylive:auth:blacklist:{token}` | `1` | Token 剩余有效期 | 登出 | 鉴权拦截器 |
| `daylive:chat:context:{userId}` | 最近 20 轮消息 JSON | 至次日 04:00 | SSE 发送完成后 | SSE 发送前 |
| `daylive:chat:msgid:{msgId}` | 已生成的助手消息 ID | 24h | SSE 完成 | SSE 重发幂等 |
| `daylive:user:valid_memories:{userId}` | 有效记忆 ID Set | 长期（定期刷新） | 记忆增删后 | 召回、Python 只读 |
| `daylive:wechat:access_token` | 微信接口凭证 | 提前 5min 过期 | 微信客户端 | 微信客户端 |
| `daylive:lock:task:{taskName}` | 实例 ID | 锁超时 | 定时任务 | 定时任务 |
| `daylive:rate_limit:{rule}:{userId/IP}` | 计数器 | 窗口期 | 拦截器 | 拦截器 |
| `daylive:async:task:{taskId}` | 任务状态快照 | 24h | 回执消费 | 状态查询加速 |
| `daylive:config:app` | 配置 JSON | 60s | 配置下发 | 配置下发 |

> 原则：**Redis 只做缓存和短态，权威数据永远在 MySQL**。Redis 丢失后可重建，不能有"只存在 Redis 里"的业务数据。

---

## 5.3 核心接口五问矩阵

> 拿到任意接口，先填满这五列，再写代码。

| 接口 | ① 谁调用 | ② 入参从哪来 | ③ 出参给谁用 | ④ 改哪些数据 | ⑤ 失败 / 幂等 |
|------|---------|-------------|-------------|-------------|--------------|
| `POST /api/auth/login-by-code` | 小程序登录页 | `wx.login()` 的 code | 本地存储 token + 跳首页 | `user`（可能新建）、`user.last_login_at`、Redis refresh | 微信失败→50010；同 openid 幂等 |
| `POST /api/auth/refresh` | 请求拦截器（40002 时） | 本地 refreshToken | 替换本地 token | Redis refresh（轮换） | refresh 失效→40001；旧 refresh 立即作废 |
| `POST /api/auth/logout` | 设置页 | 无 Body；Header 的 access_token | 清本地 token | Redis 黑名单 + 删 refresh | 幂等，token 已失效也返回成功 |
| `POST /api/chat/send` | 聊天页发送按钮 | 输入框 / ASR / OSS URL；`msgId`、`turnId` 客户端生成 | SSE 逐字渲染到气泡 | `chat_message`（user + assistant 占位）、Redis 上下文/幂等、Kafka 事件抽取 trigger | 客户端 `msgId` 幂等；审核失败 40010 不建流 |
| `DELETE /api/chat/messages/{msgId}` | 消息长按删除 | 列表项 `msgId` | `needRegenerateDiary` 决定是否提示重生成 | 消息清空+软删、`diary_event` 软删、`user_memory` 软删、`daily_summary.recalc_status=1`、`diary.status 1→3`（仅已成功且消息进入日记时） | 重复删除返回成功；不存在/非本人→40041 |
| `POST /api/chat/messages/{msgId}/exclude-from-diary` | 消息菜单 | 列表项 `msgId` | `diaryStatus` 刷新日记入口状态 | `exclude_from_diary=1`、`diary.status 1→3`（仅已成功时） | 幂等；已排除再调用不变 |
| `POST /api/diaries/generate` | 首页 / 自动生成任务 | `diaryDate`（默认昨天） | `taskId` 轮询进度 | `diary`（无则 INSERT status=0；0/2/3 则 UPDATE 0）、`async_retry_task`、Kafka trigger | 已有 `status=1` → 40043；生成中不重复建任务 |
| `GET /api/diaries/{id}` | 日记详情页 | 列表项 `id` | 渲染正文 + 事件列表 | 只读 | 不存在/非本人→40042 |
| `PUT /api/diaries/{id}` | 编辑页保存 | 表单 + 事件编辑 | 返回 ok 后刷新详情 | `diary`（`version` 乐观锁）、`diary_event` 增删改 | 版本冲突→40000；先查 `user_id` |
| `DELETE /api/memories/{id}` | 记忆管理页 | 列表项 `id` | 列表移除该项 | `user_memory` 软删、Kafka 删向量、Redis 白名单移除 | 幂等；向量删除失败由补偿任务重试 |
| `POST /api/share/diary/{diaryId}/card` | 分享按钮 | 详情页 `id` | 卡片图 URL 给 `shareImageUrl` | OSS 卡片文件（可缓存） | 生成失败→40052；同日记可复用 |
| `POST /api/wechat/callback` | 微信服务器 | XML / 加密事件 | 返回 200 给微信 | `async_retry_task`、审核状态、订阅额度 | 5s 内必须 200；按 MsgId/EventKey 去重 |

---

## 5.4 关键链路时序

### 5.4.1 发送消息（SSE 全链路）

```
小程序            Java ChatController        Java ChatService         Redis          Python AI        MySQL
  │ POST /api/chat/send │                          │                     │                │               │
  ├────────────────────►│ 1 鉴权 / 限流 / 版本校验   │                     │                │               │
  │                     ├─────────────────────────►│                     │                │               │
  │                     │                          │ 2 查 msgId 幂等      │                │               │
  │                     │                          ├────────────────────►│                │               │
  │                     │                          │ 3 读上下文(MySQL)    │                │               │
  │                     │                          ├────────────────────────────────────────────────────►│
  │                     │                          │ 4 落 user 消息       │                │               │
  │                     │                          ├────────────────────────────────────────────────────►│
  │                     │                          │ 5 插占位+建 SSE+调AI │                │               │
  │                     │                          ├────────────────────────────────────►│               │
  │◄──── event: meta ───┤                          │◄────────────────────────────────────┤               │
  │◄──── event: delta ──┤                          │◄────── 逐段 content ─────────────────┤               │
  │                     │                          │ 6 更新占位为完成      │                │               │
  │                     │                          ├────────────────────────────────────────────────────►│
  │                     │                          │ 7 写上下文 + 幂等标记  │                │               │
  │                     │                          ├────────────────────►│                │               │
  │                     │                          │ 8 发 Kafka（事件抽取）│                │               │
  │                     │                          ├──────────────► Kafka │                │               │
  │◄──── event: done ───┤                          │ 9 关闭 emitter       │                │               │
```

**注意点**

- 第 3 步先读上下文（此时当前消息尚未落库，天然不含当前 `msgId`），第 4 步再落 user 消息并建流：即使 AI 失败，用户输入也不丢，可与助手消息按 `turn_id` 配对。上下文以 `chat_message`（MySQL）为准，Redis `chat:context` 仅作可选缓存；当前实现直接查库。
- 第 5 步先插入 assistant 占位（`content=NULL`、`generate_status=0`），再建 SSE 并调用 AI。占位是断线恢复和 `meta.msgId` 的前提；**必须配合超时扫描**（`generate_status=0` 且创建超过 10 分钟 → 置 2），否则会留下「永远生成中」的脏数据。
- 第 8 步必须 `afterCommit` 发 Kafka，避免消息先到、事务未提交。
- 断流重发：客户端带同一 `msgId`，服务端命中幂等标记直接返回已生成的助手消息；若占位仍在生成中，返回 `generateStatus=0`，前端继续轮询。

### 5.4.2 日记生成（异步）

```
小程序               Java DiaryController        async_retry_task          Kafka           Python AI          MySQL
  │ POST /diaries/generate │                          │                     │                │               │
  ├───────────────────────►│ 1 校验归属/日期            │                     │                │               │
  │                        │ 2 校验/置 diary(status=0)│                     │                │               │
  │                        ├──────────────────────────────────────────────────────────────────────────────►│
  │                        │ 3 建任务(status=0)         │                     │                │               │
  │                        ├─────────────────────────►│                     │                │               │
  │                        │ 4 发 trigger              │                     │                │               │
  │                        ├──────────────────────────┼────────────────────►│                │               │
  │◄──── { taskId } ───────┤                          │                     │                │               │
  │                        │                          │                     ├───────────────►│               │
  │                        │                          │                     │                │ 5 生成 + 落库 │
  │                        │                          │◄──── ai.result.callback ─────────────┤               │
  │                        │ 6 校验 + 写 diary(status=1) │                     │                │               │
  │                        ├─────────────────────────┼───────────────────────────────────────────────────►│
  │                        │ 7 upsert diary_event      │                     │                │               │
  │                        ├─────────────────────────┼───────────────────────────────────────────────────►│
  │                        │ 8 task status=2           │                     │                │               │
  │                        ├─────────────────────────►│                     │                │               │
  │                        │ 9 失败分支: diary.status=2│                     │                │               │
  │                        │    task status=3          │                     │                │               │
  │                        ├─────────────────────────►│                     │                │               │
  │ GET /generate/{taskId} │                          │                     │                │               │
  ├───────────────────────►│ 轮询 task 状态             │                     │                │               │
```

**为什么要 `async_retry_task` 而不是只靠 Kafka**

Kafka 只能保证"投递"，不能保证"业务成功"。任务表才是状态权威：超时扫描、重试、人工补偿、前端轮询都读它。

### 5.4.3 删除消息的级联回收

```
DELETE /api/chat/messages/{msgId}
  │
  ├─ 1 校验 msg.user_id == 当前 userId（否则 40041，不区分不存在/非本人）
  ├─ 2 chat_message: content = NULL, deleted = now
  ├─ 3 diary_event: 按 source_turn_id 软删（该轮抽出的事件失效）
  ├─ 4 user_memory: 按 source_msg_id 软删 + 发 embedding.delete.trigger
  ├─ 5 daily_summary: recalc_status = 1（待重算）
  ├─ 6 diary: 若 status=1 且消息会进入日记 → status = 3；0/2/3 不变
  └─ 7 返回 needRegenerateDiary = (diary 存在且 status == 1 且消息未被排除)
```

**边界**

- 只删用户消息时，**不级联删除**同 `turn_id` 的助手消息；但日记聚合按「turn 有效」过滤：该 turn 的 `user` 消息必须 `deleted=0 AND exclude_from_diary=0`，否则该 turn 的所有消息（含 assistant）都不进入日记。
- 删除是软删，`deleted` 存时间戳而非 1，便于回收站按时间排序。

---

## 5.5 状态机

### 5.5.1 日记状态 `diary.status`

```
              ┌──────────────┐
              │   0 生成中    │
              └──┬────────┬──┘
           成功   │        │  失败
                  ▼        ▼
            ┌────────┐  ┌────────┐
            │ 1 成功 │  │ 2 失败 │
            └──┬─────┘  └──┬─────┘
     删除/排除 │            │ 重试
               ▼            └──────► 0 生成中
            ┌──────────┐
            │ 3 需重算 │──重新生成──► 0 生成中
            └──────────┘

  1 成功 ──重新生成──► 0 生成中
  2 失败 ──重新生成──► 0 生成中
```

| 迁移 | 触发点 | 写入方 |
|------|--------|--------|
| 0 → 1 | 日记生成回执成功 | 回执消费者 |
| 0 → 2 | 回执 `error` / `timeout=true` / 超时扫描 | 回执消费者、补偿任务 |
| 1 → 3 | **仅**删除消息、标记不进日记（且消息会进入日记） | ChatService |
| 1 → 0 | `regenerate` 接口 | DiaryService |
| 2 → 0 | 重试 / 手动重新生成 | DiaryService |
| 3 → 0 | `regenerate` 接口 | DiaryService |

> `PUT /api/diaries/{id}` 编辑正文或事件**不改变** `diary.status`；用户编辑视为最终态，只有显式调用 `regenerate` 才会覆盖。

> 不要混淆两个 status：
> - `chat_session.status`：`0 记录中 / 1 已生成日记`（时间线层面）
> - `diary.status`：`0/1/2/3`（日记生成层面）

### 5.5.2 异步任务 `async_retry_task.status`

```
0 待处理 ──抢占(locked_by)──► 1 处理中 ──回执成功──► 2 成功
    ▲                            │
    │                            │ 回执失败 / 超时
    │      next_retry_at 到期     ▼
    └──────────────────────── 3 失败（retry_count < max_retry）
                                 │ retry_count >= max_retry
                                 ▼
                              终态失败（告警）
```

| 字段 | 作用 |
|------|------|
| `status` | 0 待处理 / 1 处理中 / 2 成功 / 3 失败 |
| `retry_count` / `max_retry` | 重试计数，默认最多 3 次 |
| `next_retry_at` | 指数退避的下次执行时间 |
| `locked_by` / `lock_until` | 多实例抢占，防止重复消费 |
| `version` | 乐观锁，更新状态时带上 |

### 5.5.3 消息生成状态 `chat_message.generate_status`

| 值 | 含义 | 写入时机 |
|----|------|---------|
| 0 | 生成中 | SSE 建立后立即插入 assistant 占位 |
| 1 | 完成 | 收到 `done`，更新 `content/tokens` 后置 1 |
| 2 | 失败 | 收到 `error`、AI 异常、超时扫描 |
| 3 | 已取消 | 用户调用 `/api/chat/cancel` 或客户端断开 |

> 展示层 `ChatMessageVO.generateStatus` 直接读该列，不再推导。
> 当前实现缺口：`chat_message` 尚无 `generate_status` 列，`ChatMessageVO.generateStatus` 恒为 1；需通过 V2 迁移补列，并实现「占位 → 完成/失败/取消」与超时扫描。

### 5.5.4 审核状态 `chat_message.audit_status`

```
0 未审核 ──提交 msgSecCheck──► 1 审核中 ──回调──► 2 通过
                                    │
                                    └──回调──► 3 驳回（返回 40010）
```

---

## 5.6 级联规则矩阵

| 操作 | `chat_message` | `diary` | `diary_event` | `user_memory` | `daily_summary` | DashVector | Redis |
|------|---------------|---------|---------------|---------------|-----------------|------------|-------|
| 删除消息 | `content=NULL`、`deleted=now` | `status 1→3` | 按 `source_turn_id` 软删，`deleted_source=2` | 按 `source_msg_id` 软删 | `recalc_status=1` | 删对应向量 | 上下文需重建 |
| 不进日记 | `exclude_from_diary=1` | `status 1→3` | 重算后剔除 | 重算后剔除 | `recalc_status=1` | 不删（记忆独立） | 不变 |
| 取消不进日记 | `exclude_from_diary=0` | `status 1→3` | 重算后恢复 | 重算后恢复 | `recalc_status=1` | 不删 | 不变 |
| 删除日记 | 不变 | 软删 | 级联软删，`deleted_source=1` | 不删 | 不变 | 不删 | 列表缓存失效 |
| 恢复日记 | 不变 | `deleted=0` | 仅恢复 `deleted_source=1` | 不删 | 不变 | 不删 | 列表缓存失效 |
| 永久删除日记 | 不变 | 物理删 | 物理删 | 不删 | 不变 | 不删 | 不变 |
| 删除记忆 | 不变 | 不变 | 不变 | 软删 | 不变 | 异步删 | 白名单移除 |
| 登出 | 不变 | 不变 | 不变 | 不变 | 不变 | 不变 | 黑名单 + 删 refresh |

> **设计决策（删除 vs 排除）**：
> - **删除消息**：源内容已不存在，按 `source_msg_id` 软删其抽出的记忆，并异步删向量。
> - **不进日记**：只影响下次聚合，**不删除已有记忆**；记忆是用户可见、可编辑的长期资产。
> - **编辑日记**：只替换 `manual` 事件，AI 事件保留；不改变 `diary.status`。

---

## 5.7 事务与一致性

| 场景 | 做法 | 原因 |
|------|------|------|
| 多表同步写（删除消息、编辑日记） | 本地 `@Transactional` | 消息、事件、摘要标记必须同生共死 |
| 写库后发 Kafka | `@TransactionalEventListener(AFTER_COMMIT)` | 防止消息先到、事务回滚后产生"幽灵任务" |
| 回执消费 | 先查 `async_retry_task.status`，已 `2` 直接跳过 | 至少一次投递，消费必须幂等 |
| 消息发送 | `msg_id` 唯一键 + Redis 幂等标记 | 断流重发不产生重复消息 |
| 日记生成 | `(user_id, diary_date, deleted)` 唯一键 | 一天一篇，并发下靠数据库兜底 |
| 记忆向量 | MySQL 为权威，`embedding_status` 记录同步状态 | 向量库不可用时业务不阻塞，最终一致 |
| 日记编辑 | `version` 乐观锁 | 防止两个页面覆盖 |
| 任务抢占 | `locked_by` + `lock_until` + `version` | 多实例不重复执行 |

**统一原则**

1. 先落库，后发消息。
2. 跨服务不追求强一致，用任务表 + 回执 + 补偿达到最终一致。
3. 所有状态更新带条件（`WHERE status = 期望值`），不做无条件覆盖。

---

## 5.8 失败与补偿矩阵

| 失败点 | 表现 | 立即处理 | 兜底 / 补偿 |
|--------|------|---------|------------|
| SSE 断流 | 小程序收不到 `done` | 客户端用同一 `msgId` 重发 | 占位行已存在，轮询消息详情按 `generateStatus` 取结果或终止 |
| AI 超时 | 50002 / `event: error` | 结束流，助手消息标记失败 | 用户重发；日记可手动重生成 |
| AI 返回空 | `done` 但 content 空 | 记 `ai_call_log` 失败 | 重试一次，仍空则提示 |
| Kafka 回执丢失 | 任务长期 `1 处理中` | 超时扫描重置为 `0` | 重新投递，最多 3 次后告警 |
| 微信回调超时 | 微信重试推送 | 立即 200，逻辑落 `async_retry_task` | 按 MsgId 去重后异步处理 |
| msgSecCheck 驳回 | 40010 | 不落库、不建流 | 前端提示修改 |
| OSS 签名失败 | 40052 | 返回错误，客户端重试 | 检查 AK/SK 与 bucket 配置 |
| Embedding 失败 | `embedding_status=2` | 不影响主流程 | 定时批量重扫；召回退化为关键词 |
| 配额耗尽 | 40020 | 拒绝新请求 | 引导订阅 / 次日重置 |
| 数据库唯一键冲突 | 50020 | 捕获后转幂等成功 | 查询已存在记录返回 |

---

## 5.9 新功能落地顺序（本项目版）

> 先跑通一条最细的线，再加宽。不要写完所有逻辑才第一次运行。

1. **写验收标准**：成功一条、失败一条（输入 → 期望输出）。
2. **画时序**：谁调用 → 读哪些表 → 写哪些表 → 发什么消息 → 谁消费。
3. **定数据模型**：新增表/字段/状态，写 `V2__xxx.sql` 迁移，先想清楚唯一键和索引。
4. **接口先行 + Mock**：Controller + DTO/VO 先返回假数据，让前端能联调。
5. **自底向上填实现**：Mapper → Service → Controller，每层可单独验证。
6. **补边界**：空值、重复提交（幂等键）、越权（`user_id`）、并发（乐观锁）、超时。
7. **补一个集成测试**：`@SpringBootTest` + 真实 Redis/MySQL，覆盖主链路。

**判断一段业务代码能不能删**：先归类为「业务规则 / 框架约定 / 历史债务」，再问"删了会怎样"。业务规则删了会出错，框架约定是模板，历史债务要找到引入它的提交和 issue 再决定。

---

## 5.10 不变量（任何时候都不能破坏）

1. 所有业务查询必须带 `user_id`，写操作必须先校验归属。
2. 归属日期按 **04:00 日切**计算，`belong_date` 落库后不再改。
3. 一个用户一天最多一篇有效日记（唯一键兜底）。
4. 软删统一用 `deleted`：`0` 未删，`>0` 为删除时间戳。
5. 删除消息只清 `content`，不物理删行（保留轮次关联与审计）。
6. `exclude_from_diary` 只影响 AI 聚合，不影响消息展示。
7. AI 生成内容必须带 AIGC 标识（`aigc_marked`）。
8. 状态迁移必须带前置条件，不允许无条件覆盖。
9. Redis 不是权威存储，丢失后可重建。
10. 双 Token：access 2h、refresh 7d；登出 = 拉黑 access + 删 refresh 白名单。

---

## 5.11 当前实现缺口（截至 2026-11-16）

| 缺口 | 影响 | 优先级 |
|------|------|--------|
| `AuthController` 无 `/logout`，`AuthServiceImpl.logout()` 未完成 | 无法登出 | P0 |
| 鉴权拦截器未实现，黑名单无人校验 | 登出后旧 token 仍可用 | P0 |
| `AiProxyServiceImpl.chatStream` 为空 | 核心对话链路不可用 | P0 |
| 删除消息仅做软删与计数，未级联 `diary_event/user_memory/daily_summary`，也未按条件置 `diary.status=3` | 删除后日记/记忆仍包含已删内容 | P0 |
| Kafka 回执消费端整体未实现（`ai.result.callback`） | 日记/事件/记忆/摘要均无法落库 | P0 |
| 无定时任务（04:10 日切后任务、日记自动生成、超时补偿、摘要重算） | 异步链路缺少驱动与兜底 | P1 |
| `WebFluxConfig` 为空壳且命名与 MVC 栈不符 | 拦截器/CORS 未注册 | P1 |
| `chat_message` 缺 `generate_status`；`diary_event` 缺 `deleted_source`、`source_turn_ids`；`generateStatus` 恒为 1 | 流式状态、断线恢复、恢复口径、多来源事件无法落地 | P0 |
| `generateDiary` 未先落 `diary(status=0)`；失败未置 `diary.status=2`；`regenerate` 未实现 `1/2/3 → 0` | 异步回执无行可更新 / 失败后前端永久显示生成中 / 重生成口径不一致 | P0 |

---

## 5.12 关键链路数据流图（前端 → 后端 → 文件/表）

> 图中每条箭头都标注了「带什么数据、去哪里」。颜色约定：

| 颜色 | 含义 |
|------|------|
| 蓝色 | 前端 / 小程序 |
| 绿色 | Controller（协议层） |
| 橙色 | Service / 工具类（业务层） |
| 紫色 | MySQL 表 |
| 红色 | Redis |
| 青色 | Python AI 服务 |
| 深青 | Kafka |
| 灰色 | OSS |

**文件落点速查**

| 链路 | 前端入口（daylive-uni） | Controller（daylive-spring） | Service | 数据落点 |
|------|------------------------|------------------------------|---------|---------|
| 微信登录 | `src/pages/login/index.vue` → `src/api/auth.js` | `com.aidiary.modules.auth.controller.AuthController` | `AuthServiceImpl` | `user`、Redis `auth:refresh` |
| 发送消息 | `src/pages/chat/index.vue` → `src/api/chat.js` | `com.aidiary.chat.controller.ChatController` | `ChatServiceImpl` + `AiProxyServiceImpl` | `chat_message`、`chat_session`、Redis、Kafka |
| 日记生成 | `src/pages/diary/index.vue` → `src/api/diary.js` | `com.aidiary.diary.controller.DiaryController` | `DiaryServiceImpl` + `DiaryGenerateExecutor` | `diary`、`diary_event`、`async_retry_task` |
| 删除消息 | `src/components/chat/ChatMessage.vue` → `src/api/chat.js` | `ChatController` | `ChatServiceImpl` | `chat_message`、`diary_event`、`user_memory`、`daily_summary`、`diary` |
| 事件抽取 | 无（后端异步） | — | 回执消费者 `EventHandler` | `diary_event`、`diary`、`daily_summary` |
| 媒体上传 | `src/components/chat/ChatInput.vue` → `src/api/media.js` | `MediaController`（待建） | `MediaService`（待建） | OSS、`chat_message.media_url` |

### 5.12.1 微信登录

```mermaid
flowchart LR
  FE["daylive-uni<br/>src/pages/login/index.vue → src/api/auth.js<br/>wx.login() → code"]:::fe
  C["AuthController.java<br/>POST /api/auth/login-by-code"]:::ctrl
  S["AuthServiceImpl.java<br/>loginByCode"]:::svc
  W["WechatService.java<br/>code2Session"]:::svc
  U["UserMapper.java<br/>selectByOpenid / insert"]:::svc
  DB[("user 表")]:::db
  R[("Redis<br/>auth:refresh:{userId}")]:::cache

  FE -->|"code"| C
  C -->|"LoginByCodeDTO"| S
  S -->|"code"| W
  W -->|"openid + session_key"| S
  S -->|"openid"| U
  U -->|"user 行（不存在则 INSERT）"| DB
  S -->|"userId + refreshToken + TTL 7d"| R
  S -->|"token / refreshToken / expiresIn / user"| FE

  classDef fe fill:#E3F2FD,stroke:#1565C0,stroke-width:2px,color:#0D47A1
  classDef ctrl fill:#E8F5E9,stroke:#2E7D32,stroke-width:2px,color:#1B5E20
  classDef svc fill:#FFF3E0,stroke:#EF6C00,stroke-width:2px,color:#E65100
  classDef db fill:#F3E5F5,stroke:#6A1B9A,stroke-width:2px,color:#4A148C
  classDef cache fill:#FFEBEE,stroke:#C62828,stroke-width:2px,color:#B71C1C
```

### 5.12.2 发送消息（SSE 全链路）

```mermaid
flowchart LR
  FE["daylive-uni<br/>src/pages/chat/index.vue → src/api/chat.js<br/>msgId / turnId / content"]:::fe
  C["ChatController.java<br/>POST /api/chat/send"]:::ctrl
  S["ChatServiceImpl.java<br/>sendMessage"]:::svc
  P["AiProxyServiceImpl.java<br/>WebClient"]:::svc
  PY["Python AI<br/>/internal/ai/chat/stream"]:::py
  M[("chat_message")]:::db
  CS[("chat_session")]:::db
  R[("Redis<br/>chat:msgid:{msgId}")]:::cache
  K[("Kafka<br/>ai.event.extract.trigger")]:::mq

  FE -->|"msgId / turnId / content / mediaUrl"| C
  C -->|"ChatSendRequest"| S
  S -->|"SELECT 最近 20 条"| M
  S -->|"INSERT role=user (msg_id=msgId)"| M
  S -->|"INSERT assistant 占位 (content=NULL, generate_status=0)"| M
  S -->|"INSERT 今日时间线（首次）"| CS
  S -->|"ChatStreamRequest（messages）"| P
  P -->|"X-Internal-Key + messages"| PY
  PY -->|"meta / delta 帧"| P
  P -->|"SSE 帧"| C
  C -->|"text/event-stream"| FE
  PY -->|"done（fullText, tokens）"| S
  S -->|"UPDATE content + tokens + generate_status=1"| M
  S -->|"message_count + 2"| CS
  S -->|"msgId → aiMsgId，TTL 24h"| R
  S -->|"afterCommit 投递"| K
```

### 5.12.3 日记生成（异步任务）

```mermaid
flowchart LR
  FE["daylive-uni<br/>src/pages/diary/index.vue → src/api/diary.js<br/>diaryDate"]:::fe
  C["DiaryController.java<br/>POST /api/diaries/generate"]:::ctrl
  S["DiaryServiceImpl.java<br/>generateDiary"]:::svc
  M[("chat_message")]:::db
  D[("diary")]:::db
  T[("async_retry_task")]:::db
  EX["DiaryGenerateExecutor.java<br/>异步线程池"]:::svc
  PY["Python AI<br/>/internal/ai/diary/generate"]:::py
  E[("diary_event")]:::db
  CS[("chat_session")]:::db

  FE -->|"diaryDate"| C
  C -->|"DiaryGenerateDTO"| S
  S -->|"COUNT 有效消息"| M
  S -->|"SELECT 已有日记"| D
  S -->|"SELECT 进行中任务"| T
  S -->|"INSERT status=0"| T
  S -->|"submit(taskId, userId, date)"| EX
  EX -->|"messages + valid_memory_ids"| PY
  PY -->|"{title, content, mood, events[]}"| EX
  EX -->|"INSERT/UPDATE status=1"| D
  EX -->|"失败 diary.status=2"| D
  EX -->|"INSERT 事件"| E
  EX -->|"status=1"| CS
  EX -->|"status=2 / 3"| T
  S -->|"taskId + diaryId"| FE

  classDef fe fill:#E3F2FD,stroke:#1565C0,stroke-width:2px,color:#0D47A1
  classDef ctrl fill:#E8F5E9,stroke:#2E7D32,stroke-width:2px,color:#1B5E20
  classDef svc fill:#FFF3E0,stroke:#EF6C00,stroke-width:2px,color:#E65100
  classDef db fill:#F3E5F5,stroke:#6A1B9A,stroke-width:2px,color:#4A148C
  classDef py fill:#E0F7FA,stroke:#00838F,stroke-width:2px,color:#006064
```

### 5.12.4 删除消息的级联数据流

```mermaid
flowchart LR
  FE["daylive-uni<br/>src/components/chat/ChatMessage.vue → src/api/chat.js<br/>长按删除"]:::fe
  C["ChatController.java<br/>DELETE /api/chat/messages/{msgId}"]:::ctrl
  S["ChatServiceImpl.java<br/>deleteMessage"]:::svc
  M[("chat_message")]:::db
  CS[("chat_session")]:::db
  E[("diary_event")]:::db
  UM[("user_memory")]:::db
  DS[("daily_summary")]:::db
  D[("diary")]:::db
  K[("Kafka<br/>embedding.delete.trigger")]:::mq

  FE -->|"msgId"| C
  C -->|"userId + msgId"| S
  S -->|"SELECT 消息 / 校验归属"| M
  S -->|"UPDATE deleted=now, content=NULL"| M
  S -->|"message_count - 1"| CS
  S -->|"按 source_turn_id 软删"| E
  S -->|"按 source_msg_id 软删"| UM
  UM -->|"memory_id 列表"| K
  S -->|"recalc_status=1"| DS
  S -->|"status 1 → 3"| D
  S -->|"needRegenerateDiary"| FE

  classDef fe fill:#E3F2FD,stroke:#1565C0,stroke-width:2px,color:#0D47A1
  classDef ctrl fill:#E8F5E9,stroke:#2E7D32,stroke-width:2px,color:#1B5E20
  classDef svc fill:#FFF3E0,stroke:#EF6C00,stroke-width:2px,color:#E65100
  classDef db fill:#F3E5F5,stroke:#6A1B9A,stroke-width:2px,color:#4A148C
  classDef mq fill:#E0F2F1,stroke:#00695C,stroke-width:2px,color:#004D40
```

### 5.12.5 事件抽取回执链路

```mermaid
flowchart LR
  S["ChatServiceImpl.java<br/>SSE done"]:::svc
  K1[("Kafka<br/>ai.event.extract.trigger")]:::mq
  PY["Python AI<br/>event_extract"]:::py
  K2[("Kafka<br/>ai.result.callback")]:::mq
  H["EventHandler.java<br/>消费回执"]:::svc
  E[("diary_event")]:::db
  D[("diary")]:::db
  DS[("daily_summary")]:::db
  T[("async_retry_task")]:::db

  S -->|"userId / belong_date / messages"| K1
  K1 -->|"消息"| PY
  PY -->|"events[] / task_id / biz_id"| K2
  K2 -->|"回执"| H
  H -->|"校验 task_id + 去重"| T
  H -->|"upsert 事件（source_turn_id）"| E
  H -->|"status 1 → 3"| D
  H -->|"recalc_status=1"| DS

  classDef svc fill:#FFF3E0,stroke:#EF6C00,stroke-width:2px,color:#E65100
  classDef db fill:#F3E5F5,stroke:#6A1B9A,stroke-width:2px,color:#4A148C
  classDef mq fill:#E0F2F1,stroke:#00695C,stroke-width:2px,color:#004D40
  classDef py fill:#E0F7FA,stroke:#00838F,stroke-width:2px,color:#006064
```

### 5.12.6 媒体上传与访问（OSS）

```mermaid
flowchart LR
  FE["daylive-uni<br/>src/components/chat/ChatInput.vue → src/api/media.js<br/>选择图片/语音"]:::fe
  MC["MediaController.java<br/>GET /api/media/oss-policy"]:::ctrl
  MS["MediaService.java<br/>生成 policy/signature"]:::svc
  CFG["OSS 配置<br/>endpoint / bucket / AK"]:::svc
  OSS[("OSS 私有桶<br/>user/{userId}/...")]:::oss
  S["ChatServiceImpl.java<br/>发送消息"]:::svc
  M[("chat_message<br/>media_url = objectKey")]:::db
  Q["MediaController<br/>GET /api/media/signed-url"]:::ctrl

  FE -->|"type=image/audio"| MC
  MC -->|"userId + type"| MS
  MS -->|"读取"| CFG
  MS -->|"policy / signature / dir"| FE
  FE -->|"直传文件"| OSS
  OSS -->|"objectKey"| FE
  FE -->|"objectKey 放入 media_url"| S
  S -->|"INSERT media_url"| M
  FE -->|"objectKey 请求签名"| Q
  Q -->|"userId + objectKey 校验前缀"| MS
  MS -->|"临时签名 URL"| FE

  classDef fe fill:#E3F2FD,stroke:#1565C0,stroke-width:2px,color:#0D47A1
  classDef ctrl fill:#E8F5E9,stroke:#2E7D32,stroke-width:2px,color:#1B5E20
  classDef svc fill:#FFF3E0,stroke:#EF6C00,stroke-width:2px,color:#E65100
  classDef db fill:#F3E5F5,stroke:#6A1B9A,stroke-width:2px,color:#4A148C
  classDef oss fill:#ECEFF1,stroke:#455A64,stroke-width:2px,color:#263238
```

### 5.12.7 发送消息时序图（按调用方着色）

```mermaid
sequenceDiagram
    autonumber
    participant FE as 小程序 chat/index.vue
    participant C as ChatController.java
    participant S as ChatServiceImpl.java
    participant R as Redis
    participant DB as MySQL chat_message
    participant P as Python AI chat/stream

    rect rgb(227,242,253)
        FE->>C: POST /api/chat/send (msgId, turnId, content)
    end
    rect rgb(232,245,233)
        C->>S: ChatSendRequest
    end
    rect rgb(255,243,224)
        S->>R: GET chat:msgid:{msgId}
        alt 命中幂等
            R-->>S: 已生成的 aiMsgId
            S-->>FE: meta + done (replayed)
        else 未命中
            S->>DB: SELECT 最近 20 条上下文
            S->>DB: INSERT chat_message (role=user, msg_id=msgId)
            S->>DB: INSERT assistant 占位 (content=NULL, generate_status=0)
            S-->>FE: meta (msgId)
            S->>P: POST /internal/ai/chat/stream (messages, turnId)
            loop 流式输出
                P-->>S: delta
                S-->>FE: event: delta
            end
            P-->>S: done (fullText, tokens)
            S->>DB: UPDATE 占位 (content, tokens, generate_status=1)
            S->>R: SET chat:msgid:{msgId} = aiMsgId
            S-->>FE: event: done
        end
    end
```

> Mermaid 图在 GitHub、Typora、VS Code（安装 Mermaid 插件）中可直接渲染；若不支持，会以代码块形式展示。

---

## 5.13 统一口径（v1.4 修订）

> 以下规则覆盖前文所有分散表述；实现或联调时以本表为准。

| # | 主题 | 统一口径 |
|---|------|---------|
| 1 | SSE 助手占位 | 建立 SSE 后立即插入 assistant 占位（`content=NULL`、`generate_status=0`），`meta.msgId` 使用该行 |
| 2 | `msgId` 语义 | 所有 `{msgId}` 指 `chat_message.msg_id`（业务 ID），不是主键 `id`；列表/详情必须返回 `msgId` |
| 3 | 断线恢复 | 不重连 SSE，轮询 `GET /messages/{msgId}`；`generateStatus=0` 继续等，1 取内容，2/3 终止 |
| 4 | 生成状态 | 存 `chat_message.generate_status`；超时扫描：`status=0` 且创建超 10 分钟 → 置 2 |
| 5 | 事件回执 | `biz_id=userId:belongDate`；每轮 `task_id=turn_id`，REST 兜底 `task_id=async_retry_task.id`；`diary_event.id` 由 Java 生成 |
| 6 | 日记事件 | Python 返回 `events[]`（含 `people_involved`）；Java 先软删旧 `auto` 事件（`deleted_source=3`），再按 `user_id + event_date + event_type + event_name + event_time` upsert，不依赖 ID |
| 7 | 触发生成 | 已有 `status=1` → `40043`；`status=0/2/3` → 置 0；无日记 → 先 INSERT `status=0`，再建任务 |
| 8 | 重新生成 | `status ∈ {0,1,2,3}` 一律置 0；`status=0` 且无进行中任务时允许重试 |
| 9 | 状态机 | `0→1` 成功、`0→2` 失败、`1→3` 仅删消息/不进日记、`1/2/3→0` 显式 regenerate、`2→0` 重试 |
| 10 | 编辑日记 | `PUT` 不改变 `diary.status`；`status=0` → `40044`；只全量替换 `manual` 事件，AI 事件保留 |
| 11 | 恢复日记 | 只恢复 `deleted_source=1` 的事件；`chat_session.status = diary.status==1 ? 1 : 0` |
| 12 | 统计口径 | 总数、本月数、字数、连续打卡只统计 `status=1` 的成功日记 |
| 13 | 资源状态 | 删除日记任意状态可删；分享/导出仅 `status=1`；编辑 `status=0` 拒绝 |
| 14 | 归属错误码 | 资源不存在或非本人：消息 `40041`、日记 `40042`、记忆 `40000`；`40003` 仅用于后台角色无权限 |
| 15 | 字段命名 | C 端 JSON 一律 camelCase（`msgId/turnId/messageType/mediaUrl/diaryDate`）；内部接口保持 snake_case |
| 16 | 时间线返回 | 今日：`sessionId/title/belongDate/messageCount/diaryStatus/diaryId/createdAt`；历史额外返回 `mood` |
| 17 | 导出过期 | `urlExpireAt` = 下载 URL 10 分钟；`fileExpireAt` = 导出文件 7 天 |
| 18 | OSS 目录 | `user/{userId}/avatar/`、`user/{userId}/chat/image/`、`user/{userId}/chat/audio/`、`user/{userId}/share/`、`user/{userId}/export/`；`signed-url` 校验 `user/{userId}/` 前缀 |
| 19 | 后台角色 | 仅 `super_admin/auditor/operator/viewer` 四种；不再使用 `admin` |
| 20 | 审计时间 | 查询默认 7 天、上限 180 天；超过 180 天按冷数据二次确认 |
| 21 | 删除 vs 排除 | 删除消息软删来源记忆并删向量；`exclude_from_diary` 只影响聚合，不删记忆 |
| 22 | turn 有效性 | turn 的 `user` 消息必须 `deleted=0 AND exclude_from_diary=0`；否则该 turn 的 assistant 也不进日记 |
| 23 | 定时任务 | 日切 04:00 之后执行（04:10，Asia/Shanghai）；摘要重算同批处理 `recalc_status=1` |
| 24 | 40043 | 仅用于 `POST /diaries/generate` 遇到 `status=1`；提示改用 `regenerate` 或先删除 |
| 25 | 上下文顺序 | `buildContext(sessionId)` 在 `saveUserMessage` 之前；若先落库，上下文查询必须排除当前 `msgId` |

---

# 接口清单汇总

## C 端接口（52 个）

| # | 模块 | 方法 | 路径 | 需登录 |
|---|------|------|------|--------|
| 1 | 认证 | POST | /api/auth/login-by-code | ❌ |
| 2 | 认证 | POST | /api/auth/refresh | ❌ |
| 3 | 认证 | POST | /api/auth/logout | ✅ |
| 4 | 对话 | GET | /api/chat/today | ✅ |
| 5 | 对话 | GET | /api/chat/sessions | ✅ |
| 6 | 对话 | POST | /api/chat/send | ✅ |
| 7 | 对话 | GET | /api/chat/messages | ✅ |
| 8 | 对话 | GET | /api/chat/messages/{msgId} | ✅ |
| 9 | 对话 | DELETE | /api/chat/messages/{msgId} | ✅ |
| 10 | 对话 | POST | /api/chat/messages/{msgId}/exclude-from-diary | ✅ |
| 11 | 对话 | POST | /api/chat/messages/{msgId}/include-in-diary | ✅ |
| 12 | 对话 | POST | /api/chat/cancel | ✅ |
| 13 | 对话 | POST | /api/chat/context/reset | ✅ |
| 14 | 对话 | POST | /api/chat/messages/{msgId}/asr-retry | ✅ |
| 15 | 日记 | GET | /api/diaries | ✅ |
| 16 | 日记 | GET | /api/diaries/{id} | ✅ |
| 17 | 日记 | POST | /api/diaries/generate | ✅ |
| 18 | 日记 | POST | /api/diaries/{id}/regenerate | ✅ |
| 19 | 日记 | GET | /api/diaries/generate/{taskId} | ✅ |
| 20 | 日记 | GET | /api/diaries/today/status | ✅ |
| 21 | 日记 | PUT | /api/diaries/{id} | ✅ |
| 22 | 日记 | DELETE | /api/diaries/{id} | ✅ |
| 23 | 日记 | GET | /api/diaries/calendar | ✅ |
| 24 | 日记 | GET | /api/diaries/stats | ✅ |
| 25 | 日记 | GET | /api/diaries/recycle | ✅ |
| 26 | 日记 | POST | /api/diaries/{id}/restore | ✅ |
| 27 | 日记 | DELETE | /api/diaries/{id}/permanent | ✅ |
| 28 | 日记 | POST | /api/diaries/{id}/export | ✅ |
| 29 | 日记 | GET | /api/diaries/export/{taskId} | ✅ |
| 30 | 用户 | GET | /api/user/info | ✅ |
| 31 | 用户 | PUT | /api/user/info | ✅ |
| 32 | 用户 | POST | /api/user/avatar | ✅ |
| 33 | 用户 | POST | /api/user/phone | ✅ |
| 34 | 用户 | GET | /api/user/remind | ✅ |
| 35 | 用户 | PUT | /api/user/remind | ✅ |
| 36 | 用户 | GET | /api/user/stats/overview | ✅ |
| 37 | 用户 | POST | /api/user/data-export | ✅ |
| 38 | 用户 | GET | /api/user/data-export/{taskId} | ✅ |
| 39 | 媒体 | GET | /api/media/oss-policy | ✅ |
| 40 | 媒体 | GET | /api/media/signed-url | ✅ |
| 41 | 订阅 | POST | /api/subscribe/auth | ✅ |
| 42 | 订阅 | GET | /api/subscribe/status | ✅ |
| 43 | 记忆 | GET | /api/memories | ✅ |
| 44 | 记忆 | POST | /api/memories | ✅ |
| 45 | 记忆 | PUT | /api/memories/{id} | ✅ |
| 46 | 记忆 | DELETE | /api/memories/{id} | ✅ |
| 47 | 分享 | POST | /api/share/diary/{diaryId}/card | ✅ |
| 48 | 分享 | GET | /api/share/diary/{diaryId} | ✅ |
| 49 | 配置 | GET | /api/config/app | ❌ |
| 50 | 微信回调 | GET/POST | /api/wechat/callback | ❌ |
| 51 | 埋点 | POST | /api/track/events | ⭕ |
| 52 | 埋点 | POST | /api/track/errors | ⭕ |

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
| 2 | REST | POST | /internal/ai/chat/complete | 非流式 AI 回复（含记忆/摘要/事件抽取） |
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

*文档结束 — 基于框架大纲 v2.6 整理*
