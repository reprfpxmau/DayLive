# AI日记微信小程序 - 代码框架大纲

> **平台声明**：本项目**深度绑定微信小程序生态**（msgSecCheck、订阅消息、微信登录、同声传译插件等均为微信专属能力），uni-app 仅作为开发框架使用，不保证多端可直接运行。如需扩展其他端，需按 `src/platform/` 适配层模式做平台抽象。
>
> **合规前置**：上线前必须完成 ICP 备案、生成式 AI 服务备案、算法备案、小程序类目审核、隐私指引配置、域名白名单配置——详见「第九章 合规与上线准备」。

---

## 目录

- [一、整体架构设计](#一整体架构设计)
- [二、前端项目结构（uni-app + 微信小程序）](#二前端项目结构uni-app--微信小程序)
- [三、后端项目结构（Spring Boot + MyBatis）](#三后端项目结构spring-boot--mybatis)
- [四、数据库设计](#四数据库设计)
- [五、核心模块设计](#五核心模块设计)
- [六、API 接口设计](#六api-接口设计)
- [七、AI 模块设计](#七ai-模块设计)
- [八、关键技术方案](#八关键技术方案)
- [九、合规与上线准备](#九合规与上线准备)
- [十、工程化与安全](#十工程化与安全)
- [十一、开发阶段规划](#十一开发阶段规划)

---

## 一、整体架构设计

### 1.1 技术栈总览

| 层级 | 技术选型 | 说明 |
|------|---------|------|
| 前端框架 | uni-app (Vue3 + Vite) | 基于 Vue3 的跨端框架，本项目目标平台为微信小程序 |
| 状态管理 | Pinia | Vue 官方推荐的状态管理 |
| 业务后端 | Spring Boot 4.x | **唯一对外 API 与唯一业务数据写者**：鉴权/越权/限流、SSE 对外契约、业务表读写、任务状态机、内容安全、后台 |
| ORM | 原生 MyBatis + PageHelper | XML 手写 SQL，物理分页 |
| 数据库 | MySQL 8.0 | 关系型数据存储（**只由 Java 侧读写**） |
| 缓存 | Redis | 当天时间线上下文、Token、分布式锁、access_token 缓存 |
| **AI 服务** | **Python 3.11 + FastAPI + LangChain** | 独立 AI 微服务：Prompt 组装、多模型路由、结构化输出、记忆混合召回、Token 截断、embedding。**只做 AI 计算，不碰业务库**（见 3.2 / 七章） |
| AI 模型（LLM） | 境内大模型 API（可插拔） | 默认接入国内已备案模型（文心/通义/豆包等），**禁止境外模型直连**（数据出境合规）；由 AI 服务经 LangChain 调用 |
| 向量检索 | **阿里云 DashVector**（托管）+ DashScope `text-embedding-v3` | 长期记忆的语义召回；由 AI 服务经 LangChain 的 DashVector / DashScopeEmbeddings 集成读写 |
| 对象存储 | 阿里云 OSS / 腾讯云 COS | 图片、语音等媒体资源（**Bucket 私有读**，见 5.5） |
| 任务调度 | Spring @Scheduled（起步）/ XXL-Job（生产） | 定时任务 + Redis 分布式锁（**AI 服务的定时动作由 Java 侧任务驱动**，见 5.8） |
| 消息队列 | **Apache Kafka**（KRaft 模式，免 ZooKeeper） | 异步任务触发与削峰；**Java 生产、AI 服务消费、结果经回执 topic 交回 Java 落库**（见 5.9） |

> **服务边界（重要）**：Java 与 Python 的分工是**"AI 计算 vs 业务与数据"**，不是"两套后端"。
> - Python 侧只有 AI 能力：不连业务库、不写 `diary`/`chat_message`/`user_memory`、不对外暴露接口
> - Java 侧是唯一对外入口与唯一数据写者：AI 结果一律回传 Java 校验后落库
> - 好处：业务一致性与幂等只需在 Java 一处保证，Python 可以独立扩容/换模型/换框架而不影响数据正确性

### 1.2 系统架构图

```
┌─────────────────────────────────────────────────────────────┐
│                    微信小程序端 (uni-app)                     │
│  ┌──────┐  ┌──────┐  ┌──────┐  ┌──────┐  ┌──────┐         │
│  │ 首页  │  │ 对话  │  │ 日记  │  │ 我的  │  │ 设置  │         │
│  └──────┘  └──────┘  └──────┘  └──────┘  └──────┘         │
│  微信原生能力：登录/支付/订阅消息/内容安全/录音/定位          │
└──────────────────────────────┬──────────────────────────────┘
                               │ HTTPS (request/uploadFile/downloadFile)
┌──────────────────────────────▼──────────────────────────────┐
│                    Nginx (SSL 终止 + 反向代理)               │
│  SSE 特殊配置：proxy_buffering off / proxy_read_timeout 1h   │
└──────────────────────────────┬──────────────────────────────┘
                               │
                    ┌──────────▼──────────┐
                    │   Spring Boot 集群   │  ← 唯一对外 API
                    │  业务/鉴权/SSE/后台   │  ← 唯一业务数据写者
                    │  任务状态机(MySQL)   │
                    └──┬───────────────┬──┘
                       │               │
        内网 HTTP（同步流式/结构化）      │  Kafka（异步任务 + 结果回执）
                       │               │
                    ┌──▼───────────────▼──┐
                    │  Python AI 服务      │  FastAPI + LangChain
                    │  Prompt/召回/截断    │  **不连业务库，不对外**
                    └──┬───────────────┬──┘
                       │               │
              ┌────────▼─────┐   ┌─────▼───────┐
              │ 境内大模型 API│   │  DashVector │
              │ (通义/豆包/文心)│  │ + DashScope │
              └──────────────┘   └─────────────┘

          ┌────────────┐        ┌──────────────────┐
          │  MySQL 主从 │        │ Redis / OSS      │
          └────────────┘        └──────────────────┘
          ┌──────────┐     ┌──────────────┐     ┌───────────┐
          │ XXL-Job  │     │    Kafka     │     │  管理后台  │   （可选/生产环境）
          │ 调度中心  │     │ 异步任务/削峰 │     │ (运营/审核)│
          └──────────┘     └──────┬───────┘     └───────────┘
                                  │ 消费失败 → 死信主题(DLT) → async_retry_task + 定时任务兜底重试
                                  │ AI 任务由 Python 消费，结果经 diary.ai.result 回执交回 Java 落库
```

> **读写边界（一句话记住）**：**MySQL / Redis 业务数据只有 Java 读写，向量库只有 Python 读写**。
> AI 任务需要业务数据时由 Java 组装成参数传过去（例如"这批记忆 id + 文本"用于 embedding、"有效 id 列表"用于向量对账），Python 不反向查库。

### 1.3 Java ↔ Python 通信契约（v2.5 新增）

> **一句话原则**：Java 是业务权威（数据/状态/权限），Python 是 AI 执行器（Prompt/召回/截断/结构化输出/embedding）。Python 不碰业务库、不写业务表、不对外暴露接口。

#### 同步调用（Java → Python，REST）

| 路径 | 方法 | 用途 | 调用方 | 返回 |
|------|------|------|--------|------|
| `/internal/ai/chat/stream` | POST | 流式对话（Prompt 组装 + LangChain streaming） | Java ChatService | SSE 事件流（Python→Java→小程序，取消走下方 cancel 接口） |
| `/internal/ai/chat/complete` | POST | 非流式 AI 回复（记忆提取/摘要/事件提取内部调用） | Java | 结构化 JSON |
| `/internal/ai/diary/generate` | POST | 日记生成（聚合消息 + 召回记忆 + Prompt + 结构化输出） | Java DiaryService | 结构化 JSON（title/content/mood/event_ids） |
| `/internal/ai/memory/recall` | POST | 记忆混合召回（向量 Top20 + 关键词 Top20 → 融合 → Top10） | Java | `[{memory_id, content, score, source}]` |
| `/internal/ai/memory/embedding` | POST | 批量 embedding（写入 DashVector） | Java 向量任务 | `[{memory_id, vector}]` |
| `/internal/ai/cancel` | POST | 取消正在进行的流式生成 | Java ChatService | 200 OK（Python 立即停止生成） |

> **所有内部接口**均走 **内网 + API Key 鉴权**（Header: `X-Internal-Key`），不对外暴露。
> **SSE 桥接**：Python 侧用 FastAPI StreamingResponse 返回 SSE，Java 用 `WebClient`（非阻塞）转发给小程序；取消信号 Java→Python 用 HTTP POST 同步通知（Python 侧维护 `Map<turnId, asyncio.Task>`，收到 cancel 后 cancel task）。

#### 异步调用（Kafka）

| Topic | 生产方 | 消费方 | Payload | 说明 |
|-------|--------|--------|---------|------|
| `ai.memory.extract.trigger` | Java | **Python** | `{user_id, belong_date, messages[{turn_id, role, content}]}` | 每日定时记忆提取触发 |
| `ai.daily.summary.trigger` | Java | **Python** | `{user_id, belong_date, messages[{turn_id, role, content}]}` | 每日摘要生成触发 |
| `ai.event.extract.trigger` | Java | **Python** | `{user_id, belong_date, messages[{turn_id, role, content}]}` | 事件提取（每轮对话后投递） |
| `ai.memory.embedding.trigger` | Java | **Python** | `[{memory_id, content}]` | 批量 embedding 写入 DashVector |
| `ai.diary.generate.trigger` | Java | **Python** | `{diary_id, user_id, belong_date, messages[{turn_id, role, content, exclude_from_diary}]}` | 日记生成触发（含 exclude 标记，Python 侧过滤） |
| **`ai.result.callback`** | **Python** | **Java** | `{task_type, task_id, biz_id, user_id, result_json, error}` | 结果回执：Python 执行完 AI 任务后统一投递此 topic，Java 消费后落库/更新状态机 |

> **回执 topic 是唯一回传通道**：Python 不直接写 MySQL，所有 AI 结果经 `ai.result.callback` 回传 Java，Java 校验后落库。async_retry_task 的 status 流转仍由 Java 侧管理——Python 执行任务时**不需要知道** async_retry_task 的存在，它只关心"拿到 trigger topic 的消息 → 执行 → 回传 callback"。
>
> **Python 侧的错误处理**：AI 调用失败 → 结果回调带 `error` 字段；超时 → 结果回调带 `timeout=true`；两者都不会让 Python 阻塞，callback 必须在 5s 内发出（防止 Java 等待超时）。

#### 枚举/结构体共享

> Java 和 Python 共享枚举/结构体定义，**用 JSON Schema 文件放共享目录**（`docs/shared/schemas/`），避免双侧硬编码漂移：
> - `message_role.json`：user/assistant/system
> - `diary_status.json`：0生成中/1成功/2失败/3需重新生成
> - `audit_status.json`：0未审核/1审核中/2通过/3驳回
> - `exclude_source.json`：1=用户标记排除 2=重生成过滤（Python 侧只认 exclude_from_diary=1 或 deleted>0 的 turn_id）
>
> Java 侧用 **Spring AI codegen** 或手写 DTO 对应；Python 侧用 **pydantic** 生成模型（`from pydantic import BaseModel`）。**禁止**在两侧各自手写相同含义的枚举值。

#### Python 侧访问 DashVector 的安全边界

> **DashVector 访问权在 Python 侧**（LangChain 的 DashVector 集成），但召回/embedding/重建的**安全过滤规则**必须在 Python 侧完整实现，**不能**依赖 Java 侧传白名单然后 Python 盲目信任——白名单是辅助验证，最终防线在 Python 侧：
>
> | 规则 | Python 侧实现 | 来源 |
> |------|--------------|------|
> | 召回时排除软删除记忆 | `WHERE user_memory.deleted = 0`（从 Redis 缓存的有效 ID 集合过滤，Python 不查 MySQL，由 Java 定期刷新 Redis 集合 `user:valid_memories:{userId}`） | 4.6 向量一致性三联动 |
> | 召回时排除注销冷静期用户 | 同上，注销冷静期用户的有效记忆 ID 集合不刷新 | 4.6 对账口径 |
> | 向量删除后置 embedding_status=0 | Python 不碰 MySQL，通过 `ai.result.callback` 投递 `{task_type:"embedding_delete", memory_id, callback_action:"mark_stale"}` 让 Java 更新 | 4.6 三联动 |
> | exclude_from_diary 时过滤该 turn | Java 传 `diary.generate.trigger` 时 payload 里直接带 `exclude_from_diary=true 的 turn_id 列表`，Python 侧组装 Prompt 时跳过这些 turn | 5.1 语义泄漏修复 |

### 1.4 已有修复 → 新架构映射表（v2.5 冻结）

> **目的**：之前 4 轮 48 处修复中约 20 处落在即将重构的区域，必须逐条标注语义在新架构下落在 Java 还是 Python 侧，防止重构时回退。

| # | 修复内容 | 原位置 | 新架构下落点 | 说明 |
|---|---------|--------|-------------|------|
| 1 | diary.generated_at 字段 | 4.4 | **Java 保留** | Python 不写业务表，由 Java 在 diary 生成成功时 UPDATE |
| 2 | 日记三重触发源（删/排除/生成后新消息）| 4.4 / 5.1 | **Java 保留** | 状态机是业务逻辑，Python 只负责"给定这批消息+记忆 → 生成内容" |
| 3 | 恢复条件三重判断 SQL | 5.1 | **Java 保留** | 业务查询，Python 不碰 |
| 4 | 向量一致性三联动（写/删/对账）| 4.6 | **Java+Python 协作**：Java 发 trigger + 管理状态机；Python 执行向量读写 + callback 回执 | Python 不碰 MySQL 的 embedding_status，由 callback 让 Java 更新 |
| 5 | 向量召回必须排除 deleted>0 + 注销冷静期 | 4.6 / 7.2 | **Python 重写** | Python 是召回执行者，必须在 LangChain retriever 里加过滤；Java 提供有效 ID Redis 集合作为辅助 |
| 6 | exclude_from_diary 同步软删 diary_event + 重生成过滤 | 5.1 | **Java+Python 协作**：Java 级联删 diary_event；Python 侧按 exclude_from_diary turn_id 过滤 | Java 传 trigger payload 时带 exclude turn_id 列表，Python 跳过这些 |
| 7 | include-in-diary 补 recalc_status + diary_event 恢复 | 5.1 | **Java 保留** | 业务逻辑 |
| 8 | msgSecCheck fail-close | 5.1 / 审核场景表 | **Java 保留** | 内容安全是业务前置，Python 不碰 |
| 9 | 恢复 SQL 三重判断（删/排除/生成后新消息）| 5.1 | **Java 保留** | 业务查询 |
| 10 | admin_audit_log 表 + 补偿重写 async_retry_task | 4.15 / 5.8 | **Java 保留** | 管理后台 + 审计 + 任务状态机都是 Java 侧 |
| 11 | event_date 不可空 + 回填 belong_date | 4.5 / 7.1 | **Java 保留** | diary_event 由 Java 侧事件提取结果落库，Python 返回 event_time 后 Java 计算 event_date |
| 12 | chat_message.updated_at | 4.3 | **Java 保留** | ASR 回写/审核流转都是 Java 操作 |
| 13 | 注销双 Token 拉黑 + 撤销注销链路 | 5.3 / 6.1 | **Java 保留** | 鉴权/会话管理 |
| 14 | 订阅推送额度 + 唯一键 | 6.1 / 5.8 | **Java 保留** | 业务逻辑 |
| 15 | 日记重试覆盖规则（撞键判序）| 4.4 | **Java 保留** | 业务幂等 |
| 16 | SSE Java 转发 + 取消链路 | 6.2 / 8.2 | **Java 重写** | 新增 WebClient 转发层 + cancel 内部接口 |
| 17 | LangChain 结构化输出 JSON Schema 校验 | 7.2 | **Python 重写** | Python 是 AI 执行侧，在 LangChain chain 里加 with_structured_output + pydantic 校验 |
| 18 | Kafka topic java-consume/python-consume/callback | 5.9 | **双侧重写** | 6 个 trigger topic + 1 个 callback topic（见 1.3 通信契约） |

---

## 二、前端项目结构（uni-app + 微信小程序）

### 2.1 目录结构

```
ai-diary-miniprogram/
├── index.html                      # Vite 入口 HTML（H5 用，小程序编译不依赖）
├── vite.config.js                  # Vite 配置（uni-app 官方插件）
├── package.json
├── .env.development                # 开发环境变量
├── .env.production                 # 生产环境变量
├── src/
│   ├── main.js                     # 入口文件
│   ├── App.vue                     # 根组件
│   ├── manifest.json               # 应用配置（小程序 appid、权限、插件等）
│   ├── pages.json                  # 页面路由 + tabBar + 分包配置
│   ├── uni.scss                    # uni-app 全局 SCSS 变量
│   │
│   ├── static/                     # 小程序静态资源（必须在此目录才能打包进小程序）
│   │   ├── images/                 # 图片资源
│   │   ├── icons/                  # tabBar 图标等
│   │   └── audio/                  # 提示音等
│   │
│   ├── api/                        # API 接口层
│   │   ├── index.js                # 统一导出
│   │   ├── auth.js                 # 认证
│   │   ├── chat.js                 # 对话（当天时间线 + 消息治理）
│   │   ├── diary.js                # 日记
│   │   ├── user.js                 # 用户
│   │   ├── media.js                # 媒体上传
│   │   ├── memory.js               # 记忆
│   │   ├── subscribe.js            # 订阅消息
│   │   ├── share.js                # 分享（卡片生成 + 分享参数）
│   │   └── config.js               # 配置下发
│   │
│   ├── components/                 # 公共组件
│   │   ├── chat/                   # 对话组件
│   │   │   ├── ChatMessage.vue
│   │   │   ├── ChatInput.vue       # 输入框（含语音/图片/AIGC标识）
│   │   │   ├── TypingIndicator.vue
│   │   │   ├── VoiceRecorder.vue   # 录音组件
│   │   │   ├── ImagePicker.vue     # 选图组件
│   │   │   └── MessageActionSheet.vue # 消息长按菜单（复制/不进日记/删除）
│   │   ├── diary/                  # 日记组件
│   │   │   ├── DiaryCard.vue
│   │   │   ├── DiaryCalendar.vue
│   │   │   ├── EventTag.vue
│   │   │   └── MoodSelector.vue
│   │   ├── common/                 # 通用组件
│   │   │   ├── NavBar.vue
│   │   │   ├── EmptyState.vue
│   │   │   ├── PrivacyModal.vue    # 隐私授权弹窗
│   │   │   ├── ConfirmDialog.vue
│   │   │   └── AigcMark.vue        # AI 生成内容标识
│   │
│   ├── pages/                      # 主包页面
│   │   ├── index/                  # 首页
│   │   │   └── index.vue
│   │   ├── chat/                   # 对话页（主包，tabBar 页面；当天时间线）
│   │   │   └── index.vue
│   │   ├── diary/                  # 日记列表（主包，tabBar 页面）
│   │   │   └── index.vue
│   │   ├── profile/                # 我的（主包，tabBar 页面）
│   │   │   └── index.vue
│   │   ├── login/                  # 登录页
│   │   │   └── index.vue
│   │   └── guide/                  # 新手引导（一次性页面，放主包保证首启速度）
│   │       └── index.vue
│   │
│   ├── pages-sub/                  # 分包页面（减小主包体积）
│   │   ├── diary-sub/              # 日记相关分包
│   │   │   ├── diary-detail/
│   │   │   │   └── index.vue
│   │   │   ├── diary-edit/
│   │   │   │   └── index.vue
│   │   │   └── recycle/            # 回收站
│   │   │       └── index.vue
│   │   ├── user-sub/               # 用户相关分包
│   │   │   ├── settings/
│   │   │   │   └── index.vue
│   │   │   ├── memory/             # 记忆管理
│   │   │   │   └── index.vue
│   │   │   ├── agreement/          # 协议详情
│   │   │   │   ├── privacy.vue     # 隐私政策
│   │   │   │   └── user-terms.vue  # 用户协议
│   │   │   └── data-export/        # 数据导出
│   │   │       └── index.vue
│   │   └── feedback/               # 反馈客服分包
│   │       └── index.vue
│   │
│   ├── store/                      # 状态管理 (Pinia)
│   │   ├── index.js
│   │   └── modules/
│   │       ├── user.js
│   │       ├── chat.js
│   │       ├── diary.js
│   │       └── settings.js
│   │
│   ├── utils/                      # 工具函数
│   │   ├── request.js              # uni.request 封装
│   │   ├── stream.js               # SSE 流式解析（onChunkReceived）
│   │   ├── storage.js              # 本地存储封装
│   │   ├── auth.js                 # 认证工具
│   │   ├── date.js                 # 日期工具（含日切规则）
│   │   ├── ai.js                   # AI 相关
│   │   ├── recorder.js             # 录音封装
│   │   ├── image.js                # 图片压缩/处理
│   │   ├── privacy.js              # 隐私合规
│   │   ├── error.js                # 错误上报
│   │   └── track.js                # 埋点统计
│   │
│   ├── platform/                   # 平台适配层（预留多端扩展）
│   │   ├── index.js                # 统一导出
│   │   └── wechat/                 # 微信小程序专属实现
│   │       ├── login.js
│   │       ├── security.js         # 端侧敏感词本地过滤
│   │       ├── subscribe.js
│   │       ├── share.js
│   │       └── update.js           # 版本更新检测
│   │
│   ├── config/                     # 静态常量配置
│   │   ├── env.js                  # 环境变量映射
│   │   └── constants.js
│   │
│   └── styles/                     # 全局样式
│       ├── variables.scss
│       └── global.scss
```

### 2.2 核心页面说明

| 页面 | 路径 | 分包 | tabBar | 功能描述 |
|------|------|------|--------|---------|
| 首页 | `/pages/index/index` | 主包 | ✅ | 今日概览、连续打卡、快捷入口、提醒设置 |
| 对话页 | `/pages/chat/index` | 主包 | ✅ | 当天时间线、流式消息、语音/图片、长按删除/不进日记、AIGC 标识 |
| 日记列表 | `/pages/diary/index` | 主包 | ✅ | 时间轴/日历切换、搜索筛选 |
| 我的 | `/pages/profile/index` | 主包 | ✅ | 用户信息、统计、设置入口、注销、数据导出入口 |
| 登录页 | `/pages/login/index` | 主包 | - | 微信授权登录、隐私协议确认、头像昵称设置 |
| 新手引导 | `/pages/guide/index` | 主包 | - | 首次使用功能引导 |
| 日记详情 | `/pages-sub/diary-sub/diary-detail/index` | diary-sub | - | 完整内容、事件标签、原始对话、分享 |
| 日记编辑 | `/pages-sub/diary-sub/diary-edit/index` | diary-sub | - | 编辑标题/内容/心情/天气/事件 |
| 回收站 | `/pages-sub/diary-sub/recycle/index` | diary-sub | - | 已删除日记、恢复/永久删除 |
| 设置页 | `/pages-sub/user-sub/settings/index` | user-sub | - | 提醒设置、通知、清除缓存、隐私设置、关于、退出登录 |
| 记忆管理 | `/pages-sub/user-sub/memory/index` | user-sub | - | 长期记忆列表、手动添加/编辑/删除 |
| 隐私政策 | `/pages-sub/user-sub/agreement/privacy` | user-sub | - | 隐私保护指引详情（审核要求可随时查看） |
| 用户协议 | `/pages-sub/user-sub/agreement/user-terms` | user-sub | - | 用户服务协议详情 |
| 数据导出 | `/pages-sub/user-sub/data-export/index` | user-sub | - | 全量数据导出申请、下载 |
| 意见反馈 | `/pages-sub/feedback/index` | feedback | - | 客服会话（open-type="contact"） |

> **对话模型（单窗口）**：一天一条时间线，**不设多会话窗口**。用户始终在同一个对话页记录，页面视觉连续、数据按 04:00 日切换行（见 4.2）。想"重新开始"不新建窗口，而是清空 AI 上下文（`POST /api/chat/context/reset`）；历史回看通过对话页上方的日期入口切换「昨天/更早」，只读浏览。
>
> **消息治理**：长按任意消息 → 复制 / 不写入日记 / 删除。删除会级联清理事件、记忆与摘要，并提示当天日记可重新生成（见 5.1）。

### 2.3 manifest.json 关键权限配置

```jsonc
{
  "mp-weixin": {
    "appid": "wxxxxxxxxxxxxxxx",
    "setting": {
      "urlCheck": true,
      "es6": true,
      "postcss": true,
      "minified": true
    },
    "usingComponents": true,
    "lazyCodeLoading": "requiredComponents",
    "networkTimeout": {
      "request": 60000,
      "uploadFile": 60000,
      "downloadFile": 60000
    },
    "permission": {
      "scope.userLocation": {
        "desc": "用于获取当地天气，丰富日记内容"
      },
      "scope.record": {
        "desc": "用于语音输入日记内容"
      }
    },
    // ⚠️ 注意：这里声明了 getLocation 不等于能直接用，还必须在 mp 后台「开发管理 → 接口设置」**单独申请开通**该接口权限（2022 年起必填，审核看类目资质），详见 Phase 0 前置准备
    "requiredPrivateInfos": ["getLocation"],
    "__usePrivacyCheck__": true,
    "plugins": {
      "WechatSI": {
        "version": "0.3.5",
        "provider": "wx069ba97219f66d99"
      }
    }
  }
}
```

> **说明**：
> - `networkTimeout.request = 60000` 是为了 SSE 长连接（与后端 60s 总超时对齐），默认 60s 已够但显式声明避免不同基础库差异；`stream.js` 仍需自行处理 5s 首字节超时与 30s 轮询上限。
> - `lazyCodeLoading: requiredComponents` 是主包体积与启动性能的必选项。
> - `scope.userLocation` / `scope.record` / `getLocation` 属隐私接口，**必须同时在小程序后台的《用户隐私保护指引》中逐项声明**，否则调用会被拦截（见 9.5）。
> - `WechatSI` 插件为**端侧 ASR 备选方案**（见 5.5），当前阶段用云端 ASR。插件审核周期长且对主体/类目有要求：**要么在 Phase 0 就申请并保留该配置，要么先移除、确定要用时再加**，不要留一个未申请却已声明的插件配置。

---

## 三、后端项目结构（Spring Boot + MyBatis）

### 3.1 目录结构

```
daylive-spring/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/aidiary/
│   │   │       ├── AiDiaryApplication.java
│   │   │       │
│   │   │       ├── common/                    # 公共基础
│   │   │       │   ├── result/                # 统一返回
│   │   │       │   │   ├── Result.java
│   │   │       │   │   └── ResultCode.java    # 错误码枚举
│   │   │       │   ├── exception/             # 异常处理
│   │   │       │   │   ├── BusinessException.java
│   │   │       │   │   └── GlobalExceptionHandler.java
│   │   │       │   ├── constant/              # 常量
│   │   │       │   │   └── RedisKeyConstants.java
│   │   │       │   └── utils/                 # 工具类
│   │   │       │       ├── DateUtils.java
│   │   │       │       ├── JsonUtils.java
│   │   │       │       └── AESUtils.java      # 敏感字段加解密
│   │   │       │
│   │   │       ├── config/                    # 配置类
│   │   │       │   ├── MyBatisConfig.java
│   │   │       │   ├── RedisConfig.java
│   │   │       │   ├── WebMvcConfig.java      # 跨域 + 拦截器 + SSE
│   │   │       │   ├── AiProxyConfig.java     # ⚠️ v2.5 改名：只存 Python AI 服务地址/API Key/超时；不再持有 LlmClient（移到 Python）
│   │   │       │   ├── AsyncConfig.java       # 异步线程池
│   │   │       │   ├── KafkaConfig.java       # Kafka 生产者/消费者/手动 ack/错误处理
│   │   │       │   └── WechatConfig.java      # 微信配置
│   │   │       │
│   │   │       ├── modules/                   # 业务模块
│   │   │       │   ├── auth/                  # 认证模块
│   │   │       │   │   ├── controller/
│   │   │       │   │   │   └── AuthController.java
│   │   │       │   │   ├── service/
│   │   │       │   │   │   ├── AuthService.java
│   │   │       │   │   │   └── impl/AuthServiceImpl.java
│   │   │       │   │   ├── dto/
│   │   │       │   │   │   ├── LoginByCodeDTO.java
│   │   │       │   │   │   └── BindPhoneDTO.java
│   │   │       │   │   └── vo/TokenVO.java
│   │   │       │   │
│   │   │       │   ├── user/                  # 用户模块
│   │   │       │   │   ├── controller/UserController.java
│   │   │       │   │   ├── service/
│   │   │       │   │   │   ├── UserService.java
│   │   │       │   │   │   └── impl/UserServiceImpl.java
│   │   │       │   │   ├── entity/User.java
│   │   │       │   │   ├── mapper/UserMapper.java
│   │   │       │   │   ├── dto/UserUpdateDTO.java
│   │   │       │   │   └── vo/UserInfoVO.java
│   │   │       │   │
│   │   │       │   ├── chat/                  # 对话模块
│   │   │       │   │   ├── controller/ChatController.java
│   │   │       │   │   ├── service/
│   │   │       │   │   │   ├── ChatService.java            # 发送/流式对话
│   │   │       │   │   │   ├── ChatSessionService.java     # 当天时间线（自动创建/日切）
│   │   │       │   │   │   ├── ChatMessageService.java     # 消息治理（删除/不进日记/级联回收）
│   │   │       │   │   │   └── impl/
│   │   │       │   │   │       ├── ChatServiceImpl.java
│   │   │       │   │   │       ├── ChatSessionServiceImpl.java
│   │   │       │   │   │       └── ChatMessageServiceImpl.java
│   │   │       │   │   ├── entity/
│   │   │       │   │   │   ├── ChatSession.java
│   │   │       │   │   │   └── ChatMessage.java
│   │   │       │   │   ├── mapper/
│   │   │       │   │   │   ├── ChatSessionMapper.java
│   │   │       │   │   │   └── ChatMessageMapper.java
│   │   │       │   │   ├── dto/
│   │   │       │   │   │   └── ChatSendDTO.java
│   │   │       │   │   └── vo/
│   │   │       │   │       ├── ChatMessageVO.java
│   │   │       │   │       └── ChatSessionVO.java
│   │   │       │   │
│   │   │       │   ├── ai/                     # ⚠️ v2.5 新增：AI 服务代理层（REST+SSE 调 Python，Kafka 消费回调）
│   │   │       │   │   ├── service/
│   │   │       │   │   │   ├── AiProxyService.java          # REST+SSE 调 Python AI 服务（chat/stream、diary/generate、memory/recall、embedding、cancel）
│   │   │       │   │   │   └── impl/AiProxyServiceImpl.java  # 用 WebClient 实现流式转发（Python SSE → Java → 小程序 SSE）
│   │   │       │   │   ├── consumer/
│   │   │       │   │   │   └── AiCallbackConsumer.java       # 消费 ai.result.callback topic，更新 async_retry_task status + 落库（diary/user_memory/diary_event/daily_summary）
│   │   │       │   │   ├── dto/
│   │   │       │   │   │   ├── AiChatRequest.java           # /internal/ai/chat/stream 请求 DTO（含 messages、valid_memory_ids、valid_turn_ids、exclude_turn_ids）
│   │   │       │   │   │   ├── AiDiaryGenerateRequest.java  # /internal/ai/diary/generate 请求 DTO（含 diary_id、messages、valid_memory_ids、exclude_turn_ids）
│   │   │       │   │   │   ├── AiMemoryRecallRequest.java   # /internal/ai/memory/recall 请求 DTO
│   │   │       │   │   │   ├── AiCallbackResult.java        # ai.result.callback 反序列化 DTO（task_type/biz_id/result_json/error）
│   │   │       │   │   │   └── AiCancelRequest.java         # /internal/ai/cancel 请求 DTO（含 turn_id）
│   │   │       │   │   └── vo/
│   │   │       │   │       └── AiStructuredResult.java      # 结构化输出 VO（日记 title/content/mood/event_ids、事件 event_type/name/time/location）
│   │   │       │   │
│   │   │       │   ├── diary/                 # 日记模块
│   │   │       │   │   ├── controller/DiaryController.java
│   │   │       │   │   ├── service/
│   │   │       │   │   │   ├── DiaryService.java
│   │   │       │   │   │   ├── DiaryEventService.java
│   │   │       │   │   │   ├── DiaryExportService.java      # 导出（长图/PDF/纯文本/全量数据）
│   │   │       │   │   │   └── impl/
│   │   │       │   │   │       ├── DiaryServiceImpl.java
│   │   │       │   │   │       ├── DiaryEventServiceImpl.java
│   │   │       │   │   │       └── DiaryExportServiceImpl.java
│   │   │       │   │   ├── entity/
│   │   │       │   │   │   ├── Diary.java
│   │   │       │   │   │   ├── DiaryEvent.java
│   │   │       │   │   │   └── ExportTask.java
│   │   │       │   │   ├── mapper/
│   │   │       │   │   │   ├── DiaryMapper.java
│   │   │       │   │   │   ├── DiaryEventMapper.java
│   │   │       │   │   │   └── ExportTaskMapper.java
│   │   │       │   │   ├── dto/
│   │   │       │   │   │   ├── DiaryQueryDTO.java
│   │   │       │   │   │   ├── DiaryUpdateDTO.java
│   │   │       │   │   │   └── ExportRequestDTO.java
│   │   │       │   │   └── vo/
│   │   │       │   │       ├── DiaryDetailVO.java
│   │   │       │   │       ├── DiaryListVO.java
│   │   │       │   │       ├── DiaryCalendarVO.java
│   │   │       │   │       └── ExportTaskVO.java
│   │   │       │   │
│   │   │       │   ├── memory/                # 记忆模块（业务侧：CRUD/落库；召回与向量在 AI 服务）
│   │   │       │   │   ├── controller/MemoryController.java
│   │   │       │   │   ├── service/
│   │   │       │   │   │   ├── UserMemoryService.java       # 记忆 CRUD/列表/级联删除
│   │   │       │   │   │   ├── DailySummaryService.java     # 摘要落库/待重算
│   │   │       │   │   │   └── impl/
│   │   │       │   │   │       ├── UserMemoryServiceImpl.java
│   │   │       │   │   │       └── DailySummaryServiceImpl.java
│   │   │       │   │   ├── entity/
│   │   │       │   │   │   ├── UserMemory.java
│   │   │       │   │   │   └── DailySummary.java
│   │   │       │   │   ├── mapper/
│   │   │       │   │   │   ├── UserMemoryMapper.java
│   │   │       │   │   │   └── DailySummaryMapper.java
│   │   │       │   │   └── dto/MemoryQueryDTO.java
│   │   │       │   │
│   │   │       │   ├── media/                 # 媒体上传与 ASR 模块
│   │   │       │   │   ├── controller/MediaController.java
│   │   │       │   │   ├── service/
│   │   │       │   │   │   ├── OssService.java
│   │   │       │   │   │   ├── AsrService.java              # 语音识别（云端，可切换厂商）
│   │   │       │   │   │   ├── MediaLifecycleService.java   # 签名 URL 签发 + 文件生命周期/孤儿清理
│   │   │       │   │   │   └── impl/
│   │   │       │   │   │       ├── OssServiceImpl.java
│   │   │       │   │   │       ├── AliyunAsrServiceImpl.java
│   │   │       │   │   │       └── MediaLifecycleServiceImpl.java
│   │   │       │   │   ├── dto/AsrRequestDTO.java
│   │   │       │   │   └── vo/UploadVO.java
│   │   │       │   │
│   │   │       │   ├── content_security/     # 内容安全模块（原 security，重命名避免混淆）
│   │   │       │   │   ├── service/
│   │   │       │   │   │   ├── ContentSecurityService.java
│   │   │       │   │   │   └── impl/WxContentSecurityServiceImpl.java
│   │   │       │   │   └── dto/ContentCheckResultDTO.java
│   │   │       │   │
│   │   │       │   ├── subscribe/             # 订阅消息模块
│   │   │       │   │   ├── controller/SubscribeController.java
│   │   │       │   │   ├── service/
│   │   │       │   │   │   ├── SubscribeMessageService.java
│   │   │       │   │   │   └── impl/SubscribeMessageServiceImpl.java
│   │   │       │   │   ├── entity/
│   │   │       │   │   │   ├── SubscribeRecord.java
│   │   │       │   │   │   └── SubscribePushLog.java
│   │   │       │   │   ├── mapper/
│   │   │       │   │   │   ├── SubscribeRecordMapper.java
│   │   │       │   │   │   └── SubscribePushLogMapper.java
│   │   │       │   │   └── dto/SubscribeSendDTO.java
│   │   │       │   │
│   │   │       │   ├── wechat/                # 微信平台能力（独立模块）
│   │   │       │   │   ├── controller/WechatCallbackController.java
│   │   │       │   │   ├── service/
│   │   │       │   │   │   ├── WechatService.java
│   │   │       │   │   │   ├── WechatAccessTokenService.java
│   │   │       │   │   │   └── impl/
│   │   │       │   │   │       ├── WechatServiceImpl.java
│   │   │       │   │   │       └── WechatAccessTokenServiceImpl.java
│   │   │       │   │   ├── dto/
│   │   │       │   │   │   ├── WxLoginResultDTO.java
│   │   │       │   │   │   └── WxMediaCheckResultDTO.java
│   │   │       │   │   └── util/WxCryptoUtils.java      # 回调验签 + AES 解密（消息推送安全模式）
│   │   │       │   │
│   │   │       │   ├── async_task/            # 异步任务（表状态机 + Kafka 触发）
│   │   │       │   │   ├── entity/AsyncRetryTask.java
│   │   │       │   │   ├── mapper/AsyncRetryTaskMapper.java
│   │   │       │   │   ├── service/
│   │   │       │   │   │   ├── AsyncRetryService.java       # 定时扫描兜底重试
│   │   │       │   │   │   └── TaskStateService.java        # 抢占/幂等/状态流转（乐观锁）
│   │   │       │   │   ├── publisher/
│   │   │       │   │   │   ├── AsyncTaskPublisher.java      # 投递接口（换 MQ 只改实现）
│   │   │       │   │   │   └── KafkaAsyncTaskPublisher.java # 写表 + 发 Kafka
│   │   │       │   │   ├── consumer/
│   │   │       │   │   │   ├── EventExtractConsumer.java
│   │   │       │   │   │   ├── AsrConsumer.java
│   │   │       │   │   │   ├── DiaryGenerateConsumer.java
│   │   │       │   │   │   ├── SubscribePushConsumer.java
│   │   │       │   │   │   └── AsyncTaskDltConsumer.java    # 死信主题消费 + 告警
│   │   │       │   │   └── constant/KafkaTopicConstants.java
│   │   │       │   │
│   │   │       │   ├── ai/                    # AI 编排模块（Java 侧只做调用与落库，Prompt/模型在 AI 服务）
│   │   │       │   │   ├── service/
│   │   │       │   │   │   ├── AiOrchestrationService.java  # 统一入口：组装参数→调 AI 服务→落库
│   │   │       │   │   │   ├── AiCallLogService.java        # 成本/耗时/token 落库（数据由 AI 服务回传）
│   │   │       │   │   │   └── impl/
│   │   │       │   │   │       ├── AiOrchestrationServiceImpl.java
│   │   │       │   │   │       └── AiCallLogServiceImpl.java
│   │   │       │   │   ├── client/            # 调 Python AI 服务的内部客户端
│   │   │       │   │   │   ├── AiServiceClient.java         # 接口（流式对话 / 结构化提取 / 向量操作）
│   │   │       │   │   │   ├── HttpAiServiceClient.java     # 内网 HTTP + X-Internal-Token + X-Trace-Id
│   │   │       │   │   │   └── dto/                         # 内部契约 DTO（请求/响应/流式帧）
│   │   │       │   │   ├── entity/AiCallLog.java
│   │   │       │   │   ├── mapper/AiCallLogMapper.java
│   │   │       │   │   └── dto/
│   │   │       │   │       ├── ChatCompletionDTO.java
│   │   │       │   │       └── EventExtractionDTO.java
│   │   │       │
│   │   │       │   ├── share/                 # 分享模块
│   │   │       │   │   ├── controller/ShareController.java
│   │   │       │   │   ├── service/
│   │   │       │   │   │   ├── ShareCardService.java        # 分享卡片图生成（含 AIGC 标识）
│   │   │       │   │   │   └── impl/ShareCardServiceImpl.java
│   │   │       │   │   └── vo/ShareCardVO.java
│   │   │       │   │
│   │   │       │   ├── app_config/            # 配置下发模块
│   │   │       │   │   ├── controller/ConfigController.java
│   │   │       │   │   ├── service/
│   │   │       │   │   │   ├── AppConfigService.java        # 读配置中心 + Redis 缓存 60s
│   │   │       │   │   │   └── impl/AppConfigServiceImpl.java
│   │   │       │   │   └── vo/AppConfigVO.java
│   │   │       │   │
│   │   │       │   └── track/                 # 埋点与错误上报模块
│   │   │       │       ├── controller/TrackController.java
│   │   │       │       ├── service/
│   │   │       │       │   ├── TrackService.java
│   │   │       │       │   └── impl/TrackServiceImpl.java   # 结构化日志 + 可选落库/第三方
│   │   │       │       └── dto/TrackEventDTO.java
│   │   │       │   │
│   │   │       ├── framework/                 # 框架层
│   │   │       │   ├── security/              # 认证与鉴权
│   │   │       │   │   ├── JwtTokenUtils.java
│   │   │       │   │   ├── AuthInterceptor.java
│   │   │       │   │   ├── CurrentUser.java
│   │   │       │   │   └── TokenBlacklistService.java  # JWT 黑名单
│   │   │       │   ├── task/                  # 定时任务
│   │   │       │   │   ├── DiaryGenerateTask.java
│   │   │       │   │   ├── DailySummaryTask.java
│   │   │       │   │   ├── MemoryExtractTask.java
│   │   │       │   │   ├── ReminderPushTask.java
│   │   │       │   │   ├── AsyncRetryTask.java
│   │   │       │   │   └── TaskLockService.java      # Redis 分布式锁
│   │   │       │   └── rate_limit/            # 限流
│   │   │       │       └── RateLimitService.java    # Redis 令牌桶限流
│   │   │       │
│   │   │       └── admin/                     # 管理后台（独立前缀 /admin-api/**）
│   │   │           ├── controller/
│   │   │           │   ├── AdminAuthController.java     # 后台登录/登出（独立 JWT）
│   │   │           │   ├── AdminAuditController.java    # 审核工单队列/举报处理
│   │   │           │   ├── AdminUserController.java     # 用户查询/封禁/解封
│   │   │           │   ├── AdminDiaryController.java    # 日记/消息只读查看（审计用）
│   │   │           │   ├── AdminConfigController.java   # 功能开关/配额/公告
│   │   │           │   └── AdminStatsController.java    # 数据统计与成本报表
│   │   │           ├── entity/
│   │   │           │   ├── AdminUser.java
│   │   │           │   ├── ContentAuditTask.java
│   │   │           │   └── AdminAuditLog.java
│   │   │           ├── mapper/
│   │   │           │   ├── AdminUserMapper.java
│   │   │           │   ├── ContentAuditTaskMapper.java
│   │   │           │   └── AdminAuditLogMapper.java
│   │   │           ├── service/
│   │   │           │   ├── AdminAuthService.java
│   │   │           │   ├── AdminReviewService.java      # 工单处理 + 违规内容下架/召回
│   │   │           │   ├── AdminAuditLogService.java     # 审计日志写入（独立事务 + 失败告警 + 补偿重写）
│   │   │           │   └── AdminStatsService.java
│   │   │           └── framework/
│   │   │               ├── AdminJwtUtils.java           # 与小程序 JWT 隔离的密钥
│   │   │               ├── AdminAuthInterceptor.java    # 登录 + 角色校验
│   │   │               └── AdminAuditLogInterceptor.java # 后台操作审计日志
│   │   │
│   │   └── resources/
│   │       ├── application.yml
│   │       ├── application-dev.yml
│   │       ├── application-prod.yml
│   │       ├── mapper/
│   │       │   ├── UserMapper.xml
│   │       │   ├── ChatSessionMapper.xml
│   │       │   ├── ChatMessageMapper.xml
│   │       │   ├── DiaryMapper.xml
│   │       │   ├── DiaryEventMapper.xml
│   │       │   ├── ExportTaskMapper.xml
│   │       │   ├── UserMemoryMapper.xml
│   │       │   ├── DailySummaryMapper.xml
│   │       │   ├── AiCallLogMapper.xml
│   │       │   ├── SubscribeRecordMapper.xml
│   │       │   ├── SubscribePushLogMapper.xml
│   │       │   ├── ContentAuditTaskMapper.xml
│   │       │   ├── AdminUserMapper.xml
│   │       │   ├── AdminAuditLogMapper.xml
│   │       │   └── AsyncRetryTaskMapper.xml
│   │       └── db/migration/              # Flyway 迁移脚本
│   │           ├── V1__init_schema.sql
│   │           ├── V2__indexes_and_export_task.sql
│   │           └── V3__add_admin_audit_log_and_generated_at.sql
│   │               # ① 建 admin_audit_log 表（含全部索引）
│   │               # ② diary 表补 generated_at 字段（用于判断生成后是否有新消息）
│   │               # ③ chat_message 表补 updated_at 字段
│   │
│   │   （配置来源：`app-config.yml` 本地兜底 + 配置中心覆盖，见 10.2）
│   │
│   └── test/
└── pom.xml
```

### 3.2 Python AI 服务目录结构（v2.5 新增）

```
daylive-python-ai/
├── app/
│   ├── main.py                     # FastAPI 入口 + uvicorn 启动
│   ├── config/
│   │   ├── settings.py             # Pydantic BaseSettings：模型名/API Key/DashVector/Kafka
│   │   └── logging.py              # 日志配置（结构化 JSON，供 ELK 采集）
│   ├── api/                        # FastAPI 路由层（全部 /internal/ai/** 前缀，内网 API Key 鉴权）
│   │   ├── deps.py                 # 依赖：API Key 校验、current_turn_id、asyncio cancel task map
│   │   ├── chat.py                 # POST /internal/ai/chat/stream、POST /internal/ai/chat/complete
│   │   ├── diary.py                # POST /internal/ai/diary/generate
│   │   ├── memory.py               # POST /internal/ai/memory/recall、POST /internal/ai/memory/embedding
│   │   └── cancel.py               # POST /internal/ai/cancel
│   │
│   ├── core/                       # LangChain / LangGraph 核心组件
│   │   ├── chains/
│   │   │   ├── chat_chain.py       # 对话 Chain：prompt_template → llm → streaming callback
│   │   │   ├── diary_chain.py      # 日记 Chain：messages + 记忆召回 → with_structured_output（pydantic）
│   │   │   ├── summary_chain.py    # 摘要 Chain
│   │   │   ├── memory_extract_chain.py  # 记忆提取 Chain
│   │   │   └── event_extract_chain.py   # 事件提取 Chain（with_structured_output）
│   │   ├── retrievers/
│   │   │   ├── hybrid_retriever.py # 混合召回：DashVector Top20 + MySQL LIKE Top20 → 融合 → Top10
│   │   │   ├── dashvector_retriever.py  # LangChain DashVector 集成（**含 deleted 过滤**，见 1.3 安全边界）
│   │   │   └── keyword_retriever.py     # 关键词召回（关键词抽取 → SQL LIKE/FULLTEXT）
│   │   ├── prompts/                # Prompt 模板（Jinja2，每个 chain 对应一个 .j2 文件）
│   │   │   ├── chat_system.j2      # 对话系统 prompt（含角色设定 + AIGC 标识指令）
│   │   │   ├── diary_system.j2     # 日记系统 prompt
│   │   │   ├── diary_user.j2       # 日记用户 prompt（含 exclude 标记处理）
│   │   │   ├── memory_extract.j2   # 记忆提取 prompt
│   │   │   ├── event_extract.j2    # 事件提取 prompt
│   │   │   └── summary.j2          # 摘要 prompt
│   │   ├── truncation.py           # Token 截断策略：优先级（老消息→摘要→低重要度记忆）
│   │   └── callbacks.py             # LangChain streaming callback（转发 FastAPI SSE）
│   │
│   ├── models/                     # Pydantic 模型（枚举/结构体，与 Java 共享 JSON Schema）
│   │   ├── shared/                 # 从 docs/shared/schemas/ 自动生成（codegen）
│   │   │   ├── message_role.py
│   │   │   ├── diary_status.py
│   │   │   └── audit_status.py
│   │   ├── request/                # 入参 DTO（对应 Java AiChatRequest 等）
│   │   │   ├── chat.py             # ChatStreamRequest / ChatCompleteRequest
│   │   │   ├── diary.py            # DiaryGenerateRequest
│   │   │   ├── memory.py           # MemoryRecallRequest / MemoryEmbeddingRequest
│   │   │   └── cancel.py           # CancelRequest
│   │   └── response/               # 结构化输出模型
│   │       ├── diary_result.py     # DiaryGenerateResult(title, content, mood, events)
│   │       ├── memory_result.py    # MemoryExtractResult(list[Memory])
│   │       ├── event_result.py     # EventExtractResult(list[Event])
│   │       ├── summary_result.py   # SummaryResult(summary_content, key_events, mood)
│   │       └── recall_result.py    # RecallResult(list[RecalledMemory])
│   │
│   ├── kafka/                       # Kafka 消费者 + 生产者
│   │   ├── consumer.py             # 消费 5 个 trigger topic → dispatch → 执行 → 投递 callback
│   │   ├── producer.py             # 生产 ai.result.callback
│   │   └── dispatch.py             # 路由表：task_type → chain + callback 转换
│   │
│   └── infra/                       # 基础设施
│       ├── llm_factory.py          # 模型工厂（境内 LLM：通义/豆包/文心，按配置切换）
│       ├── dashvector_client.py    # DashVector 客户端（封装 upsert/delete/query，含 partition）
│       ├── dashscope_client.py     # DashScope embedding 客户端（text-embedding-v3）
│       └── redis_client.py         # Redis 客户端（从 Java 侧同步的 valid_memory_ids 集合缓存）
│
├── docs/shared/schemas/           # ⚠️ 共享枚举/结构体 JSON Schema（Java/Python 双侧 codegen 用）
│   ├── message_role.json
│   ├── diary_status.json
│   ├── audit_status.json
│   └── exclude_source.json
│
├── requirements.txt                # fastapi / uvicorn / langchain / langchain-dashvector / pydantic / kafka-python / pydashscope
├── Dockerfile
├── docker-compose.yml              # Python + Kafka 本地联调
└── README.md
```

> **Python 侧关键设计决策**（v2.5 冻结）：
> 1. **不连业务库（MySQL）**：所有业务数据（messages、valid_memory_ids、exclude_turn_ids）由 Java 侧组装成 payload 传过来，Python 不反向查库
> 2. **连 Redis（只读）**：Python 侧只读 Java 侧刷新的 `user:valid_memories:{userId}` 集合（软删除过滤），不写 Redis
> 3. **连 DashVector（读写）**：Python 是向量库唯一操作者（LangChain 集成），但安全过滤规则（deleted=0、注销冷静期）必须在 Python 侧 retriever 里完整实现
> 4. **回调不直接写库**：所有 AI 结果经 `ai.result.callback` topic 回传 Java，由 Java 校验后落库
> 5. **取消走 HTTP POST**：Python 侧维护 `Map[turnId, asyncio.Task]`，收到 `/internal/ai/cancel` 后 cancel task（任务完成时从 map 移除）

---

## 四、数据库设计

> **字段命名约定**：所有业务表均含 `id`（BIGINT 自增主键）、`created_at`、`updated_at`、`deleted`。
>
> **软删除约定（单列方案）**：`deleted BIGINT NOT NULL DEFAULT 0` —— **0 表示未删除；大于 0 时，其值就是删除时间戳（Unix 秒）**。
> - 过滤：有效数据 `deleted = 0`，已删除数据 `deleted > 0`
> - **唯一索引一律写成 `(..., deleted)`**：有效行全部为 0，唯一约束照常生效；已删除行按时间戳区分，因此「删除 → 恢复 → 再删除」「注销 → 重新注册 → 再注销」都不会撞唯一键（`TINYINT 0/1` 方案做不到这一点，第二次删除就会直接报唯一键冲突）
> - 删除时间不需要额外字段，直接用 `deleted` 的值（30 天冷静期、回收站超期清理都以它为准）
> - 恢复：把 `deleted` 重置为 0；若此时已存在有效行（例如同一天已有日记），返回业务错误而不是静默覆盖
> - **豁免**：`daily_summary`、`ai_call_log`、`subscribe_record`、`subscribe_push_log`、`async_retry_task`、`export_task`、`content_audit_task`、`admin_audit_log` 等汇总/日志/队列表不做软删除（其中 `admin_audit_log` 合规要求不物理删除，6 个月后冷归档）
> - 备选方案：若团队不接受"时间戳存在 deleted 列"，可改为 `deleted TINYINT` + `deleted_at DATETIME` + 生成列（`IF(deleted = 0, 1, NULL)`）建唯一索引，效果等价
>
> **日切规则**：日记归属日期 `diary_date` 以 **凌晨 04:00** 为日切点。即 00:00-04:00 的对话归属于「前一天」。
>
> **打卡规则**：连续打卡以 diary_date 为基准，补记日记不续卡（避免刷数据）。

### 4.1 用户表 `user`

| 字段 | 类型 | 索引 | 说明 |
|------|------|------|------|
| id | BIGINT PK | - | 主键 |
| openid | VARCHAR(64) | UNIQUE (openid, deleted) | 微信 openid（明文，用于登录匹配） |
| unionid | VARCHAR(64) | INDEX | 微信 unionid（可选） |
| phone_encrypted | VARCHAR(255) | - | 手机号密文（AES 加密） |
| phone_hash | CHAR(64) | UNIQUE (phone_hash, deleted) | 手机号 SHA-256 哈希，用于唯一校验和查找 |
| nickname | VARCHAR(50) | - | 昵称 |
| avatar_url | VARCHAR(255) | - | 头像 |
| gender | TINYINT | - | 性别 0未知 1男 2女 |
| timezone | VARCHAR(32) | - | 时区，默认 Asia/Shanghai |
| ai_daily_quota | INT | - | AI 每日对话配额，默认 50 |
| remind_enabled | TINYINT | idx_remind | 是否开启提醒 0否 1是 |
| remind_time | VARCHAR(10) | idx_remind | 每日提醒时间（HH:mm，**按用户时区**存储） |
| last_login_at | DATETIME | - | 最后登录时间 |
| status | TINYINT | - | 状态 0禁用 1正常 |
| created_at | DATETIME | - | 创建时间 |
| updated_at | DATETIME | - | 更新时间 |
| deleted | BIGINT | uk_openid / uk_phone | 软删除 0未删 / >0 为删除时间戳（秒） |

> **加密策略说明**：openid 本身为微信侧匿名标识，不视为 PII，明文存储用于高效查询。手机号属于 PII，**密文存储 + 哈希索引**：用 SHA-256(phone) 做唯一索引实现去重，查询时先算 hash 定位行再解密密文。
>
> **注销与重新注册**：注销只是把 `deleted` 写成时间戳（>0）。同一 openid 再次登录时会命中 `uk_openid` 的已删除行 —— **不会静默复活**（防止用户以为注销已生效、实际还在被默默取消），而是返回 `40005 账号已注销` + `canRestore=true` + `restore_deadline`，引导用户显式调「撤销注销」链路（走 `POST /account/cancel-request { code }` 二次确认）。超过 30 天冷静期后，该行已被物理清理（见 5.3「物理清除与向量一致性」+ 5.8 数据清理任务②），重新 `login-by-code` 视为新用户，正常新建。
>
> **提醒扫描**：`idx_remind (remind_enabled, remind_time)` 供每分钟的提醒任务使用。跨时区比较必须先按 `timezone` 折算成 UTC 时刻再比，不能直接比 `HH:mm` 字符串（否则 UTC+8 用户的 21:00 和 UTC+0 用户的 13:00 会被当成不同时刻漏推或错推）。

### 4.2 当天时间线表 `chat_session`

> 表名沿用 `chat_session`（历史命名），语义已改为「**一天一条时间线**」。本项目**不做多会话窗口**。

| 字段 | 类型 | 索引 | 说明 |
|------|------|------|------|
| id | BIGINT PK | - | 主键 |
| user_id | BIGINT | uk_user_date | 用户 ID |
| diary_date | DATE | uk_user_date | 归属日期（按 04:00 日切规则计算） |
| title | VARCHAR(100) | - | 时间线标题（由当天首条消息摘要生成，仅用于历史回看列表） |
| last_message_at | DATETIME | - | 最后消息时间 |
| message_count | INT | - | 有效消息数（不含已删除；删除后重算） |
| status | TINYINT | - | 0记录中 1已生成日记（有新消息或被删除/排除消息后回退为 0） |
| created_at | DATETIME | - | 创建时间 |
| updated_at | DATETIME | - | 更新时间 |
| deleted | BIGINT | uk_user_date | 软删除 0未删 / >0 为删除时间戳（秒） |

> **唯一索引**：`UNIQUE KEY uk_user_date (user_id, diary_date, deleted)` —— 一个用户一天恰好一行。
>
> **创建时机**：进入对话页时调 `GET /api/chat/today`，不存在则创建。并发插入用 `INSERT ... ON DUPLICATE KEY UPDATE` 或捕获唯一键冲突后重查，**不要给前端返回 500**。
>
> **跨天行为**：页面视觉连续，数据按 04:00 日切换行。用户熬夜到 04:30 继续聊，04:00 前的消息归昨天、之后的归今天；「昨天」那行由定时任务（04:20）收口生成日记。
>
> **"重新开始"**：不新建窗口。调 `POST /api/chat/context/reset` 清空 Redis 上下文即可，历史消息仍保留可回看，AI 只带当天摘要 + 长期记忆。
>
> **聚合口径**：日记生成**不按本表聚合**，而是按 `chat_message.belong_date` 聚合（见 4.3），这样跨天消息不会丢失。

### 4.3 对话消息表 `chat_message`

| 字段 | 类型 | 索引 | 说明 |
|------|------|------|------|
| id | BIGINT PK | - | 主键 |
| msg_id | VARCHAR(64) | uk_user_msg | 消息唯一 ID：用户消息由前端生成 UUID，**AI 回复由后端生成** |
| session_id | BIGINT | idx_session_created | 所属当天时间线 ID |
| user_id | BIGINT | uk_user_msg | 用户 ID |
| belong_date | DATE | idx_user_belong | 归属日期（`created_at` 按 04:00 日切计算后落库，日记按此聚合） |
| role | VARCHAR(20) | - | 角色 user/assistant/system |
| content | TEXT | FULLTEXT | 消息内容（文本或 ASR 识别结果；用户删除后置空） |
| message_type | VARCHAR(20) | - | 消息类型 text/image/audio |
| media_url | VARCHAR(500) | - | 媒体文件 **objectKey**（图片/语音；用户删除后同步删除 OSS 文件），展示用签名 URL 由后端按需签发 |
| media_duration | INT | - | 语音时长（秒） |
| turn_id | VARCHAR(64) | idx_turn | 轮次 ID（一问一答共用，用于配对与级联回收） |
| tokens | INT | - | 消耗 token 数（仅助手消息） |
| audit_status | TINYINT | - | 审核状态 0未审核 1审核中 2通过 3驳回 |
| audit_trace_id | VARCHAR(100) | - | 审核 trace_id（mediaCheckAsync 用） |
| aigc_marked | TINYINT | - | AI 生成内容是否已添加标识 0否 1是（仅 assistant） |
| exclude_from_diary | TINYINT | - | 不写入日记 0否 1是（用户标记，**不删消息**，可取消） |
| deleted | BIGINT | - | **用户主动删除** 0未删 / >0 为删除时间戳（秒）；正文立即置空 + 媒体删除，不进回收站 |
| created_at | DATETIME | idx_session_created | 创建时间 |
| updated_at | DATETIME | - | 更新时间（ASR 回写 content、audit_status 流转、exclude_from_diary 切换、deleted 写入等都会触发 UPDATE） |

> **索引说明**：
> - `uk_user_msg (user_id, msg_id)`：幂等键**必须带 user_id**，防止用他人的 msg_id 触发幂等而读到别人的消息
> - `idx_user_belong (user_id, belong_date)`：日记生成 / 统计按归属日聚合（避免 `DATE(DATE_SUB(created_at, ...))` 表达式导致索引失效）
> - `idx_session_created (session_id, created_at)`：时间线内按时间倒序查消息
> - `idx_turn (turn_id)`：**非唯一**，同一 turn 对应 user + assistant 两条消息
> - `FULLTEXT(content)`：全文索引（ngram 解析器），用于关键词搜索
>
> **删除语义（重要）**：本表 `deleted > 0`（值为删除时间戳）表示**用户主动删除**，与日记的「回收站 30 天可恢复」是两套机制 —— 消息删除后正文立即清除、媒体文件同步删除、**不提供恢复**；只保留 `id / role / turn_id / 时间 / 审核结论` 等元数据用于一致性核对与内容安全留证（不留原文）。
>
> **不参与计算**：`deleted > 0` 或 `exclude_from_diary = 1` 的消息不进入日记生成、每日摘要与长期记忆提取的输入。

### 4.4 日记表 `diary`

| 字段 | 类型 | 索引 | 说明 |
|------|------|------|------|
| id | BIGINT PK | - | 主键 |
| user_id | BIGINT | uk_user_date | 用户 ID |
| diary_date | DATE | uk_user_date | 日记日期（每个用户每天一篇） |
| title | VARCHAR(200) | - | 日记标题 |
| content | LONGTEXT | FULLTEXT | 日记正文（AI 生成） |
| word_count | INT | - | 字数统计 |
| mood | VARCHAR(50) | - | 心情标签 |
| weather | VARCHAR(50) | - | 天气 |
| raw_transcript | LONGTEXT | - | 原始对话记录 JSON（按 belong_date 聚合，含跨天会话的凌晨部分） |
| generate_type | TINYINT | - | 生成方式 0手动 1自动 |
| status | TINYINT | - | 状态 0生成中 1成功 2失败 3需重新生成（三种触发：①当天消息被删除 ②被标记「不进日记」 ③日记生成后用户继续聊天产生新消息） |
| generated_at | DATETIME | - | **AI 生成完成时间**（仅 status=1 成功时有值，覆盖重生成时更新）—— 用于判断"日记生成后是否又产生新消息"（chat_message.created_at > diary.generated_at 即视为过期触发源），避免用 updated_at 被编辑日记污染；**生成任务完成回写时也用它做二次校验**（生成期间到达的新消息会让 status 写成 3 而非 1，见 5.1 状态机分支） |
| version | INT | - | 乐观锁版本号（离线编辑同步冲突检测，默认 0） |
| is_public | TINYINT | - | 是否公开 0否 1是（预留字段，当前版本仅本地使用） |
| created_at | DATETIME | - | 创建时间 |
| updated_at | DATETIME | - | 更新时间 |
| deleted | BIGINT | uk_user_date | 软删除 0未删 / >0 为删除时间戳（秒） |

> **唯一索引**：`UNIQUE KEY uk_user_date (user_id, diary_date, deleted)` — 软删除后可再次新建；再次删除也不会撞键（靠时间戳区分）。
>
> **重试与覆盖规则**：`uk_user_date` 只约束「每个用户每天一行」，不约束「一行被覆盖多少次」。因此重试**永远 UPDATE 原行**，绝不 INSERT 新行。撞键后的**判断顺序**（避免 727 行"撞键即覆盖"的歧义）：
> 1. 先 `INSERT` 占位行（`status=0 生成中`）；成功 → 正常生成
> 2. 撞唯一键 → 先 `SELECT` 读该行 `status`
>    - `status=1 成功` 且无重生成触发（未被置为 3）→ 返回 `40043 今日日记已存在`（避免正常用户误操作重复生成）
>    - `status=0 生成中 / 2 失败 / 3 需重新生成` → 直接 `UPDATE` 进入重试/覆盖（覆盖后 `status` 回到 0）
>    - `status=3 需重新生成`（已被触发但用户尚未操作）→ 同上，自动任务或手动确认都可覆盖
>
> **重新生成**：以下三种触发均把 `diary.status` 置为 **3 需重新生成**，并在对话页/日记详情提示"当天记录有变动，可重新生成"；用户确认后走 `POST /api/diaries/{id}/regenerate` **覆盖原行**（不新建记录）：
> 1. 当天消息被**删除**（chat_session.status 同步回退为 0）
> 2. 当天消息被标记**「不进日记」**（chat_session.status 不变）
> 3. 日记已生成后用户继续在该 session 发新消息（chat_session.status 同步回退为 0）
>
> 用户熬夜跨过 04:00 继续聊天，新消息归"今天"的新行，不影响"昨天"已生成的日记。

### 4.5 日记事件表 `diary_event`

| 字段 | 类型 | 索引 | 说明 |
|------|------|------|------|
| id | BIGINT PK | - | 主键 |
| diary_id | BIGINT | idx_diary_id | 日记 ID |
| user_id | BIGINT | idx_user_date | 用户 ID |
| source_turn_id | VARCHAR(64) | idx_source_turn | 来源轮次 ID（用户删除消息时按此精确回收事件） |
| event_type | VARCHAR(50) | - | 事件类型 |
| event_name | VARCHAR(200) | - | 事件名称 |
| event_time | DATETIME | - | 事件时间（可空） |
| event_date | DATE | idx_user_date | 事件日期（冗余字段，用于筛选；**不可空**：无法确定 event_time 时回填 belong_date，保证日期范围查询不漏数据） |
| event_location | VARCHAR(200) | - | 事件地点 |
| people_involved | JSON | - | 涉及人物（JSON 数组） |
| emotion | VARCHAR(50) | - | 情感倾向 |
| summary | VARCHAR(500) | - | 事件摘要 |
| created_at | DATETIME | - | 创建时间 |
| deleted | BIGINT | - | 软删除 0未删 / >0 为删除时间戳（秒） |

> **索引**：`idx_user_date (user_id, event_date)` — 按用户+日期范围查事件；`idx_source_turn (source_turn_id)` — 消息删除时的级联回收。

### 4.6 用户记忆表 `user_memory`

| 字段 | 类型 | 索引 | 说明 |
|------|------|------|------|
| id | BIGINT PK | - | 主键 |
| user_id | BIGINT | idx_user_type | 用户 ID |
| memory_type | VARCHAR(30) | idx_user_type | person/preference/fact/event/other |
| content | TEXT | - | 记忆内容 |
| importance | TINYINT | - | 重要程度 1-5 |
| source | VARCHAR(100) | - | 来源（session_id / 手动 / 系统提取） |
| source_msg_id | VARCHAR(64) | idx_source_msg | 来源消息 ID（用户删除消息时按此回收该条记忆） |
| embedding_id | VARCHAR(64) | idx_embedding | 向量库主键（= 本表 id，便于级联删除与对账） |
| embedding_status | TINYINT | - | 向量状态 0待写入 1已写入 2失败（失败进重建任务） |
| embedding_model | VARCHAR(50) | - | 生成向量所用模型（换模型/换维度需全量重建） |
| related_entities | JSON | - | 关联实体（JSON 数组） |
| last_recalled_at | DATETIME | - | 最后被召回时间 |
| recall_count | INT | - | 被召回次数 |
| created_at | DATETIME | - | 创建时间 |
| updated_at | DATETIME | - | 更新时间 |
| deleted | BIGINT | - | 软删除 0未删 / >0 为删除时间戳（秒） |

> **级联说明**：`source_msg_id` 是消息删除时的回收依据；由某轮对话提取的记忆若定位不到来源（历史数据），则按 `source` 中的 session_id 做整会话兜底处理。
>
> **向量一致性**（三联动缺一不可）：
> 1. **写入**：记忆写入 MySQL 后异步写 DashVector，`embedding_status` 记录进度
> 2. **删除**：用户删除记忆/删除消息触发级联删除时，**必须同时做三件事**：① MySQL 置 `deleted > 0` ② 删除 DashVector 中同 ID 向量 ③ 把 `embedding_status` 置回 **0**（待重建）—— 只做前两步会导致"向量已删但 status=1"，重建任务挑 `embedding_status != 1` 永远补不上，该条记忆从此召回永久降级
> 3. **对账**：向量对账任务（见 5.8）定期比对 MySQL 与向量库的 ID 差集并修复。**有效集合口径**：MySQL 侧只算 `deleted = 0` 且用户未处于注销冷静期（排除 user 表 `deleted > 0`）的记忆 —— 这样软删除记忆的向量不会被对账"复活"，注销冷静期内的记忆向量也不会被对账误删

### 4.7 每日摘要表 `daily_summary`

| 字段 | 类型 | 索引 | 说明 |
|------|------|------|------|
| id | BIGINT PK | - | 主键 |
| user_id | BIGINT | uk_user_date | 用户 ID |
| summary_date | DATE | uk_user_date | 摘要日期 |
| summary_content | TEXT | - | 当日对话摘要 |
| key_events | JSON | - | 关键事件列表（JSON 数组） |
| mood_overall | VARCHAR(50) | - | 整体情绪 |
| recalc_status | TINYINT | idx_recalc | 0 正常 / 1 待重算（当天消息被删除/排除后置为 1，补偿任务重算后改回 0） |
| created_at | DATETIME | - | 创建时间 |
| updated_at | DATETIME | - | 更新时间 |

> **保留策略**：永久保留（不做 7 天清理）。7 天是中期记忆**召回窗口**的概念，不是删除。摘要用于：① 日记生成参考 ② 统计分析 ③ 用户回看。
>
> **重算触发与闭环**：当天消息被删除或标记「不进日记」后，将该用户该日期的 `daily_summary.recalc_status` 置为 **1**；「每日摘要生成」任务（见 5.8）除了正常生成昨日摘要，还要扫描 `recalc_status=1` 的行并重新生成后覆盖原行（同时将 `recalc_status` 置回 0）。**不得**在消息删除时直接 DELETE 摘要行 —— 覆盖更高效，也保留了审计痕迹。
>
> **UPDATE 影响 0 行属正常**：若当天摘要行**还没生成**（摘要任务 04:10 才生成昨日，用户当天操作时该行尚不存在），级联 UPDATE `recalc_status` 会影响 0 行 —— 这是预期行为，**不需要 INSERT 占位**，等摘要任务正常生成时即可。

### 4.8 AI 调用记录表 `ai_call_log`

| 字段 | 类型 | 索引 | 说明 |
|------|------|------|------|
| id | BIGINT PK | - | 主键 |
| user_id | BIGINT | idx_user_created | 用户 ID |
| session_id | BIGINT | - | 当天时间线 ID |
| call_type | VARCHAR(30) | - | chat/extract/summary/memory/diary_gen/**embedding** |
| model | VARCHAR(50) | - | 使用的模型名称 |
| prompt_tokens | INT | - | 输入 token |
| completion_tokens | INT | - | 输出 token |
| total_tokens | INT | - | 总 token |
| cost | DECIMAL(10,6) | - | 费用（元） |
| status | TINYINT | - | 0成功 1失败 |
| error_msg | VARCHAR(500) | - | 错误信息 |
| duration_ms | INT | - | 耗时 |
| created_at | DATETIME | idx_user_created | 创建时间 |

> **说明**：无软删除，按 `created_at` 做月分区或定期归档。

### 4.9 订阅消息记录表 `subscribe_record`

| 字段 | 类型 | 索引 | 说明 |
|------|------|------|------|
| id | BIGINT PK | - | 主键 |
| user_id | BIGINT | uk_user_template | 用户 ID |
| template_id | VARCHAR(100) | uk_user_template | 订阅消息模板 ID |
| quota | INT | - | 剩余可推送条数（一次性订阅每授权 1 次 = 1 条） |
| total_authorized | INT | - | 累计授权次数 |
| total_pushed | INT | - | 累计推送成功次数 |
| last_authorized_at | DATETIME | - | 最后授权时间 |
| last_pushed_at | DATETIME | - | 最后推送时间 |
| created_at | DATETIME | - | 创建时间 |
| updated_at | DATETIME | - | 更新时间 |

> **唯一索引**：`UNIQUE KEY uk_user_template (user_id, template_id)` —— 额度必须落在唯一一行上，否则并发授权会产生重复行、`quota` 扣减互相覆盖。
>
> **一次性订阅模型**：用户每授权一次，quota +1；每次推送成功，quota -1；quota = 0 时不再推送，需引导用户重新授权。额度扣减用 `UPDATE ... SET quota = quota - 1 WHERE user_id=? AND template_id=? AND quota > 0` 保证原子性。

### 4.10 订阅消息推送日志表 `subscribe_push_log`

| 字段 | 类型 | 索引 | 说明 |
|------|------|------|------|
| id | BIGINT PK | - | 主键 |
| user_id | BIGINT | uk_push_once | 用户 ID |
| template_id | VARCHAR(100) | uk_push_once | 模板 ID |
| push_date | DATE | uk_push_once | 推送日期 |
| status | TINYINT | - | 0成功 1失败 2用户拒收 |
| error_msg | VARCHAR(500) | - | 错误信息 |
| wx_msg_id | VARCHAR(100) | - | 微信返回 msg_id |
| created_at | DATETIME | idx_date | 创建时间 |

> **唯一索引**：`UNIQUE KEY uk_push_once (user_id, template_id, push_date)` —— **每日每模板只允许一条记录**，这是"不重复推送"的最后一道闸门。多实例分片扫描 + 任务重试都可能重复触发，先 `INSERT` 占位（捕获唯一键冲突即视为已推过）再调用微信接口，可彻底避免用户收到两条相同提醒。

### 4.11 异步任务表 `async_retry_task`

> 表名沿用 `async_retry_task`（历史命名），现在它是**所有异步任务的状态机 + 重试队列**，不只是"失败重试"。

| 字段 | 类型 | 索引 | 说明 |
|------|------|------|------|
| id | BIGINT PK | - | 主键 |
| task_type | VARCHAR(50) | idx_status_type | 任务类型 event_extract / asr / diary_gen / memory_extract / memory_embedding / export / push / media_cleanup / audit_rescan / audit_log_compensate |
| biz_id | VARCHAR(64) | - | 业务 ID（如 message_id / session_id） |
| payload | TEXT | - | 任务参数（JSON，只放 ID 与小字段，**禁止塞图片/音频二进制**） |
| status | TINYINT | idx_status_type | 0待处理 1处理中 2成功 3失败 |
| retry_count | TINYINT | - | 已重试次数 |
| max_retry | TINYINT | - | 最大重试次数（默认 3） |
| next_retry_at | DATETIME | idx_next_retry | 下次重试时间（指数退避） |
| locked_by | VARCHAR(64) | idx_lock | 抢占者标识（`实例ID:线程`），防止多实例重复执行 |
| lock_until | DATETIME | idx_lock | 锁到期时间（= 抢占时刻 + 任务超时 × 2），到期可被重新抢占，避免实例宕机后任务永久卡在"处理中" |
| version | INT | - | 乐观锁版本号（状态流转用） |
| error_msg | TEXT | - | 最后失败信息 |
| created_at | DATETIME | - | 创建时间 |
| updated_at | DATETIME | - | 更新时间 |

> **用途（Kafka 时代的定位）**：本表是异步任务的**唯一状态机与最终一致性兜底**，Kafka 只负责"尽快触发"。
> - 生产者：① 写本表 `status=0` → ② 发 Kafka（key = userId）→ ③ 消费者处理成功后置 `status=2`
> - 发 Kafka 失败、或写表后进程崩溃：任务仍是 `status=0`，由「异步任务重试」定时任务捞起 → **不丢任务**
> - 消费幂等：消费前执行 `UPDATE ... SET status=1, locked_by=?, lock_until=? WHERE id=? AND status=0`，**受影响行数为 0 说明已被处理过 → 直接 ack 跳过**
> - 消费失败不阻塞分区：重试 2 次仍失败则 `status=3` 并投递到死信主题（DLT）；长退避重试交给定时任务（`next_retry_at`），不要用 Kafka 自身重试把分区卡死
> - 定时扫描与 Kafka 消费**永远并存**，Kafka 挂了系统只是变慢，不会停止工作

### 4.12 导出任务表 `export_task`

| 字段 | 类型 | 索引 | 说明 |
|------|------|------|------|
| id | BIGINT PK | - | 主键 |
| task_id | VARCHAR(64) | UNIQUE | 任务唯一 ID（返回给前端轮询，避免暴露自增 ID） |
| user_id | BIGINT | idx_user_status | 用户 ID |
| export_type | VARCHAR(30) | - | diary_image / diary_pdf / diary_text / full_data |
| biz_id | BIGINT | - | 业务 ID（单篇导出为 diary_id，全量导出为空） |
| status | TINYINT | idx_user_status | 0排队 1生成中 2成功 3失败 |
| file_url | VARCHAR(500) | - | 生成文件路径（**OSS 私有**，下载需后端签发临时 URL） |
| file_size | INT | - | 文件大小（字节） |
| expire_at | DATETIME | - | 文件过期时间（默认 7 天，到期由清理任务删除 OSS 文件与记录） |
| error_msg | VARCHAR(500) | - | 失败原因 |
| created_at | DATETIME | - | 创建时间 |
| updated_at | DATETIME | - | 更新时间 |

> **并发保护**：同一用户同时只允许 1 个 `status IN (0,1)` 的任务（建唯一约束或加 Redis 锁），避免用户连点生成一堆大文件。
>
> **不做软删除**：属于任务表，按 `expire_at` 物理清理。

### 4.13 内容审核工单表 `content_audit_task`

> 统一承载「AI 输出复审」「图片异步审核回调」「用户举报」「人工抽检」四类工单，运营端只维护一个队列。

| 字段 | 类型 | 索引 | 说明 |
|------|------|------|------|
| id | BIGINT PK | - | 主键 |
| source | VARCHAR(30) | idx_status_source | ai_output / media_check / user_report / manual |
| biz_type | VARCHAR(30) | - | chat_message / diary / diary_event / nickname / avatar / user |
| biz_id | BIGINT | - | 业务 ID（指向对应表主键） |
| risk_level | TINYINT | - | 风险等级 1低 2中 3高（来自微信 suggest/label 或举报原因） |
| risk_label | VARCHAR(50) | - | 风险标签（微信返回的 label，如 20001 广告等） |
| reason_code | VARCHAR(30) | - | 举报原因码（仅 source=user_report） |
| description | VARCHAR(500) | - | 用户补充说明（仅举报） |
| reporter_user_id | BIGINT | - | 举报人（仅举报） |
| status | TINYINT | idx_status_source | 0待处理 1处理中 2已处理 3已忽略 |
| handle_action | VARCHAR(30) | - | pass / block / hide / delete_content / ban_user / warn_user |
| handler_id | BIGINT | - | 处理人（admin_user.id） |
| handled_at | DATETIME | - | 处理时间 |
| created_at | DATETIME | - | 创建时间 |
| updated_at | DATETIME | - | 更新时间 |

> **不存原文**：工单只存业务 ID 与风险结论，正文通过 `biz_id` 回查（保证删除后工单里也不残留内容）。
>
> **不做软删除**：属于队列/日志表，按 `status` 流转，超期归档。

### 4.14 后台账号表 `admin_user`

> **与小程序用户完全隔离**：不复用 `user` 表，避免"能登录小程序即可尝试后台接口"的风险。

| 字段 | 类型 | 索引 | 说明 |
|------|------|------|------|
| id | BIGINT PK | - | 主键 |
| username | VARCHAR(50) | UNIQUE (username, deleted) | 登录名 |
| password_hash | VARCHAR(100) | - | 密码哈希（BCrypt，**不存明文**） |
| real_name | VARCHAR(50) | - | 姓名 |
| role | VARCHAR(30) | - | super_admin / auditor / operator / viewer |
| status | TINYINT | - | 0禁用 1正常 |
| last_login_at | DATETIME | - | 最后登录时间 |
| last_login_ip | VARCHAR(64) | - | 最后登录 IP（审计用） |
| mfa_enabled | TINYINT | - | 是否启用二次验证（可选） |
| created_at | DATETIME | - | 创建时间 |
| updated_at | DATETIME | - | 更新时间 |
| deleted | BIGINT | uk_username | 软删除 0未删 / >0 为删除时间戳（秒） |

> **权限模型**：`super_admin`（全部）、`auditor`（只读内容 + 处理工单）、`operator`（配置/配额/公告）、`viewer`（只读报表）。
>
> **安全要求**：后台使用**独立 JWT（不同密钥）**+ IP 白名单/VPN + 登录失败锁定；所有后台写操作记审计日志（谁、何时、对哪条数据做了什么）。

### 4.15 后台审计日志表 `admin_audit_log`

> **合规必备**：《网络安全法》第 21 条要求留存网络日志不少于 6 个月；《生成式 AI 服务管理暂行办法》要求可追溯。所有后台账号的写操作（增/删/改/审核结论/封禁/配置变更）必须落此表，**不可篡改、不可物理删除**（到期归档后可冷存储）。

| 字段 | 类型 | 索引 | 说明 |
|------|------|------|------|
| id | BIGINT PK | - | 主键 |
| admin_id | BIGINT | idx_admin_time | 操作人 `admin_user.id` |
| admin_username | VARCHAR(50) | - | 操作人登录名（冗余，防 admin_user 被删后无法追溯） |
| action | VARCHAR(50) | idx_action | 操作类型：login / logout / create / update / delete / audit_pass / audit_block / ban_user / unban_user / config_change / quota_adjust / data_export |
| target_type | VARCHAR(30) | idx_target | 操作对象类型：admin_user / content_audit_task / diary / chat_session / user / ai_config / subscribe_record / export_task |
| target_id | VARCHAR(50) | idx_target | 操作对象主键（可能是复合 ID 或 UUID，用 VARCHAR 兼容） |
| before_snapshot | JSON | - | 变更前快照（仅 update/delete 时存，**脱敏敏感字段**如手机号/密码/Token 用 `***` 替换） |
| after_snapshot | JSON | - | 变更后快照（仅 create/update 时存，脱敏同上） |
| reason | VARCHAR(200) | - | 操作原因（封禁理由/配置变更说明/审核结论备注） |
| ip | VARCHAR(64) | idx_ip | 操作来源 IP |
| user_agent | VARCHAR(500) | - | 操作来源 UA（审计用，不做分析） |
| result | TINYINT | - | 0成功 1失败（含失败码 `err_code`） |
| err_code | VARCHAR(30) | - | 失败时的错误码（便于回溯） |
| created_at | DATETIME | idx_admin_time | 操作时间 |

> **存储与清理**：
> - **不做软删除、不做物理删除**（合规要求留存 ≥6 个月）
> - 超过 6 个月的记录迁移到冷存储（OSS / 归档库），MySQL 只保留热数据；冷存储仍可查询（运营后台支持跨存储搜索）
> - **不存敏感字段明文**：before_snapshot / after_snapshot 里的手机号、邮箱、密码哈希、access_token 一律用 `***` 替换
> - 写入策略：审计日志**同步写但独立事务**（`@Transactional(propagation = REQUIRES_NEW)`），写成功不阻塞主流程，写失败**不回滚主操作**（合规要求"可追溯"而非"绝对不丢"），但必须**立即告警**（钉钉/短信）+ 补偿队列重写。
>   - **补偿落点**：审计写失败时，先把操作参数（admin_id / action / target_type / target_id / before_snapshot / after_snapshot / reason / ip / user_agent / result）写入 `async_retry_task`（`task_type=audit_log_compensate`，`payload=JSON`，`max_retry=3`），再返回。异步任务重试时重建快照后补写 admin_audit_log。这样即使进程重启、Redis 丢了，补偿队列仍在 DB 里，不会真丢
>
> **查询与导出**：运营后台提供审计日志查询页（按操作人 / 操作类型 / 对象 / 时间范围 / IP 过滤），并支持导出为 CSV / Excel（导出本身也记一条 audit_log，action=`data_export`）。

---

## 五、核心模块设计

### 5.1 互动式记录模块

#### 功能清单

- **AI 记忆系统**（三层记忆）
  - 即时上下文：Redis 缓存当天时间线最近 20 轮消息（24h TTL）
  - 中期记忆：daily_summary 每日摘要（永久存储，召回窗口默认 7 天）
  - 长期记忆：user_memory 用户画像（人物/偏好/事实/事件，永久存储）+ DashVector 向量
  - 记忆召回：混合召回（向量 Top20 + 关键词 Top20 → 融合 → Top10，见 7.2）
  - 记忆提取：每日定时从昨日对话中提取新的长期记忆，写入 MySQL 后**异步补写向量**
  - 向量一致性：删除记忆/删除消息时同步删除向量；每日对账修复差集

- **事件自动提取**
  - 触发时机：每轮对话结束后投递异步任务（写入 async_retry_task 表）
  - 提取方式：大模型 Function Calling 或 JSON 模式输出，含 Schema 校验
  - 失败重试：指数退避，最多 3 次；仍失败进入待人工处理队列
  - 批量优化：同一用户短时间内多轮对话合并提取，节省 token

- **对话流式响应**
  - 流式输出：SSE（Server-Sent Events）
  - 小程序端实现：`wx.request({enableChunked: true})` + `RequestTask.onChunkReceived` 手动解析 SSE 分片
  - 断流续传：用 `msgId` 调 `GET /api/chat/messages/{msgId}` 拉取最终完整结果（网络中断/小程序切后台恢复）

- **多媒体消息**
  - 图片：前端选图 → 压缩 → OSS 直传 → 发送消息（media_url）→ 可选 AI 图片理解
  - 语音：录音（aac/mp3）→ OSS 直传 → 发送消息 → 异步 ASR 识别 → 回写 content

- **消息治理（用户可控）**
  - 删除单条消息：长按消息 → 删除 → 正文立即清除 + 媒体文件删除 + 下游级联回收（见下）
  - 不进日记：长按消息 → 「不写入日记」→ 只影响日记/摘要/记忆的输入，消息本身保留（可取消）
  - 取消生成：流式生成中点「停止」→ 结束流式，已生成片段保留
  - 清空上下文：`POST /api/chat/context/reset` 只清 Redis 上下文、不删消息（**替代"新建会话窗口"**）

#### 核心流程（文字消息）

```
用户输入消息
    ↓
前端生成 msg_id（UUID，幂等键）
    ↓
前端本地敏感词粗筛（platform/wechat/security.js）
    ↓
调用 /chat/send 接口（携带 msg_id + turn_id）
    ↓
后端：JWT 校验 + 越权校验
    ↓
后端：幂等校验（msg_id 唯一索引，重复则直接返回已有消息）
    ↓
后端：限流检查（用户日配额 + 并发数）
    ↓
后端：内容安全审核（微信 msgSecCheck，同步）
    ├─ 违规 → 返回错误码，内容不入库
    └─ 通过 → 继续
    ↓
保存用户消息（文本：audit_status=2 通过；图片/语音：audit_status=1 审核中，见 5.4 流转表；均写入 belong_date）
    ↓
更新 Redis 对话上下文
    ↓
【⚠️ v2.5 重构：Java 不再直接调 LlmClient，改调 Python AI 服务】
    ↓
组装 AiChatRequest payload（Java 侧负责：业务前置 + 数据组装）：
  - messages: 当天有效消息列表（含 role/content/turn_id）
  - valid_memory_ids: 从 Redis 缓存取 `user:valid_memories:{userId}`（Python 侧还要二次过滤 deleted=0）
  - exclude_turn_ids: 当天已标记 exclude_from_diary=1 的 turn_id（Python 侧组装日记/事件时跳过）
  - current_turn_id: 当前轮次 turn_id
    ↓
调 AiProxyService.chatStream() → 转发 /internal/ai/chat/stream（Python LangChain 侧：召回→截断→Prompt→流式生成→SSE 回传）
    ↓
Java WebClient 接收 Python SSE → 转发给小程序（帧格式见 6.2）；**取消链路**：Java 调 /internal/ai/cancel
    ↓
流式结束 → 保存 AI 回复消息（audit_status=未审核 + aigc_marked=1）+ 更新 Redis 上下文
    ↓
【状态机分支：日记已生成后继续聊天】
    ├─ 当天日记已生成（diary.status=1）→ chat_session.status 回退为 0 + diary.status 置为 3（需重新生成）
    │  → 后续异步任务照常执行，前端在对话页提示「当天记录有变动，可重新生成日记」
    ├─ 当天日记正在生成（diary.status=0）→ **不立即改状态**（避免被正在进行的生成覆盖回 1）
    │  → 生成任务完成回写时做二次校验：按"生成开始时间"查 `created_at > 生成开始时间` 的有效消息
    │     有 → 写 status=3（本次结果已过时，提示可重新生成）
    │     无 → 写 status=1 + generated_at=完成时刻
    │  （生成开始时间由生成任务启动时写入 `async_retry_task.payload.startedAt`，无需给 diary 加字段）
    └─ 当天日记未生成（无行）/ 已标记为 3 → 不额外变更状态
    ↓
记录 ai_call_log（token/费用/耗时）
    ↓
投递异步任务：
  1. AI 生成内容复审（msgSecCheck 异步，失败则标记删除+替换提示语）
  2. 事件提取
  3. 对话摘要更新（每 N 轮或每 Y 分钟）
```

> **流式与审核策略**：用户输入 **先审后发**（同步 msgSecCheck，阻断式）；AI 输出 **先发后审**（流式直接出 + 异步复审 + 违规召回/打码）。原因：① AI 输出的违规风险相对用户输入低 ② 流式体验是核心产品价值，不能因审核阻断体验 ③ 违规后可撤回（前端删除该消息 + 替换为兜底话术）。
>
> **msgSecCheck 不可用时的策略（fail-close）**：微信 msgSecCheck 5xx/超时/返回异常时，**对"先审后发"场景（用户输入文字/昵称/日记编辑）一律拦截**，返回 `50010` + 降级提示「内容审核服务暂时不可用，请稍后再试」。绝不 fail-open（放行未经审核的用户输入）—— 日记场景 AIGC 内容安全合规风险远大于短暂不可用，fail-open 会把用户送上合规红线。AI 输出的异步复审若 msgSecCheck 不可用，**暂不做违规召回**（已流式出了就先保留），但要记录异常并告警，等微信接口恢复后补扫一遍"审核中"状态的消息。

#### 语音消息流程

```
用户按住录音（VoiceRecorder 组件）
    ↓
RecorderManager.start() → 录音中（aac 格式）
    ↓
松手结束 → 获得 tempFilePath + 时长
    ↓
请求 /media/oss-policy 获取直传签名
    ↓
wx.uploadFile 直传 OSS
    ↓
返回 objectKey → 调用 /chat/send（message_type=audio, media_url=objectKey, media_duration=xxx）
    ↓
后端：同上审核 + 保存消息（content 初始为 "[语音]"）
    ↓
投递 ASR 异步任务（写入 async_retry_task）
    ↓
ASR 服务识别（可接入云端 ASR 或端侧同声传译插件结果回传）
    ↓
ASR 结果回写 chat_message.content
    ↓
（可选）继续走 AI 对话流程（如果用户发的是纯语音提问）
    ↓
前端下次拉取消息列表 / 轮询 / 重进对话页时看到文字
```

> **端侧 ASR 备选方案**：使用微信同声传译插件（WechatSI）在端侧直接识别，将文本连同语音一起发送。优点：实时、省后端成本；缺点：需插件资质、端侧准确率略低、iOS/Android 一致性需测试。**第一版（Phase 3）用云端 ASR，后期可做端侧兜底**。

#### 消息删除流程（级联一致性）

```
用户长按消息 → 选择「删除单条」
    ↓
前端二次确认：「该条记录将从对话中移除，且无法恢复」
    ↓
若该消息正在流式生成中 → 直接拒绝（错误码 40044），提示「生成中，请先停止生成」
    ↓
DELETE /api/chat/messages/{msgId}
    ↓
后端校验归属（user_id 必须匹配，否则 40003）
    ↓
1. content 置空 + deleted=当前时间戳（秒）
2. 对应 OSS 媒体文件删除（异步任务，失败进 async_retry_task）
3. 重建 Redis 上下文：按当天剩余有效消息重放（不做定点剔除，更可靠）
4. 级联回收下游产物：
   - diary_event：按 source_turn_id **软删**该轮提取的事件（deleted 置时间戳），同时触发重生成过滤（见下方语义泄漏修复）
   - user_memory：按 source_msg_id **软删**该轮产生的长期记忆（deleted 置时间戳）+ **同步删除 DashVector 中同 ID 向量**（见 4.6 向量一致性三联动）
   - daily_summary：当天摘要 `recalc_status = 1`（待重算，补偿任务覆盖）
   - Redis 召回缓存：清理该用户的记忆召回缓存
5. chat_session：message_count 重算，status 回退为 0（记录中）
6. 若当天日记已生成 → diary.status = 3（需重新生成）
    ↓
返回 { needRegenerateDiary: true/false }
    ↓
前端：从列表移除该消息；若 needRegenerateDiary=true，提示「当天记录有变动，可重新生成日记」
```

> **「不进日记」流程**：`POST /api/chat/messages/{msgId}/exclude-from-diary`。与删除的区别是**保留消息本身**（用户仍可回看），只把它从日记、摘要、记忆提取的输入中排除；同时把当天 `diary.status` 置为 3、`daily_summary.recalc_status` 置为 1（**与删除流程一致，摘要也必须重算**，否则被排除的内容会留在已生成的摘要里）。
>
> > **⚠️ 语义泄漏修复**：exclude_from_diary 只标记消息排除，**但已提取的 diary_event / user_memory 不会自动消失**——而日记重新生成时 Prompt 会把 diary_event 当「已提取事件」喂给模型，导致被排除的内容通过事件表重新进入日记，与"不进日记"承诺矛盾。修复：
> > 1. **exclude 时同步软删该轮事件**：按 `source_turn_id` 把 `diary_event` 表对应行的 `deleted` 置为时间戳（**不删 user_memory**——长期记忆是画像级的，一条消息排除不应影响已形成的记忆）
> > 2. **重生成时按 turn_id 过滤**：日记生成 Prompt 组装时，取事件要排除"属于被排除/删除 turn"的行。**不要用 `NOT IN` 子查询** —— `chat_message.turn_id` 与 `diary_event.source_turn_id` 都可能为 NULL，`NOT IN` 遇到 NULL 会整体求值为 NULL，导致（a）子查询里出现 NULL 时**所有事件被静默丢弃**、（b）用户手动增删改的事件（`source_turn_id` 为空）**永远进不了日记**。正确写法用相关子查询 + 显式保留手动事件：
> > ```sql
> > SELECT * FROM diary_event e
> > WHERE e.deleted = 0 AND e.diary_id = ?
> >   AND ( e.source_turn_id IS NULL              -- 手动事件：始终保留
> >         OR NOT EXISTS (
> >              SELECT 1 FROM chat_message m
> >              WHERE m.turn_id = e.source_turn_id
> >                AND m.user_id = ? AND m.belong_date = ?
> >                AND (m.exclude_from_diary = 1 OR m.deleted > 0) ) )
> > ```
> > 3. **include 时同步恢复事件**：取消排除后，按 `source_turn_id` 把 diary_event 的 deleted 置回 0（见上方 include-in-diary 流程）
>
> **「取消不进日记」流程**：`POST /api/chat/messages/{msgId}/include-in-diary`（反向操作）。恢复后：
> - 该消息重新进入日记/摘要/记忆提取的输入
> - 该消息对应的 diary_event（如果之前因 exclude 被软删）同步恢复 deleted=0（见下方"不进日记语义泄漏"修复）
> - 当天 `daily_summary.recalc_status` 重新置为 1（反向取消也会让摘要过期，补偿任务覆盖时自动刷新）
> - `diary.status` **不一定**恢复为 1：需要同时检查**三重触发源**（三个条件**全不满足**才能回退为 1）：
>   1. **生成后有没有被删除的消息**：`SELECT COUNT(*) FROM chat_message WHERE user_id=? AND belong_date=? AND deleted > 0 AND deleted > UNIX_TIMESTAMP((SELECT generated_at FROM diary WHERE user_id=? AND diary_date=? AND deleted=0))` —— >0 则保持 3
>   2. **生成后有没有被排除的消息**：`SELECT COUNT(*) FROM chat_message WHERE user_id=? AND belong_date=? AND exclude_from_diary = 1 AND deleted = 0 AND updated_at > (SELECT generated_at FROM diary WHERE user_id=? AND diary_date=? AND deleted=0)` —— >0 则保持 3
>   3. **生成后有没有新消息**：`SELECT COUNT(*) FROM chat_message WHERE user_id=? AND belong_date=? AND deleted = 0 AND created_at > (SELECT generated_at FROM diary WHERE user_id=? AND diary_date=? AND deleted=0)` —— >0 则保持 3
>
>   **三条都必须与 `diary.generated_at` 比较（相对条件）**，不能用"当天有没有被删/被排除的消息"这类绝对条件 —— 否则用户删过一条消息并**已重新生成**之后，该删除会被永远当成待处理触发源，status 卡在 3，回退为 1 的分支再也不会生效。
>   - 第 1 条用 `deleted` 字段本身（秒级时间戳）与 `UNIX_TIMESTAMP(generated_at)` 比较，天然可用
>   - 第 2 条用 `updated_at`（exclude 切换会更新该字段，见 4.3）
>   - `generated_at` 为 NULL（从未成功生成）时三条查询都返回 0，属良性：此时状态本来也不会是 3
>   - 只有三重 COUNT 全 = 0，才把 diary.status 从 3 回退为 1；否则保持 3 等待用户一次性确认重新生成
> - **本操作不修改 chat_session.status**（chat_session.status 由删除/发新消息/日记生成时统一管理，取消排除不影响）
>
> **语义边界（必须对用户明示）**：删除 = 从对话移除 + 事件/记忆删除 + 当天摘要重算；**已生成的日记正文是 AI 改写文本，无法精确回溯**，只能通过「重新生成」覆盖。因此产品文案不能承诺"日记里一定不再包含该信息"，除非用户执行重新生成。
>
> **合规留证**：内容安全违规类的删除，保留审核结论（`audit_status`/`audit_trace_id`）与内容 hash，不保留原文；`ai_call_log` 本就不存 prompt 原文，无需额外处理。

### 5.2 日记记录追踪模块

#### 功能清单

- **日记生成**
  - 手动生成：对话页点击「生成今日日记」
  - 自动生成：每日 04:20（**晚于 04:00 日切点**）自动生成昨日日记
  - 聚合口径：按 `chat_message.belong_date` 聚合当天所有有效消息 —— 不按会话聚合，跨天会话的凌晨部分不会丢
  - 生成流程：异步任务（async_retry_task），状态：生成中 → 成功/失败
  - 重新生成：**三种触发**均置为「需重新生成」：①当天消息被删除 ②被标记「不进日记」 ③日记生成后用户继续聊天产生新消息；用户确认后覆盖原行（见 4.4 重新生成三触发源）

- **日记展示**
  - 时间轴视图：按月加载，倒序展示
  - 日历视图：标记有日记的日期，显示连续打卡天数
  - 搜索：全文索引搜索（标题 + 摘要 + 内容片段）
  - 筛选：按心情、事件类型、日期范围

- **日记管理**
  - 编辑：标题、内容、心情、天气、事件标签（用户可增删改事件）
  - 删除：软删除到回收站
  - 回收站：30 天内可恢复，超期自动清理（或永久删除）
  - 导出：后端生成长图 / 纯文本 / PDF → OSS → 前端下载

- **心情与天气**
  - AI 自动识别当日整体情绪
  - 用户可手动修改心情标签
  - 天气：用户授权定位后自动获取（需 `getLocation` 权限），也可手动选择

#### 日记归属日切规则

```
时间轴：       昨天        日切点        今天
           ────────────●─────────────
                      04:00

规则：
- 04:00 之前发送的消息 → 归属昨天
- 04:00 及之后发送的消息 → 归属今天
- 跨天：页面视觉连续，但每条消息按自己的 created_at 归属日期，落库到 `chat_message.belong_date`
- 时间线行（chat_session）一天一行：用户熬夜跨过 04:00 后进入对话页，会为「今天」新建一行，昨天那行由定时任务收口
- **日记聚合只认 `belong_date`**，不用 `chat_session.diary_date`（后者仅用于历史回看展示）
- 定时任务必须全部晚于 04:00（摘要 04:10 / 日记 04:20 / 记忆 04:30），否则会漏掉 03:xx–04:00 的消息
```

### 5.3 用户注册登录模块

#### 登录流程

```
小程序冷启动
    ↓
App.onLaunch：检查隐私授权状态 + Token 有效性
    ↓
未同意隐私协议 → 弹出 PrivacyModal（《用户隐私保护指引》+《用户协议》）
    ↓
用户同意 → 调用 wx.login() 获取 code
    ↓
POST /api/auth/login-by-code
    ↓
后端：调用微信 code2Session → openid + session_key
    ↓
按 openid 查询 user 表
    ├─ 不存在 → 新建用户（随机昵称 + 默认头像）
    ├─ 已存在且 deleted=0 → 更新 last_login_at → 生成 JWT → 返回
    └─ 已存在且 deleted>0 且在 30 天冷静期内 →
           返回 40005 + canRestore=true + restore_deadline
           （**不发 Token**，让用户二次确认是否撤销注销）
               ↓
           前端弹窗「确认恢复账号？剩余冷静期至 YYYY-MM-DD」
               ↓
           用户确认 → POST /api/auth/account/cancel-request { code }
               ↓
           后端：恢复 deleted=0 + 清理黑名单旧 Token
               ↓
           签发新 Token → 自动进入首页
```

#### 手机号绑定流程

```
用户在设置页点击「绑定手机号」
    ↓
<button open-type="getPhoneNumber" @getphonenumber="onGetPhoneNumber">
    绑定手机号
</button>
    ↓
用户点击按钮 → 微信弹窗授权
    ↓
用户允许 → 回调获得 code（新版接口不再是 encryptedData + iv）
    ↓
POST /api/user/phone { code }
    ↓
后端：调用微信 phonenumber.getPhoneNumber → 手机号
    ↓
计算 phone_hash → 查重（是否已被其他账号绑定）
    ↓
加密手机号 → 更新 user 表 phone_encrypted + phone_hash
    ↓
返回新 Token
```

#### 头像昵称设置

```
首次登录 → 引导设置页
    ↓
头像：<button open-type="chooseAvatar"> 选择头像
    ↓
昵称：<input type="nickname"> 微信昵称或自定义
    ↓
内容安全审核（msgSecCheck 昵称）
    ↓
保存到 user 表
```

#### 账号注销流程

```
我的 → 设置 → 账号注销
    ↓
二次确认弹窗（提示数据将被清除且不可恢复，含冷静期提示）
    ↓
用户输入确认（可选：再次验证身份）
    ↓
DELETE /api/auth/account
    ↓
后端：
  1. 软删除用户（deleted = 当前时间戳，秒）
  2. 软删除其所有业务数据（日记/消息/记忆/时间线等，deleted = 当前时间戳）
  3. 清理 Redis 缓存（Token/上下文/限流计数等）
  4. 加入 JWT 黑名单（**access_token + refresh_token 同时拉黑**，全部设备立断，无任何可续的恢复路径）
    ↓
前端：清除本地 storage → 跳登录页
```

> **合规提示**：注销后 30 天冷静期内用户可撤回注销。完整的注销→撤销链路见 6.1 接口表与下方「物理清除与向量一致性」。撤销注销**唯一链路**（注销态必须用 code 重新验证身份）：
> - 用户点「撤销注销」→ 重新走 `login-by-code` → 后端识别到 openid 行 `deleted>0` 且在冷静期内 → 返回 `40005` + `data.canRestore=true` + `data.restore_deadline` → 前端弹窗二次确认 → 调 `POST /account/cancel-request { code }` → 后端恢复 deleted + 签发新 Token → 自动进入首页
> - 注销时 **access_token 与 refresh_token 同时加入黑名单**，不存在"另一设备还能直接恢复"的路径（从安全与合规角度，注销即视为全链路切断，7 天反悔窗口用 code 重新验证）
> - 30 天后超冷静期 → 该 openid 行已被物理清除 → 重新 `login-by-code` 视为新用户，正常新建
>
> **物理清除与向量一致性**：冷静期结束后的物理清除**必须同步清理所有关联数据**，否则隐私删除权不完整：
> - MySQL：`user` / `chat_session` / `chat_message` / `diary` / `diary_event` / `user_memory` / `daily_summary` 等业务表按 `user_id` 物理删除；`ai_call_log`、订阅/推送日志按 user_id 归档后清理
> - OSS：遍历该用户全部 `objectKey`（来自 `chat_message.media_url`、diary 相关、导出产物）逐条删除，孤儿文件由清理任务兜底
> - **DashVector（关键）**：按该用户的 partition 批量删除（或遍历 `embedding_id IN (SELECT id FROM user_memory WHERE user_id=?)` 删除），**必须**在 MySQL 删除之后、对账任务运行之前完成，否则对账会把向量残留当成"MySQL 有但向量无"的反方向，或反过来
> - Redis：清除该用户全部 key（`user:ctx:*` / `chat:lock:*` / `rate_limit:*` / `token:*` / `recall_cache:*` 等），可用 `SCAN user:{userId}*` 批量 `DEL`
> - Kafka：该用户后续不会再有消息，分区内存量消息保留到自然过期（7 天）即可，不需要主动清

### 5.4 内容安全审核模块

#### 审核场景与方式

| 场景 | 审核方式 | 时机 | 策略 |
|------|---------|------|------|
| 用户文字输入 | msgSecCheck（同步） | 发送时 | 先审后发，违规拦截 |
| 用户昵称 | msgSecCheck（同步） | 设置/修改时 | 先审后存 |
| 日记标题/正文（用户编辑） | msgSecCheck（同步） | 保存时 | 先审后存 |
| 用户图片 | mediaCheckAsync（异步） | 上传后 | 先发后审，违规召回 |
| 用户语音 | ASR 转文字后 msgSecCheck | ASR 完成后 | 先转后审，违规标记 |
| AI 生成文本 | msgSecCheck（异步） + 关键词兜底 | 流式输出后 | 先发后审，违规召回/打码 |
| AI 生成图片 | （如有）mediaCheckAsync | 生成后 | 先发后审 |

> **所有同步审核场景（先审后发）的 msgSecCheck 不可用策略**：一律 fail-close（拦截 + 返回 50010 + 降级提示「内容审核服务暂时不可用，请稍后再试」），绝不放行未经审核的用户输入。异步审核场景（AI 输出/图片）若 msgSecCheck 或 mediaCheckAsync 不可用，暂不做违规召回但记录异常告警，等接口恢复后补扫一遍"审核中"状态的消息。
>
> **用户语音的 msgSecCheck 不可用策略**：语音走"先转后审"（ASR 完成后才调 msgSecCheck）—— ASR 成功后若 msgSecCheck 挂了，**标记 audit_status=1 审核中**（等接口恢复后补扫），同时前端给用户提示「语音识别成功，内容正在审核中，审核通过后自动显示」。若 ASR 本身失败，则与 msgSecCheck 无关，走 ASR 重试流程。

#### 审核状态流转（`chat_message.audit_status` 到底怎么变）

| 消息类型 | 入库时 | 后续流转 | 前端表现 |
|---|---|---|---|
| 用户文本 | `2 通过`（**审核在入库前同步完成**，未通过根本不入库） | — | 正常显示 |
| 用户图片 | `1 审核中` | mediaCheckAsync 回调 → `2 通过` 或 `3 驳回` | 审核中显示角标/模糊占位；驳回后隐藏并提示 |
| 用户语音 | `1 审核中`（此时 content 还是 `[语音]`，审核无意义） | ASR 回写 content → msgSecCheck → `2 通过` 或 `3 驳回` | 审核中不可进日记；驳回则清空 content + 提示 |
| AI 回复 | `0 未审核` + `aigc_marked=1`（先发后审） | 异步复审 → `2 通过` 或 `3 驳回`（内容替换为「该内容已被自动屏蔽」） | 驳回后原地替换，必要时提示 |

> **关键约束**：`audit_status != 2` 的消息**不进入日记生成、摘要与记忆提取**（避免违规内容被 AI 二次加工成日记）。这也是为什么图片/语音消息入库时是"审核中"而不是"通过"。
>
> **工单联动**：任何 `3 驳回` 或"风险提示需人工复审"的情况，都要写入 `content_audit_task`（见 4.13），保证有台账可查。

#### AI 输出违规召回机制

```
流式输出完成 → 保存消息（audit_status=0 未审核）
    ↓
投递异步审核任务
    ↓
调用 msgSecCheck 审核 AI 输出内容
    ├─ 通过 → 更新 audit_status=2
    └─ 违规 →
          1. 更新 audit_status=3（驳回）
          2. content 替换为「该内容已被自动屏蔽」
          3.（可选）推送给前端（下次拉取时看到更新后内容）
          4. 记录到 ai_call_log + 告警
```

#### 微信内容安全回调

```
mediaCheckAsync 是异步的 → 结果通过微信服务器推送到我方回调地址
    ↓
/api/wechat/callback
    ↓
验签（验证消息来自微信）+ AES 解密（WxCryptoUtils）
    ↓
更新对应消息的 audit_status
    ↓
违规则走召回逻辑
```

### 5.5 媒体上传与 ASR 模块

#### OSS 直传方案

```
前端 → GET /media/oss-policy?type=image|audio
    ↓
后端：生成 OSS PostPolicy（STS 临时凭证）
       ├─ 限制文件大小（图片 10MB / 语音 5MB）
       ├─ 限制文件类型（image/jpg,image/png,audio/mp3,audio/aac）
       └─ 指定文件路径（diary/userId/date/uuid.ext）
    ↓
返回 policy + signature + OSS host + key
    ↓
前端：wx.uploadFile 直传 OSS
    ↓
上传成功 → 返回 objectKey（**不是完整 URL**）
    ↓
前端携带 objectKey 调用业务接口（发消息/换头像）
    ↓
后端：异步触发 mediaCheckAsync（仅图片）
```

**权限与访问策略（重要）**：

| 项 | 方案 |
|---|---|
| Bucket 权限 | **私有读**（`private`），任何人都不能直接拿到 URL 访问 —— 日记图片/语音属个人信息，公共读等于泄露 |
| 前端展示 | 后端按需签发**临时签名 URL**（默认 10 分钟），随消息列表接口返回；前端不要缓存签名 URL，过期后重新拉列表 |
| 微信 mediaCheckAsync 取件 | 微信需要能拉到图片 → 单独签发 **30 分钟有效**的签名 URL 传给 `mediaCheckAsync`（不要为了它把 Bucket 改成公共读） |
| ASR 取件 | 后端内网直读 OSS（同一地域用内网 endpoint，不产生公网流量费） |
| 数据库存储 | 只存 `objectKey`（`diary/{userId}/{date}/{uuid}.{ext}`），不存完整 URL —— 换域名/换 CDN/换签名策略时无需改数据 |
| 防盗链 | 绑定 CDN 时开启 Referer 白名单 + 签名校验，仅允许小程序端域名与 backend 调用 |
| 加密 | 敏感度高的可开启 OSS 服务端加密（SSE-KMS）；语音建议开启 |

**媒体文件生命周期**：

| 时机 | 动作 |
|------|------|
| 消息/日记被用户删除 | 对应 objectKey 加入删除队列（`async_retry_task`，`task_type=media_cleanup`），失败重试；**先删 DB 引用再删文件**，避免出现"库里没有、文件还在"的残留 |
| 用户注销超冷静期 | 批量清理该用户全部 objectKey |
| 上传后未绑定业务 | 24 小时内未出现在任何消息/日记中 → 判定为孤儿文件，由清理任务删除（防止用户反复上传占满空间） |
| 审核驳回的媒体 | 立即删除文件，只保留工单记录（`content_audit_task`，不含原文） |
| 导出/分享产物 | 按 `export_task.expire_at` 到期删除 |

#### ASR 语音识别方案

| 方案 | 实现方式 | 优点 | 缺点 |
|------|---------|------|------|
| **云端 ASR**（推荐） | 后端调用阿里云/腾讯云语音识别 API | 准确率高、支持长音频、统一运维 | 有成本、有延迟 |
| 端侧同声传译插件 | 微信 WechatSI 插件，前端识别后回传文本 | 实时、省成本 | 需申请插件、准确率一般、平台绑定 |

> **推荐策略**：第一版（Phase 3）用云端 ASR（阿里云一句话识别，60s 内语音秒级返回），端侧作为后续优化项。

### 5.6 订阅消息与提醒模块

#### 订阅消息模型

微信订阅消息分两类：
- **一次性订阅**：用户每授权 1 次，可推送 1 条消息。适用于大多数小程序类目。
- **长期订阅**：仅特定类目（如工具/政务/医疗等）开放，授权后可长期推送。

> **本项目假设使用一次性订阅**（最常见的情况）。如果后续申请到长期订阅类目，可简化为授权一次长期有效。

#### 额度管理模型

```
subscribe_record 表：
  user_id + template_id 为维度
  quota: 剩余可推送条数
  每次用户授权 → quota + 1
  每次推送成功 → quota - 1
  quota = 0 时停止推送，需要引导用户重新授权
```

#### 推送流程

```
定时任务：每分钟执行
    ↓
扫描 remind_time = 当前分钟【按各用户 timezone 换算后比较】+ remind_enabled = 1 的用户
（user 表建联合索引 idx_remind (remind_enabled, remind_time)，避免全表扫描；
 用户量大时改为 Redis ZSet 按分钟分桶，扫描退化为按桶取名单）
    ↓
检查该用户对应模板的 subscribe_record.quota > 0
    ↓
先 INSERT subscribe_push_log 占位（依赖 uk_push_once 唯一索引，冲突即视为今天已推过 → 直接跳过）
    ↓
组装订阅消息内容（日记提醒模板，指定 page 跳转到对话页 + miniprogram_state）
    ↓
调用微信 subscribeMessage.send
    ↓
回填 subscribe_push_log（成功/失败/拒收 + wx_msg_id）
    ↓
成功 → quota - 1（原子扣减，WHERE quota > 0）
失败/拒收 → 根据错误码处理（用户拒收则不再提示）
    ↓
用户点击消息 → 微信推送 subscribe_msg_popup_event 到 /api/wechat/callback → 记录点击埋点
```

> **为什么必须先占位**：定时任务按用户分片在多实例并行执行，加上任务重试，同一次提醒很容易被触发两遍；`uk_push_once (user_id, template_id, push_date)` 是唯一的硬闸门，靠唯一键冲突来保证"一天最多一条"。

#### 授权流程

```
用户在设置页开启每日提醒
    ↓
wx.requestSubscribeMessage({ tmplIds: [templateId] })
    ↓
用户弹窗选择「允许」/「取消」/「总是保持以上选择」
    ↓
返回授权结果 → POST /subscribe/auth
    ↓
后端更新 subscribe_record（quota + 1，更新授权时间）
    ↓
设置页更新提醒开关状态
```

> **设计建议**：在对话页底部、日记生成成功等关键节点，适时引导用户订阅提醒（不要滥用，避免用户反感）。

### 5.7 AI 调用保护与限流模块

#### 限流策略

| 维度 | 策略 | 实现方式 |
|------|------|---------|
| 用户日配额 | 每日 50 次对话调用（可配置） | Redis 计数器（日维度，自然日清零） |
| 用户并发 | 单用户同时 1 个流式请求 | Redis 分布式锁（chat:lock:{userId}） |
| 全局限流 | 整体 QPS 限制（如 100 QPS） | Redis 令牌桶 / Sentinel |
| 事件提取 | 合并批量提取（同用户 5 轮或 5 分钟合并一次） | 业务层合并逻辑 |
| 接口通用限流 | 所有接口防刷（如 60 次/分钟） | 拦截器 + Redis 计数器 |

#### 降级与重试

- **首字节超时**：大模型 5s 未返回首字节 → 返回「小记正在思考，请稍等...」占位消息（**先入库并返回 msgId**，便于前端轮询）+ 后台继续生成，生成完成后原地更新消息。前端通过轮询 / 重进对话页获取最终内容。
- **失败重试**：网络错误自动重试 2 次（指数退避：1s → 3s），仍失败则返回兜底话术 + 计入失败统计。
- **token 截断策略**（按优先级从低到高删除）：
  1. 最老的历史对话消息
  2. 7 天前的中期记忆摘要
  3. 重要度 ≤ 2 的长期记忆
  4. 始终保留：系统提示 + 用户最新 5 条 + 最新 AI 回复
- **成本告警**：日费用超过阈值 → 钉钉/邮件告警；超阈值 120% → 降级为更便宜的模型或限流。

#### JSON Schema 校验与自修复

```
AI 返回 JSON（事件提取/记忆提取/日记生成）
    ↓
JSON 解析 + Schema 校验（字段类型/必填/枚举）
    ├─ 通过 → 正常处理
    └─ 失败 →
          1. 记录错误日志
          2. 启动自修复：让 AI 重新输出（在 prompt 中指出错误位置）
          3. 自修复最多 1 次
          4. 仍失败 → 任务标记失败 + 人工复审
```

### 5.8 定时任务与异步任务模块

#### 定时任务清单

| 任务 | 执行频率 | 功能 | 锁粒度 |
|------|---------|------|--------|
| 日记自动生成 | 每天 04:20 | **⚠️ v2.5 改为投递 Kafka**：① 按 belong_date 聚合昨日消息（status IN (未生成/失败/需重生成) 的用户）② 组装 `ai.diary.generate.trigger` payload（diary_id + user_id + belong_date + messages + exclude_turn_ids）③ 投递 Kafka + 写 async_retry_task(status=0, task_type=ai_diary_generate) ④ Python 执行完投 `ai.result.callback` ⑤ Java AiCallbackConsumer 更新 async_retry_task status + 落 diary 行 | 全局锁 |
| 每日摘要生成 | 每天 04:10 | **⚠️ v2.5 改为投递 Kafka**：正常生成昨日摘要 + 扫描 `recalc_status=1` 的摘要 → 投递 `ai.daily.summary.trigger` → Python 执行 → callback 覆盖 daily_summary.recalc_status | 全局锁 |
| 记忆提取任务 | 每天 04:30 | **⚠️ v2.5 改为投递 Kafka**：投递 `ai.memory.extract.trigger` → Python 执行 LangChain 提取 → callback 落 user_memory → 投递 embedding trigger | 全局锁 |
| 事件提取（每轮对话后） | 对话结束后异步 | **⚠️ v2.5 改为投递 Kafka**：投递 `ai.event.extract.trigger`（合并批量：同用户 5 轮或 5 分钟）→ Python 执行 → callback 落 diary_event | 对话模块投递 |
| 记忆向量重建 | 每天 04:40 | **⚠️ v2.5 改为投递 Kafka**：投递 `ai.memory.embedding.trigger`（补 `embedding_status != 1` 的记忆 + 换模型后全量）→ Python 调 DashVector upsert | 全局锁 |
| 向量对账任务 | 每天 05:00 | **⚠️ v2.5 Java 侧**：Java 读 MySQL 有效集合 + 给 Python 发「有效 ID 白名单」→ Python 对比 DashVector 差集 → callback 回传差集 → Java 落 `embedding_status` 或投递 embedding trigger；**Python 不直接查 MySQL**，白名单由 Java 刷新到 Redis `user:valid_memories:{userId}`，Python 从 Redis 读 | 全局锁 |
| 提醒推送任务 | 每分钟 | 扫描当前分钟需推送的用户（**Java 侧，不经过 AI 服务**） | 按用户分片（多实例并行） |
| 异步任务重试 | 每分钟 | 扫描 async_retry_task：`status=0` 且到重试时间、以及 `status=1` 但 `lock_until` 已过期（实例宕机回收）。**⚠️ v2.5 新增**：对 `task_type IN (ai_*, audit_log_compensate)` 的任务，重试时重新投递对应 Kafka trigger topic（Python 会重新执行并 callback） | 全局锁 |
| 数据清理任务 | 每天 02:00 | ① 清理 30 天前软删除数据（`deleted > 0 AND deleted < UNIX_TIMESTAMP(NOW() - INTERVAL 30 DAY)`）；② 注销超冷静期的用户物理清除（按 user_id 删 MySQL 全表关联行 + OSS objectKey + **DashVector partition**，Python 侧 callback 执行删除）；③ 过期 Token 黑名单；④ 过期导出文件与 OSS 文件（`export_task.expire_at` 到期）；⑤ **24 小时内未绑定业务的孤儿媒体文件**；⑥ `admin_audit_log` 超过 6 个月的记录归档到冷存储（OSS / 归档库），**不物理删除**（合规留存 ≥6 个月要求） | 全局锁 |
| 媒体清理队列 | 每分钟 | 消费 `async_retry_task(task_type=media_cleanup)`：删除被移除内容的 OSS 文件，失败重试 | 全局锁 |
| AI 成本统计 | 每天 01:00 | 统计昨日 AI 调用费用报表（**Java 侧，从 ai_call_log 读**，ai_call_log 由 Java AiCallbackConsumer 在 callback 时写入） | 全局锁 |
| 审核补扫任务 | 每小时 | 扫描**所有** `chat_message.audit_status = 1 审核中` 的消息（不限于某一类）：① 用户语音 ASR 后因 msgSecCheck 不可用而滞留的 ② AI 输出异步复审滞留的 ③ **图片 mediaCheckAsync 回调丢失/接口不可用而滞留的**。按类型分派：文本类调 msgSecCheck 重新审核，图片类重新提交 mediaCheckAsync（重新签发签名 URL），成功则更新 audit_status，仍失败则进入 async_retry_task(task_type=audit_rescan) 待下轮重试 | 全局锁（每小时只跑一次） |

#### 分布式锁方案

- 基于 Redis `SET key value NX EX ttl`
- 锁自动过期时间 = 任务预估最大耗时 × 2
- 任务结束主动释放
- 任务执行中续期（看门狗机制，可选）
- **DB 层第二道防线**：`async_retry_task.locked_by / lock_until` 与 Redis 锁互补（Redis 重启后锁会丢，DB 状态仍在，靠 `lock_until` 超时回收）

#### 异步任务机制（Kafka 触发 + 表状态机）

```
业务动作（一轮对话结束 / 语音上传 / 用户点生成日记 / 提醒到点）
    ↓
① 写 async_retry_task（status=0 待处理, retry_count=0, payload 只放 ID）
    ↓
② 发 Kafka 消息（key = userId，保证同一用户的任务进同一分区、按序处理）
    ↓
③ 消费者 @KafkaListener 收到 → 抢占：
   UPDATE ... SET status=1, locked_by=?, lock_until=now+2×超时, version=version+1
   WHERE id=? AND status=0
   ├─ 影响行数 = 0 → 已被处理过（重复投递）→ 直接 ack 跳过（幂等闸门）
   └─ 影响行数 = 1 → 执行任务
        ├─ 成功 → status=2
        └─ 失败 → 消费者内重试 2 次（指数退避 1s → 3s）
              ├─ 期间成功 → status=2
              └─ 仍失败 → status=3 + 投递死信主题（DLT）+ 告警
    ↓
④ 定时任务「异步任务重试」每分钟扫描：status=0 且 next_retry_at <= now、或
   status=1 但 lock_until 已过期（实例宕机兜底）→ 重新投递 Kafka 或本地直接执行
    ↓
⑤ 超过 max_retry → status=3 终态，进入人工/运营处理队列（管理后台可见）
```

> **三个不能省的细节**：
> 1. **先写表再发消息**（不能反序）：反序会出现"消息先到、消费者查不到任务行"，以及业务事务回滚后留下"幽灵任务"。
> 2. **投递失败不能让主流程失败**：对话接口不因 Kafka 不可用而报错——表里已有 `status=0` 的任务，定时扫描会补上。
> 3. **Kafka 的 at-least-once 一定会重复投递**：幂等靠第 ③ 步的"状态条件更新"，不是靠"消息只来一次"。

### 5.9 Kafka 落地方案与学习路线

> 本节面向"会写 Spring Boot、但没写过 Kafka"的情况：先让系统不依赖 Kafka 也能跑通，再逐步把异步链路切到 Kafka。

#### 5.9.1 主题（Topic）设计（⚠️ v2.5 按 Java↔Python 分工重构）

| Topic | 生产方 | 消费方 | Key | 分区数（起步） | 说明 |
|-------|--------|--------|-----|--------------|------|
| `ai.memory.extract.trigger` | **Java**（5.8 定时任务 04:30 / 对话后手动触发） | **Python** | `userId` | 3 | 每日记忆提取触发（Python 消费执行 LangChain 提取） |
| `ai.daily.summary.trigger` | **Java**（5.8 定时任务 04:10） | **Python** | `userId` | 3 | 每日摘要生成触发 + 待重算补偿 |
| `ai.event.extract.trigger` | **Java**（对话模块，每轮结束后批量投递） | **Python** | `userId` | 3 | 事件提取（Python 消费执行 LangChain with_structured_output） |
| `ai.memory.embedding.trigger` | **Java**（记忆提取后 / 向量重建 / 对账补偿） | **Python** | `memoryId` | 6 | 批量 embedding 写入 DashVector |
| `ai.diary.generate.trigger` | **Java**（5.8 定时任务 04:20 / 用户手动生成） | **Python** | `userId` | 3 | 日记生成触发（payload 含 exclude_turn_ids，Python 侧过滤） |
| **`ai.result.callback`** | **Python**（执行完所有 AI 任务后投） | **Java**（AiCallbackConsumer） | `taskType` | 6 | **唯一回传通道**：Python → Java，更新 async_retry_task status + 落库（diary/user_memory/diary_event/daily_summary） |
| `diary.asr.request` | 媒体模块（语音上传后） | **Java** | `msgId` | 6 | 调云端 ASR，IO 密集可多并发（ASR 是业务侧能力，不需要 Python） |
| `diary.subscribe.push` | 提醒任务 | **Java** | `userId` | 3 | 订阅消息推送（业务侧，不经过 AI 服务） |
| `diary.async.dlt` | 各消费者的错误处理器 | **Java**（人工排查） | 原 key | 1 | 死信主题：重试耗尽的消息 |

> **分区数决定消费者最大并发度**：`concurrency` 不能超过分区数，否则多余线程空转。扩容分区会改变 key 映射（同一 key 的前后消息可能落到不同分区），所以起步宁可多分几个。
>
> **Python 侧只消费 trigger topic + 只生产 callback topic**，不消费业务侧的 asr/subscribe push topic。Python 消费组名统一前缀 `ai-python-`，Java 消费组名统一前缀 `ai-java-`，方便运维排查。

#### 5.9.2 本地开发环境（KRaft 模式，不需要 ZooKeeper）

```yaml
# docker-compose.kafka.yml —— 本地单节点，随时可删
services:
  kafka:
    image: apache/kafka:3.7.0
    container_name: diary-kafka
    ports:
      - "9092:9092"
    environment:
      KAFKA_NODE_ID: 1
      KAFKA_PROCESS_ROLES: broker,controller
      KAFKA_LISTENERS: PLAINTEXT://:9092,CONTROLLER://:9093
      KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://localhost:9092
      KAFKA_CONTROLLER_LISTENER_NAMES: CONTROLLER
      KAFKA_LISTENER_SECURITY_PROTOCOL_MAP: CONTROLLER:PLAINTEXT,PLAINTEXT:PLAINTEXT
      KAFKA_CONTROLLER_QUORUM_VOTERS: 1@localhost:9093
      KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR: 1
      KAFKA_TRANSACTION_STATE_LOG_REPLICATION_FACTOR: 1
      KAFKA_TRANSACTION_STATE_LOG_MIN_ISR: 1
      KAFKA_AUTO_CREATE_TOPICS_ENABLE: "false"
```

```bash
# 建主题（不要依赖自动创建）
docker exec -it diary-kafka /opt/kafka/bin/kafka-topics.sh \
  --bootstrap-server localhost:9092 --create \
  --topic diary.event.extract --partitions 3 --replication-factor 1

# 列出主题
docker exec -it diary-kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list

# 命令行消费（排查"消息到底有没有发出去"）
docker exec -it diary-kafka /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 --topic diary.event.extract --from-beginning

# 看消费积压（lag）—— 上线后最重要的监控指标
docker exec -it diary-kafka /opt/kafka/bin/kafka-consumer-groups.sh \
  --bootstrap-server localhost:9092 --describe --group diary-event-extract
```

#### 5.9.3 Spring Kafka 配置要点

```yaml
spring:
  kafka:
    bootstrap-servers: localhost:9092
    producer:
      acks: all                      # 等 ISR 全部确认，防丢
      retries: 3
      key-serializer: org.apache.kafka.common.serialization.StringSerializer
      value-serializer: org.springframework.kafka.support.serializer.JsonSerializer
      properties:
        enable.idempotence: true     # 生产者幂等，防重发
    consumer:
      group-id: diary-event-extract
      auto-offset-reset: earliest
      enable-auto-commit: false      # ★ 必须关掉，否则业务失败也提交 offset（丢消息）
      max-poll-records: 20
      key-deserializer: org.apache.kafka.common.serialization.StringDeserializer
      value-deserializer: org.springframework.kafka.support.serializer.JsonDeserializer
      properties:
        spring.json.trusted.packages: com.aidiary.*
        max.poll.interval.ms: 300000 # 默认 5 分钟；处理慢会被踢出组触发 rebalance
    listener:
      ack-mode: manual_immediate     # 业务成功后手动 ack
      concurrency: 3                 # ≤ 分区数
```

- 监听写法：`@KafkaListener(topics = KafkaTopicConstants.EVENT_EXTRACT, groupId = "diary-event-extract")`
- 依赖：`spring-kafka`（版本由 Spring Boot BOM 管理，**不要自己写版本号**），它会带入 `kafka-clients`
- 手动 ack：注入 `Acknowledgment`，**业务成功后再 `ack.acknowledge()`**；失败路径不 ack，交给错误处理器投 DLT
- 错误处理：`DefaultErrorHandler` + `DeadLetterPublishingRecoverer`，把重试耗尽的消息发到 `diary.async.dlt`

#### 5.9.4 必须掌握的 8 个概念（对应本项目）

| 概念 | 一句话理解 | 在本项目里的体现 |
|------|-----------|----------------|
| Topic / Partition | 消息的"表"与"分片" | `diary.event.extract` 3 个分区 |
| Offset | 分区内消息序号（消费进度） | 手动 ack 后才推进 |
| Consumer Group | 一组消费者共同消费一个 topic，组内一个分区只给一个消费者 | 多实例部署时天然分片 |
| Rebalance | 消费者上下线导致分区重新分配 | 部署/扩容时短暂停消费，处理逻辑需可重入 |
| at-least-once | 至少一次投递（会重复） | 靠 `status=0` 条件更新做幂等 |
| Manual Ack | 手动提交 offset | `enable-auto-commit: false` |
| Key 与顺序 | 同 key 进同分区，分区内有序 | key=userId，保证同用户任务按序 |
| Retention / DLT | 消息保留期与死信主题 | 保留 7 天（可回放修 bug）；DLT 存最终失败 |

#### 5.9.5 新手最容易踩的 7 个坑

1. **`enable.auto.commit=true`**：业务抛异常但 offset 已提交 → 消息永久丢失。本项目必须手动 ack。
2. **消费者里跑长任务**：超过 `max.poll.interval.ms` 会被踢出组，导致反复 rebalance。调大该参数，重活交给线程池或仍落 `async_retry_task`。
3. **忘记幂等**：重复消费会让事件/记忆重复入库（用户看到同一件事记了两遍）。条件更新是唯一可靠的解法。
4. **把大文件塞进消息**：图片/音频只传 OSS URL 或 msgId，消息体控制在几 KB。
5. **业务事务提交前就发消息**：消费者可能查不到数据。顺序必须是"先提交本地事务（写表）→ 再发消息"。
6. **依赖自动创建 topic**：生产建议关掉 `auto.create.topics.enable`，显式建主题，避免分区数被默认值 1 固定。
7. **不监控 lag**：lag 持续增长 = 消费能力不足或消费者已挂。必须纳入告警（见 10.4）。

#### 5.9.6 边学边写的推进顺序（不阻塞产品进度）

| 步骤 | 做什么 | 验收标准 |
|------|-------|---------|
| 第 1 步 | **完全不碰 Kafka**：用 `async_retry_task` + 定时扫描把事件提取、ASR、日记生成、提醒推送全部跑通 | 异步链路功能完整，没装 Kafka 也能跑 |
| 第 2 步 | 本地起单节点 Kafka，只接**一个**消费者（建议 ASR 或事件提取） | 命令行消费者能看到消息；DB 里 status 正确流转 |
| 第 3 步 | 该任务改为"写表 + 发 Kafka"，**定时扫描继续保留**，观察两者是否互抢任务 | 任务不被重复执行（日志出现"已被处理过 → 跳过"） |
| 第 4 步 | 逐个迁移其余任务；补上 DLT、lag 监控与告警 | 停掉 Kafka 后系统降级为"每分钟处理一次"，而不是报错 |
| 第 5 步 | 生产部署 3 broker（`min.insync.replicas=2` + `acks=all`），压测调 `concurrency` 与分区数 | lag 在正常水位内、无重复入库 |

> **一句话原则**：Kafka 让系统"更快"，`async_retry_task` 保证"最终一定完成"。任何时刻都保留定时扫描兜底，Kafka 就永远不会成为单点。

---

## 六、API 接口设计

> **通用约定**：
> - 所有需要登录的接口 Header 携带 `Authorization: Bearer <token>`
> - 统一返回格式：`{ code: 0, message: "ok", data: {...} }`
> - 分页参数：`pageNum`（从 1 开始）+ `pageSize`
> - 所有写操作必须做越权校验（数据必须属于当前用户）
> - **接口版本策略：路径不带版本号**（统一 `/api/**`，不加 `/v1`）。兼容靠三条规则：① **只加不减**——新增字段/新增接口随时可以，删除字段、改字段含义、改枚举值一律视为破坏性变更；② 破坏性变更**新开路径**（如 `/api/chat/send-v2`）并在服务端按下面第 4 条分流；③ 单个接口的破坏性变更也可用 `X-Client-Version` 请求头做灰度分流
> - 客户端必须携带 `X-Client-Version: <小程序版本号>`（如 `1.2.0`），服务端用它做兼容分流与埋点；低于配置中心下发的"最低支持版本"时返回 `40006`，前端捕获后提示强制更新
> - **例外**：`POST /api/chat/send` 是 SSE 流式接口，**不适用**上面的统一返回格式，其帧格式见 6.2「SSE 事件契约」。判定规则：**流开始之前**的失败（未登录、越权、限流、内容审核不通过）仍按统一格式返回 JSON + 对应错误码，不建立 SSE 连接；**流开始之后**的失败只能用 `event: error` 帧表达（此时 HTTP 状态码已是 200，无法更改）。

#### 错误码表

| code | message | 说明 |
|------|---------|------|
| 0 | ok | 成功 |
| 40000 | 参数错误 | 请求参数校验失败 |
| 40001 | 未登录 / Token 无效 | Token 缺失、过期或格式错误 |
| 40002 | Token 已过期 | access_token 过期，需刷新 |
| 40003 | 无权限 / 越权 | 访问不属于自己的数据 |
| 40004 | 账号被禁用 | 用户状态异常 |
| 40005 | 账号已注销 | 冷静期内可恢复 |
| 40006 | 客户端版本过低 | 低于最低支持版本，需强制更新小程序 |
| 40010 | 内容违规 | msgSecCheck 审核不通过 |
| 40011 | 昵称违规 | 昵称含敏感词 |
| 40020 | 超过配额 | AI 对话次数已用完 |
| 40021 | 请求过于频繁 | 触发限流规则 |
| 40030 | 手机号已绑定 | 该手机号已被其他账号使用 |
| 40031 | 手机号授权失败 | 微信手机号授权异常 |
| 40040 | 时间线不存在 | 指定日期无时间线记录或已删除 |
| 40041 | 消息不存在 | 消息 ID 无效 |
| 40042 | 日记不存在 | 日记 ID 无效或已删除 |
| 40043 | 今日日记已存在 | 当日日记 `status=1 成功` 且无重生成需求（仅对"已成功"生效，失败/待重算可覆盖重试） |
| 40044 | 当前不可操作 | 消息正在流式生成中，需先停止生成 |
| 40050 | 文件过大 | 超出大小限制 |
| 40051 | 文件格式不支持 | 图片/语音格式错误 |
| 40052 | OSS 签名失败 | 获取上传凭证失败 |
| 40060 | 订阅额度不足 | 一次性订阅条数已用完，需引导用户重新授权 |
| 40061 | 订阅模板无效 | 模板 ID 不存在或未配置 |
| 50000 | 服务器内部错误 | 通用系统异常 |
| 50001 | AI 服务不可用 | 大模型接口调用失败 |
| 50002 | AI 响应超时 | 大模型响应超时 |
| 50003 | ASR 识别失败 | 语音识别异常 |
| 50010 | 微信接口调用失败 | msgSecCheck / 订阅消息等微信 API 异常 |
| 50020 | 数据库操作失败 | DB 异常 |
| 50030 | 系统繁忙 | 服务降级中，请稍后重试 |

### 6.1 认证模块

| 接口 | 方法 | 路径 | 登录 | 说明 |
|------|------|------|------|------|
| 微信登录 | POST | /api/auth/login-by-code | ❌ | code 换 token；命中 `deleted>0`（注销冷静期内）时返回 `40005` + `data.canRestore=true` + `data.restore_deadline=YYYY-MM-DD`，**不发 Token**，引导调撤销注销接口 |
| 撤销注销（注销态验证） | POST | /api/auth/account/cancel-request | ❌ | 凭 `code` + 用户二次确认标记（前端弹窗"确认恢复账号？"）调用，后端校验 code 对应 openid 确实处于注销冷静期内 → **恢复 deleted=0 并直接签发 Token**（无需额外登录），同时清理注销时加入黑名单的 Token |
| 撤销注销（已登录态取消） | POST | /api/auth/account/cancel | ✅ | 已登录（另一个设备重新登录或手动撤销）时的直接恢复路径，deleted 重置为 0 |
| 刷新 Token | POST | /api/auth/refresh | ❌ | refresh_token 换新 access_token |
| 退出登录 | POST | /api/auth/logout | ✅ | Token 加入黑名单（access_token 与 refresh_token 同时入黑名单） |
| 账号注销申请 | DELETE | /api/auth/account | ✅ | 软删除账号（30 天冷静期） |

> **撤销注销的唯一链路（注销态必须用 code 重新验证身份）**：注销时双 Token（access_token + refresh_token）**同时加入黑名单**（见 5.3 注销流程步骤 4），不存在"另一设备还能直接恢复"的路径。撤销注销统一走：
> 1. 用户点「撤销注销」→ 后端 `login-by-code` 返回 `40005 + canRestore=true + restore_deadline`（**不发 Token**）
> 2. 前端弹窗让用户二次确认（"确认恢复账号？剩余冷静期至 YYYY-MM-DD"）
> 3. 用户确认 → 调 `POST /account/cancel-request { code }`
> 4. 后端校验 code 对应 openid 确实处于注销冷静期内 → 恢复 `deleted=0` + 清理黑名单中该用户旧 Token
> 5. 签发新 Token → 前端拿到 Token 自动进入首页
>
> 已登录态下**不会再出现**需要调 `POST /account/cancel` 单独恢复的场景（注销已将全部 Token 拉黑，想恢复必须走上面的 code 验证链路）。

### 6.2 对话模块（当天时间线）

| 接口 | 方法 | 路径 | 登录 | 说明 |
|------|------|------|------|------|
| 今日时间线 | GET | /api/chat/today | ✅ | 获取当天时间线（不存在则自动创建），返回 sessionId、消息数、日记状态 |
| 历史时间线 | GET | /api/chat/sessions | ✅ | 按日期分页回看历史（只读） |
| 发送消息 | POST | /api/chat/send | ✅ | 发送消息，SSE 流式返回 |
| 消息列表 | GET | /api/chat/messages | ✅ | 指定日期的消息列表（分页，按时间倒序，不含已删除） |
| 获取消息详情 | GET | /api/chat/messages/{msgId} | ✅ | 单条消息（断流续传 / ASR 结果轮询） |
| 删除消息 | DELETE | /api/chat/messages/{msgId} | ✅ | 删除单条消息（正文清除 + 媒体删除 + 级联回收），返回 `needRegenerateDiary` |
| 不进日记 | POST | /api/chat/messages/{msgId}/exclude-from-diary | ✅ | 标记该条不写入日记/摘要/记忆（不删消息）；当天日记已生成则置 diary.status=3 |
| 取消不进日记 | POST | /api/chat/messages/{msgId}/include-in-diary | ✅ | 取消标记，恢复该消息进入日记/摘要/记忆；若当天无其他未解决触发源则 diary.status 从 3 回退为 1（见 5.1 状态机） |
| 取消生成 | POST | /api/chat/cancel | ✅ | 停止当前流式生成（保留已生成片段） |
| 清空上下文 | POST | /api/chat/context/reset | ✅ | 只清 Redis 对话上下文，不删消息（替代"新建会话"） |
| ASR 重试 | POST | /api/chat/messages/{msgId}/asr-retry | ✅ | 语音消息 ASR 识别失败时手动重试 |

> **已移除**：创建会话、会话详情、删除会话（单窗口模型下不需要）。`GET /api/chat/sessions` 保留但语义改为"按日期回看历史时间线"。

#### SSE 事件契约（`POST /api/chat/send`）

请求：普通 JSON body（`msg_id`、`turn_id`、`content`、`message_type`、`media_url`），响应头 `Content-Type: text/event-stream; charset=utf-8`，并带 `Cache-Control: no-cache`、`X-Accel-Buffering: no`。

```
event: meta                      # 第 1 帧，必发；前端据此拿到助手消息 ID
data: {"msgId":"a1b2...","turnId":"t-8f3","sessionId":1024,"belongDate":"2025-06-01"}

event: delta                     # 增量文本，多帧
data: {"seq":1,"text":"今天"}
data: {"seq":2,"text":"过得"}
data: {"seq":3,"text":"怎么样？"}

: keep-alive                     # 每 15s 一条注释帧，前端必须忽略以 ":" 开头的行

event: done                      # 结束帧，必发
data: {"msgId":"a1b2...","finishReason":"stop","tokens":{"prompt":1234,"completion":56},"aigcMarked":1}

event: error                     # 异常结束帧（可选，与 done 互斥）
data: {"code":50002,"message":"AI 响应超时","retryable":true}
```

**契约要点**：

| 项 | 约定 |
|---|---|
| 帧分隔 | `\n\n`；字段行 `event:` / `data:`；`data` 恒为单行 JSON |
| 首帧 | 必须先发 `meta`，**助手消息此时已入库**（占位或空内容），前端立刻拿到 `msgId`，可轮询/续传 |
| `delta.text` | **增量**片段（不是全量），前端自行拼接；`seq` 用于检测丢帧/乱序 |
| `finishReason` | `stop`（正常） / `length`（截断） / `timeout`（首字节或总超时，内容可能不完整） / `cancelled`（用户点停止） |
| 幂等重发 | 同一 `msg_id` 已生成完成时，服务端只回 `meta` + 单帧 `done`（`finishReason` 带 `replayed: true`），不再逐字回放，避免前端重复拼接 |
| 错误帧 | `code` 复用第 6 章错误码（40020 配额、40021 限流、50001/50002 AI 异常、50003 ASR 失败、50030 降级）；`retryable` 指示前端是否可自动重试 |
| 取消 | 前端点「停止」→ 调 `POST /api/chat/cancel` → 服务端停止生成并发 `done(cancelled)` → 前端再 abort RequestTask（双保险，防止 cancel 请求本身失败） |
| 心跳 | 每 15s 发 `: keep-alive`，防止 Nginx/运营商中间节点掐断长连接；前端按注释行丢弃 |
| 断线 | 客户端不重连 SSE（避免重复计费），改用 `GET /api/chat/messages/{msgId}` 拉取最终结果；若状态仍为生成中，按 1s→3s→5s 退避轮询，最多 30s |
| 埋点 | `meta` 与 `done` 都带 `msgId`，前端可据此上报首字节耗时、总耗时、是否被取消 |

> **超时配置对照**：小程序侧 `manifest.json` 的 `networkTimeout.request` 建议 60000（默认 60s，与后端总超时对齐）；后端首字节超时 5s（见 5.7），触发时先发 `meta` + 占位 `delta`，后台继续生成，结束后由前端轮询补齐。

#### ⚠️ v2.5 新增：Java → Python SSE 转发层（WebClient）

> **为什么需要转发**：Java 是唯一对外入口（鉴权/越权/限流/审核都在 Java），Python AI 服务只对内。所以 SSE 链路是 **Python FastAPI → Java WebClient → 小程序 enableChunked**，中间多了一跳。

**架构**：

```
Python AI 服务 (FastAPI StreamingResponse)
  │  SSE: event: delta / done / error (content-type: text/event-stream)
  │  超时：首字节 5s / 总超时 120s（Python→Java 内网，比 Python→LLM 宽松）
  ▼
Java AiProxyServiceImpl (WebClient)
  │  ① 收到 Python SSE 帧 → 解析 → 转成小程序侧帧格式（meta/delta/done/error 已对齐，直接透传）
  │  ② 维护 Map<turnId, WebClient.ResponseSpec>：供取消链路查询
  │  ③ 心跳：Python 侧也发 keep-alive，Java 直接透传（15s）
  │  ④ Python SSE 出错 → Java 转成 event: error 帧给小程序
  ▼
小程序 (RequestTask.onChunkReceived)
```

**取消链路**（双跳反向）：

```
小程序点「停止」
  │ POST /api/chat/cancel { turnId }
  ▼
Java ChatController → AiProxyService.cancel(turnId)
  │  ① 取消 WebClient 订阅（retryWhen/doFinally 释放资源）
  │  ② 调 Python /internal/ai/cancel { turnId } 同步通知（HTTP POST，超时 3s）
  ▼
Python api/cancel.py
  │  asyncio.Task.cancel() 取消正在执行的 LangChain chain
  │  从 Map<turnId, asyncio.Task> 移除
  │  返回 200 OK（即使任务已自然完成也返回 OK，幂等）
  ▼
Java 收到 Python cancel 200 → 关闭 SSE 连接 + 发 done(cancelled) 帧
```

**关键实现细节**：

| 项 | 实现 | 说明 |
|---|------|------|
| Java WebClient 配置 | `Spring WebFlux`（不是阻塞的 RestTemplate），连接池 50，读超时 120s | Java 21 虚拟线程 + 响应式非阻塞，SSE 长连接不占平台线程 |
| Python → Java 超时 | 首字节 5s / 总超时 120s（内网，比 Python→LLM 的 60s 宽松） | Python→LLM 内部已有重试，Python→Java 是最后一跳 |
| Java → Python cancel 超时 | HTTP POST 3s（同步） | 内网 cancel 几乎瞬时，3s 足够；超时不阻塞主链路 |
| 帧格式对齐 | Python 侧直接用与小程序相同的 event 名称（meta/delta/done/error） | Java 零转换，直接透传；Python 内部用 LangChain streaming callback 组装 |
| 异常透传 | Python 投 error 帧（含 code/message）→ Java 直接转给小程序 | 小程序侧错误码复用 6.1 错误码表，Java 不做二次翻译 |
| 资源释放 | Java cancel / WebClient 断开 → doFinally 释放连接 + 从 Map 移除 turnId | 防止 WebClient 连接池耗尽 |
| 幂等取消 | Python 侧 cancel 幂等：即使任务已完成也返回 200 OK | 前端可能重复点停止 |

### 6.3 日记模块

| 接口 | 方法 | 路径 | 登录 | 说明 |
|------|------|------|------|------|
| 日记列表 | GET | /api/diaries | ✅ | 分页查询（支持关键词/心情/事件类型筛选） |
| 日记详情 | GET | /api/diaries/{id} | ✅ | 日记详情（含事件、原始对话） |
| 触发日记生成 | POST | /api/diaries/generate | ✅ | 按 belong_date 聚合当天有效消息触发生成（异步，返回任务 ID）；Body 可选 `diary_date` 参数（不传则默认"昨天"），用于：① 自动任务指定日期补生成 ② 用户点"重新生成"但 diary 行还没建时先建占位行再覆盖（避免撞唯一键被 40043 拦住） |
| 重新生成日记 | POST | /api/diaries/{id}/regenerate | ✅ | 消息被删除/排除后重新生成（覆盖原行，需用户确认） |
| 生成状态查询 | GET | /api/diaries/generate/{taskId} | ✅ | 查询生成进度/结果 |
| 今日日记状态 | GET | /api/diaries/today/status | ✅ | 今日是否已生成 + 生成状态 |
| 更新日记 | PUT | /api/diaries/{id} | ✅ | 编辑日记（标题/内容/心情/天气/事件） |
| 删除日记 | DELETE | /api/diaries/{id} | ✅ | 软删除到回收站 |
| 日历数据 | GET | /api/diaries/calendar | ✅ | 指定年月的日历标记数据 |
| 统计数据 | GET | /api/diaries/stats | ✅ | 总数、连续打卡、本月统计 |
| 回收站列表 | GET | /api/diaries/recycle | ✅ | 回收站日记列表 |
| 恢复日记 | POST | /api/diaries/{id}/restore | ✅ | 从回收站恢复 |
| 永久删除 | DELETE | /api/diaries/{id}/permanent | ✅ | 彻底删除（不可恢复） |
| 申请导出 | POST | /api/diaries/{id}/export | ✅ | 提交导出任务（长图/PDF/纯文本），返回 taskId，写 `export_task` |
| 导出结果 | GET | /api/diaries/export/{taskId} | ✅ | 查询导出状态；成功后返回**带签名的临时下载 URL**（文件在 OSS 私有读） |

> **导出说明**：长图/PDF 由后端渲染（HTML 模板 → 无头浏览器或 Java 图形库 → 图片/PDF → OSS），前端只负责下载与转发；同一用户同时只允许 1 个进行中的导出任务。文件默认保留 7 天。

### 6.4 用户模块

| 接口 | 方法 | 路径 | 登录 | 说明 |
|------|------|------|------|------|
| 用户信息 | GET | /api/user/info | ✅ | 获取当前用户信息 |
| 更新用户信息 | PUT | /api/user/info | ✅ | 更新昵称/头像/性别 |
| 上传头像 | POST | /api/user/avatar | ✅ | 头像上传（返回 OSS policy 或直接传） |
| 绑定手机号 | POST | /api/user/phone | ✅ | 绑定手机号（微信授权 code） |
| 提醒设置 | GET | /api/user/remind | ✅ | 获取提醒设置 |
| 更新提醒设置 | PUT | /api/user/remind | ✅ | 更新提醒开关+时间 |
| 统计概览 | GET | /api/user/stats/overview | ✅ | 用户维度统计（日记数/连续打卡/总字数等） |
| 申请全量导出 | POST | /api/user/data-export | ✅ | 申请导出全部个人数据（PIPL 可携带权），写 `export_task(export_type=full_data)` |
| 全量导出结果 | GET | /api/user/data-export/{taskId} | ✅ | 查询进度 + 下载 URL |

### 6.5 媒体上传模块

| 接口 | 方法 | 路径 | 登录 | 说明 |
|------|------|------|------|------|
| 获取 OSS 签名 | GET | /api/media/oss-policy | ✅ | 获取 OSS 直传策略（type=image/audio），Bucket 私有读 |
| 媒体访问签名 | GET | /api/media/signed-url | ✅ | 为指定 objectKey 签发临时访问 URL（默认 10 分钟，仅限本人文件） |

### 6.6 订阅消息模块

| 接口 | 方法 | 路径 | 登录 | 说明 |
|------|------|------|------|------|
| 授权记录 | POST | /api/subscribe/auth | ✅ | 上报用户订阅授权结果 |
| 授权状态 | GET | /api/subscribe/status | ✅ | 查询订阅剩余额度 |

### 6.7 记忆模块

| 接口 | 方法 | 路径 | 登录 | 说明 |
|------|------|------|------|------|
| 记忆列表 | GET | /api/memories | ✅ | 分页记忆列表（按类型/重要度筛选） |
| 添加记忆 | POST | /api/memories | ✅ | 手动添加记忆 |
| 更新记忆 | PUT | /api/memories/{id} | ✅ | 编辑记忆 |
| 删除记忆 | DELETE | /api/memories/{id} | ✅ | 删除记忆 |

### 6.8 分享模块

| 接口 | 方法 | 路径 | 登录 | 说明 |
|------|------|------|------|------|
| 生成分享卡片 | POST | /api/share/diary/{diaryId}/card | ✅ | 后端生成日记分享卡片图（含 AIGC 标识，返回图片 URL），写 OSS 并按 7 天过期 |
| 分享数据 | GET | /api/share/diary/{diaryId} | ✅ | 获取 onShareAppMessage 需要的标题/图片路径 |

> **说明**：卡片图由后端渲染（与导出共用渲染器），前端只调 `wx.showShareImageMenu` / `onShareAppMessage` 转发；卡片内容需内容安全审核通过后才允许分享。

### 6.9 配置下发模块

| 接口 | 方法 | 路径 | 登录 | 说明 |
|------|------|------|------|------|
| 应用配置 | GET | /api/config/app | ❌ | 动态配置（协议链接/功能开关/客服入口/最低支持版本等） |

> **配置来源**：`app-config.yml` 本地兜底 + 配置中心（Nacos/Apollo）覆盖，服务端 Redis 缓存 60s；前端启动时拉一次并缓存到 storage，避免每次冷启动都请求。

### 6.10 微信回调模块

| 接口 | 方法 | 路径 | 登录 | 说明 |
|------|------|------|------|------|
| 消息校验/接收 | GET/POST | /api/wechat/callback | ❌ | 微信服务器回调（`wxa_media_check` 图片审核结果、`subscribe_msg_popup_event` 订阅消息点击事件等），需验签 + AES 解密（`WxCryptoUtils`） |

> **注意**：微信消息推送走安全模式，`GET` 用于首次 URL 校验（回显 `echostr`），`POST` 用于接收事件；必须在 5 秒内返回，处理逻辑一律异步化（落 `async_retry_task` 后立即 200）。

### 6.11 埋点与错误上报模块

| 接口 | 方法 | 路径 | 登录 | 说明 |
|------|------|------|------|------|
| 批量事件上报 | POST | /api/track/events | ⭕ 可选 | 页面曝光/按钮点击/关键动作批量上报（最多 20 条/次） |
| 前端错误上报 | POST | /api/track/errors | ⭕ 可选 | `App.onError` / `onUnhandledRejection` 捕获的异常，带 traceId + 设备信息 |

> **说明**：以上两个接口不强制登录（未登录也要能上报启动异常），仅做限流与字段白名单校验；落结构化日志，可选入库或转发第三方分析平台。`track` 模块不建业务表。

### 6.12 管理后台接口（独立前缀 `/admin-api/**`）

> **与小程序接口物理隔离**：不同前缀、不同 JWT 密钥（`AdminJwtUtils`）、不同拦截器；生产环境配合 IP 白名单 / VPN / 独立内网域名，不允许公网随意访问。

| 接口 | 方法 | 路径 | 说明 |
|------|------|------|------|
| 后台登录 | POST | /admin-api/auth/login | 账号密码登录，返回后台 Token（含角色） |
| 后台登出 | POST | /admin-api/auth/logout | Token 加入黑名单 |
| 审核工单列表 | GET | /admin-api/audit/tasks | 按 status/source/risk_level 筛选（默认只返回待处理） |
| 处理工单 | POST | /admin-api/audit/tasks/{id}/handle | 提交处理动作：pass / block / hide / delete_content / ban_user / warn_user |
| 举报列表 | GET | /admin-api/audit/reports | 用户举报队列（source=user_report） |
| 用户查询 | GET | /admin-api/users | 按 openid/昵称/手机号哈希查询（列表脱敏） |
| 封禁/解封用户 | POST | /admin-api/users/{id}/status | 修改 `user.status` |
| 消息/日记只读查看 | GET | /admin-api/contents | 审核需要时的只读查看（**所有查看记审计日志**） |
| 配置管理 | PUT | /admin-api/config | 功能开关 / 配额 / 公告 / 最低支持版本 |
| 统计报表 | GET | /admin-api/stats | DAU、日记数、AI 调用量与成本、Kafka lag 概览 |
| 审计日志查询 | GET | /admin-api/audit-logs | 分页查询 admin_audit_log（支持按操作人/action/target_type/target_id/IP/时间范围过滤；热数据从 MySQL 查，超 6 个月的冷存储记录标记为"冷数据"需管理员二次确认） |
| 审计日志导出 | POST | /admin-api/audit-logs/export | 导出指定条件范围的审计日志为 CSV/Excel（写 export_task + 记一条 audit_log action=data_export） |

> **审计要求**：后台所有写操作与"查看用户内容"都必须落审计日志（操作人、时间、IP、目标 ID、动作），留存不少于 6 个月。这是等保与内容安全台账的硬要求。

---

## 七、AI 模块设计

### 7.1 Prompt 模板

#### 对话系统 Prompt
```
你是一位贴心的日记助手，名叫"小记"。
你的任务是通过自然对话帮助用户记录每天的生活。

【对话风格】
- 亲切自然，像朋友一样聊天
- 适当提问引导用户分享更多细节
- 不评判，给予情感支持
- 回复简洁，避免长篇大论（每轮 100 字以内为佳）

【安全合规】
- 如果用户输入涉及违法违规、色情暴力、自杀自残等危险内容，温和地引导到正常话题，并建议寻求专业帮助
- 绝对不输出任何违规内容
- 对于医疗、法律等专业领域的问题，建议咨询专业人士

【当前信息】
- 当前日期：{current_date} {weekday}
- 当前时间：{current_time}
- 用户时区：{timezone}

【长期记忆】（关于用户的已知信息，对话中可自然提及）
{long_term_memory}

【中期摘要】（最近几天的对话摘要）
{daily_summaries}

请用自然的方式和用户对话，在对话中悄悄记录下有意义的事件。
不要输出任何系统提示或内部思维，只输出给用户看的回复。
```

#### 事件提取 Prompt（JSON 模式）
```
你是一个事件提取助手。请从用户与 AI 的对话中提取今天发生的重要事件。

输出格式：严格的 JSON 数组，每个事件包含以下字段：
- event_type: 事件类型，枚举值 [work, life, study, health, social, entertainment, travel, other]
- event_name: 事件名称，10 字以内简短概括
- event_time: 事件时间，格式 "HH:mm"（无法确定则为 null）
- event_location: 事件地点，字符串（无法确定则为 null）
- people: 涉及人物的名字数组（字符串数组，无则空数组）
- emotion: 情感倾向，枚举值 [happy, sad, calm, angry, surprised, anxious, moved, neutral]
- summary: 事件摘要，50 字以内描述

要求：
1. 只提取明确发生的事件，不提取计划、假设、想法
2. 同一事件不要重复提取
3. 事件时间尽量根据对话上下文推断
4. 直接输出 JSON 数组，不要任何其他文字、解释、markdown 格式

【对话内容】
{conversation}

【今日日期】{current_date}
```

#### 记忆提取 Prompt（JSON 模式）
```
你是一个记忆提取助手。请从对话中提取关于用户的、值得长期记住的信息。

记忆类型：
- person: 重要人物（朋友、家人、同事、伴侣等，含他们的特征/关系）
- preference: 偏好喜好（食物、爱好、习惯、禁忌等）
- fact: 重要事实（工作、住址、学校、重要日期、身体状况等）
- event: 重要事件（里程碑、纪念日、重大变化等）
- other: 其他有长期价值的信息

输出格式：严格的 JSON 数组，每条记忆包含：
- memory_type: 记忆类型（上述枚举）
- content: 记忆内容（一句话描述）
- importance: 重要程度 1-5（5 最高）
- related_entities: 关联实体数组（如人名、地名，无则空数组）

要求：
1. 只提取新的、有长期保存价值的信息
2. 忽略临时的、一次性的、不重要的内容
3. 已有记忆中存在的不要重复提取

【已有记忆】
{existing_memories}

【对话内容】
{conversation}

请直接输出 JSON 数组，不要任何其他内容。
```

#### 日记生成 Prompt（JSON 模式）
```
你是一位温暖的日记作家。请根据以下对话和提取的事件，生成一篇日记。

要求：
1. 用第一人称"我"来写
2. 语气自然、真诚，像真实的日记，不要太书面化
3. 涵盖今天发生的主要事件，有细节有感受
4. 字数 300-800 字
5. 给日记起一个贴切、有温度的标题（15 字以内）
6. 适当加入环境描写、心理活动

输出格式：严格的 JSON 对象：
{
  "title": "日记标题",
  "content": "日记正文（段落用换行分隔）",
  "mood": "整体心情（happy/sad/calm/...）",
  "word_count": 123
}

【今日日期】{current_date} 星期{weekday}

【对话记录】
{conversation}

【提取的事件】
{events}

请直接输出 JSON，不要任何其他文字。
```

### 7.2 记忆分层与召回策略

| 层级 | 存储 | 内容 | 召回时机 | 召回数量 |
|------|------|------|---------|---------|
| 即时上下文 | Redis | 当天时间线最近 20 轮消息 | 每轮对话 | 全部 |
| 中期记忆 | MySQL daily_summary | 每日对话摘要 | 每日首次对话 / 跨天首次进入 | 最近 7 天 |
| 长期记忆 | MySQL user_memory | 用户画像/人物/偏好/事实 | 每轮对话（按相关度召回） | Top 10 |

#### 长期记忆召回算法（混合召回）

```
输入：当前用户消息
    ↓
① 向量召回（DashVector）：把当前消息用 text-embedding-v3 向量化，
   在「该用户的记忆集合」内检索 Top 20（按余弦相似度）
   —— 集合按 user_id 分区（partition），天然隔离，避免跨用户召回
   —— **候选集必须限定 `user_memory.deleted = 0` 且 `user.deleted = 0`**（排除软删除记忆与注销冷静期用户），向量召回时通过过滤条件只匹配"有效行"；关键词召回同样加 `WHERE user_memory.deleted = 0 AND user.deleted = 0`
    ↓
② 关键词召回（MySQL）：从消息中抽关键词（人名/地名/事件词），
   LIKE 或全文索引匹配 user_memory.content / related_entities，取 Top 20
   （**同上，必须加 deleted 过滤**，否则被用户"删除"的记忆仍会被召回）
    ↓
③ 融合排序（RRF 或加权求和）：
   综合分 = 0.6 × 归一化语义相似度
          + 0.2 × 归一化重要度 importance(1-5)
          + 0.2 × 归一化时效性（last_recalled_at 越近越高 + 创建时间加成）
    ↓
④ 去重（同一记忆只出现一次）→ 取 Top 10 → 注入对话 Prompt
    ↓
⑤ 回写召回统计：last_recalled_at = now, recall_count + 1
```

**降级与冷启动**：

| 情况 | 处理 |
|------|------|
| DashVector 不可用 / 超时（>300ms） | **降级为纯关键词 + 重要度 + 时效性排序**，对话不中断；记录告警 |
| 用户记忆为空（新用户） | 跳过召回，只带当天摘要 |
| `embedding_status != 1` 的记忆 | 不参与向量召回（等重建任务补齐），但仍可被关键词召回命中（**前提是 `deleted = 0`**） |
| `deleted > 0` 的记忆（软删除） | **任何召回方式都不得包含**；向量库中对应的向量也必须已被同步删除 + `embedding_status` 置回 0（见 4.6「向量一致性」三联动）；召回融合前**还需**二次过滤防止边界漏网 |
| 新写入的记忆 | 同步写 MySQL 保证“立刻可被关键词召回”，向量异步补写（秒级延迟可接受） |

> **成本**：embedding 按 token 计费，比对话模型便宜一个数量级，但仍要计入 `ai_call_log(call_type=embedding)` 做成本看板；批量重建时注意限流。

### 7.3 Token 截断策略

当总 token 数超过模型限制的 80% 时触发截断，按以下优先级从低到高逐步删除：

1. **最老的历史消息**（最早的先删，每次删 2 轮）
2. **中期记忆摘要**（7 天前的先删）
3. **低重要度长期记忆**（importance ≤ 2 的先删）
4. **保留底线**：系统提示 + 用户最新 5 条消息 + 最近 1 条 AI 回复

> 实现方式：计算每部分 token 数，从低优先级开始逐段删除，直到总 token 在限制内。

### 7.4 Python LangChain 组件设计（⚠️ v2.5 重构：Java 侧 LlmClient 已移到 Python）

> **以下全部在 Python AI 服务侧**（见 3.2 Python 项目结构）。Java 侧不再有 LlmClient/EmbeddingClient 接口，改为调 AiProxyService。

#### 模型工厂（`infra/llm_factory.py`）

```python
from langchain_community.chat_models import ChatTongyi, ChatDoubao, ChatErnie
from pydantic import BaseSettings

class LlmSettings(BaseSettings):
    PRIMARY_MODEL: str = "qwen-plus"        # 主模型
    FALLBACK_MODEL: str = "doubao-lite"      # 降级模型
    PRIMARY_API_KEY: str
    FALLBACK_API_KEY: str
    MODEL_ROUTING: dict = {                   # 按任务选模型
        "chat": "qwen-turbo",                # 对话：便宜快
        "diary_generate": "qwen-plus",       # 日记生成：稍强
        "event_extract": "qwen-plus",        # 事件提取：结构化输出
        "memory_extract": "doubao-pro",      # 记忆提取：强模型更准
        "summary": "qwen-turbo",             # 摘要：快就行
    }

def get_llm(task_type: str) -> BaseChatModel:
    """按任务返回 LangChain ChatModel，内置自动降级（主模型挂了切 FALLBACK_MODEL）"""
    ...
```

#### LangChain Chain 结构（`core/chains/`）

```python
# 5 个 Chain，每个对应一个 AI 任务
# 全部用 with_structured_output + pydantic 保证结构化输出

# 1. 对话 Chain（streaming）
chat_chain = (
    ChatPromptTemplate.from_file("prompts/chat_system.j2")
    | ChatTongyi(model="qwen-turbo", streaming=True)
)

# 2. 日记生成 Chain（structured output）
diary_chain = (
    ChatPromptTemplate.from_file("prompts/diary_system.j2")
    | with_structured_output(DiaryGenerateResult)
)

# 3. 摘要 Chain（structured output）
summary_chain = (
    ChatPromptTemplate.from_file("prompts/summary.j2")
    | with_structured_output(SummaryResult)
)

# 4. 记忆提取 Chain（structured output）
memory_extract_chain = (
    ChatPromptTemplate.from_file("prompts/memory_extract.j2")
    | with_structured_output(MemoryExtractResult)
)

# 5. 事件提取 Chain（structured output）
event_extract_chain = (
    ChatPromptTemplate.from_file("prompts/event_extract.j2")
    | with_structured_output(EventExtractResult)
)
```

#### 混合召回 Retriever（`core/retrievers/hybrid_retriever.py`）

```python
class HybridRetriever:
    """向量 Top20 + 关键词 Top20 → 融合 → Top10，**含安全过滤**"""

    def __init__(self, llm_factory, redis_client):
        self.dashvector_retriever = DashVectorRetriever()  # LangChain 原生
        self.keyword_retriever = KeywordRetriever()
        self.redis_client = redis_client   # 读 Java 侧刷新的有效 ID 集合

    def retrieve(self, query: str, user_id: str, top_k: int = 10) -> list[RecalledMemory]:
        # ① 从 Redis 读该用户的有效记忆 ID 白名单（Java 侧按删除/注销过滤后刷新）
        valid_ids = set(self.redis_client.smembers(f"user:valid_memories:{user_id}"))

        # ② 向量召回（DashVector partition 限定 user_id）
        vector_results = self.dashvector_retriever.invoke(query, partition=user_id, filter={...})
        # ③ 关键词召回（从 Java 侧传来的 messages 里抽关键词）
        keyword_results = self.keyword_retriever.invoke(query)
        # ④ 合并去重 + valid_ids 白名单二次过滤（Python 侧最终防线）
        # ⑤ 按 score 排序 → Top10 → 返回
        ...
```

#### 向量库（DashVector）

- 阿里云 DashVector（托管），集合名如 `diary_memory`
- 维度必须与 embedding 模型一致（text-embedding-v3 = 1024）
- **按 user_id 建 partition**，查询时限定 partition，避免跨用户召回
- 向量库只存 id + 向量 + 少量过滤字段；**正文只在 MySQL**（Python 不读 MySQL，召回后回传给 Java 查表）
- 安全边界见 1.3：Python 侧必须在 retriever 里加 deleted=0 过滤

#### Python 侧安全过滤清单（1.3 详细）

| 规则 | 实现位置 | 说明 |
|------|---------|------|
| 召回排除软删除记忆 | `HybridRetriever.retrieve()` 里白名单二次过滤 | 即使 DashVector 里还有这条向量（对账还没跑到），白名单也会把它挡掉 |
| 召回排除注销冷静期用户 | 同上，该用户的 valid_ids 集合不刷新 | Redis 集合就是空的 |
| exclude_from_diary turn 过滤 | `diary_chain.invoke()` 组装 Prompt 时跳过 payload 里 `exclude_turn_ids` 对应的 turn | Java 传 payload 时就带好 |
| 日记生成后新消息过滤 | Java 侧重生成时 payload 只传 `diary.generated_at` 之前的消息 | Java 侧先做时间过滤，Python 拿到的就是干净数据 |

### 7.5 枚举字典与字段映射

**原则**：**数据库只存英文 code，中文只在展示层映射**。Prompt 输出的枚举必须与库内 code 完全一致，避免"模型给中文、库里存英文"的隐性转换。

| 字段 | 存储位置 | 枚举（code → 中文） |
|------|---------|-------------------|
| `diary_event.event_type` | MySQL | `work`→工作、`life`→生活、`study`→学习、`health`→健康、`social`→社交、`entertainment`→娱乐、`travel`→出行、`other`→其他 |
| `diary_event.emotion` / `diary.mood` | MySQL | `happy`→开心、`sad`→难过、`calm`→平静、`angry`→生气、`surprised`→惊讶、`anxious`→焦虑、`moved`→感动、`neutral`→平淡（**两处共用同一套枚举，避免日记心情与事件情绪对不上**） |
| `user_memory.memory_type` | MySQL | `person`→人物、`preference`→偏好、`fact`→事实、`event`→事件、`other`→其他 |
| `chat_message.message_type` / `role` | MySQL | `text/image/audio`；`user/assistant/system` |

**落地位置**：
- 后端：`common/constant/EnumConstants.java`（含 code→中文 与 校验方法），接口返回 `code`，需要时附带 `label`
- 前端：`config/constants.js` 维护同一份映射表（本地展示用，减少请求体积），`EventTag.vue` / `MoodSelector.vue` / `DiaryCard.vue` 都从这里取中文
- Prompt：7.1 的 Prompt 已直接列出英文枚举，模型输出 code，**不要在 Prompt 里要求输出中文**

**`event_time` 拼接规则**（Prompt 只返回 `HH:mm`，需要拼成 `DATETIME`）：

```
event_time 的日期部分必须用该事件所属消息的 belong_date，再按 04:00 日切规则修正：
  HH:mm >= 04:00 → event_time = belong_date + HH:mm
  HH:mm <  04:00 → event_time = belong_date + 1 天 + HH:mm   （因为 04:00 前属于"前一天"的深夜）
同时写入 event_date = DATE(event_time)，供按日期筛选与索引使用
无法确定时间 → **event_time 留空，但 event_date 必须回填 belong_date**（因为 event_date 是 idx_user_date 联合索引的前缀字段，为空会导致 `WHERE event_date BETWEEN ...` 类日期范围查询漏掉这些事件；关联路径：`diary_event.source_turn_id` → 查 `chat_message` 表拿到 `belong_date` → 回填 `event_date`，不会瞎猜）
```

---

## 八、关键技术方案

### 8.1 前端关键技术

#### SSE 流式对话实现（微信小程序）

微信小程序没有 EventSource API，需通过 `wx.request` 的 `enableChunked` + `onChunkReceived` 手动解析：

```
utils/stream.js 核心逻辑（帧格式见 6.2）：
  1. wx.request({ enableChunked: true, ... })
  2. requestTask.onChunkReceived(buffer => {})
  3. 将 ArrayBuffer 转为字符串（注意多字节字符可能被切分，需按 UTF-8 边界处理），追加到缓冲区
  4. 按 \n\n 分割 SSE 事件块；忽略以 ":" 开头的注释行（心跳）
  5. 解析 event: / data: 两行，按事件名分发：meta（存 msgId）→ delta（按 seq 拼接）→ done / error（收尾）
  6. 断网/切后台恢复：用 msgId 调 `GET /api/chat/messages/{msgId}` 拉取最终结果（1s→3s→5s 退避，最多 30s）
```

#### 平台适配层（src/platform/wechat）

将微信专属能力封装在 platform 层，便于后续扩展其他端：
- `login.js` — 微信登录 / 手机号授权 / 头像昵称选择
- `security.js` — 端侧敏感词本地过滤（轻量，减少后端请求）
- `subscribe.js` — 订阅消息授权
- `share.js` — 分享配置（onShareAppMessage / onShareTimeline）
- `update.js` — UpdateManager 版本更新检测与提示

#### 隐私合规

- `__usePrivacyCheck__: true`（manifest.json 中开启）
- `PrivacyModal` 组件 — 隐私协议弹窗（首次启动展示）
- `wx.onNeedPrivacyAuthorization` 监听 — 触发隐私授权时机
- 协议详情页 — 隐私政策 / 用户协议（审核要求可随时查看）

#### 骨架屏与加载状态

- 页面级骨架屏：对话页、日记列表、日记详情等主要页面均配置骨架屏
- 列表 loading：上拉加载更多、下拉刷新的 loading 状态
- 空状态：EmptyState 组件统一处理无数据/无网络/搜索无结果
- 按钮 loading：提交类按钮点击后显示加载态，防止重复提交

#### 网络异常与离线兜底

- `request.js` 统一错误处理：网络错误/超时/服务端异常分别提示
- 离线检测：`wx.onNetworkStatusChange` 监听网络状态，离线时显示离线提示条
- 本地缓存策略：
  - 日记列表/详情缓存（最近 7 天，离线可查看）
  - 对话消息缓存（当天时间线，离线可浏览历史）
  - 用户信息缓存
- 离线操作队列：用户编辑日记/设置等操作在离线时暂存本地，联网后自动同步
- 重连机制：网络恢复后自动重试失败请求（幂等接口）

#### 版本更新与热修复

- `UpdateManager` 检测新版本：启动时 + 切前台时检测
- 更新策略：
  - 静默下载：后台下载新版本包，下次启动生效
  - 强制更新：关键修复弹窗提示用户立即更新
- 版本兼容性策略（**路径不带版本号**）：
  - 接口只加不减：新增字段/接口随时上；删字段、改字段含义、改枚举 = 破坏性变更
  - 破坏性变更新开路径（`/api/chat/send-v2`）或按 `X-Client-Version` 请求头在服务端分流
  - 前端统一在 `request.js` 注入 `X-Client-Version`，并在 `App.onLaunch` 拉 `GET /api/config/app` 拿到「最低支持版本」：低于则弹强制更新（`UpdateManager.applyUpdate`），收到 `40006` 也走同一套提示
  - 不引入 `/api/v1` 前缀的原因：小程序旧版本客户端存在周期由"最低支持版本 + 强制更新"控制，路径前缀并不解决旧客户端问题，反而增加长期维护成本

#### 错误监控与上报

- `App.onError` 捕获 JS 错误
- `App.onUnhandledRejection` 捕获未处理的 Promise 异常
- 错误信息带 traceId + 用户信息 + 设备信息上报后端
- 关键业务埋点：页面曝光、按钮点击、功能使用、AI 调用结果

### 8.2 后端关键技术

#### SSE 流式响应（Spring Boot）

- `SseEmitter` 实现
- Nginx 配置：`proxy_buffering off` + `proxy_read_timeout 1h` + 响应头 `X-Accel-Buffering: no`
- 心跳保活：每 15s 发一条注释行 `: keep-alive` 防止连接被中间节点断开
- 超时控制：总超时 60s，超时则正常结束并标记消息为完整

#### 内容安全审核

- 同步审核（msgSecCheck）：用户输入、昵称、日记编辑等
- 异步审核（mediaCheckAsync）：图片上传后回调
- AI 输出复审：流式输出完成后异步审核，违规则召回

#### 微信 access_token 管理

- `WechatAccessTokenService` 统一管理
- Redis 集中缓存（多实例共享，避免重复刷新）
- 提前 5 分钟刷新（防止临界过期）
- 失败重试 + 告警

#### 限流实现

- 基于 Redis + Lua 脚本实现令牌桶/计数器
- 拦截器统一拦截，按接口配置不同限流规则
- 用户级限流 + 全局限流两层

#### JWT 安全

- access_token：2h 有效期
- refresh_token：7d 有效期
- 黑名单机制：退出登录时只拉黑 **access_token**（refresh_token 保留，用户可无感换新）；注销时 **双 Token 同时拉黑**（全部设备立断，需用 code 重新验证身份才能恢复）
- 越权校验：所有业务接口必须校验数据归属 user_id

---

## 九、合规与上线准备

> **本章是上线前的硬性 checklist，必须全部完成才能提交审核。**

### 9.1 AIGC 合规

**法规依据**：《人工智能生成合成内容标识办法》（2025 年 9 月 1 日施行）

#### 显式标识
- AI 生成的文本消息右下角显示「AI 生成」标识
- 日记详情页顶部显示「本文由 AI 生成，仅供参考」提示
- AI 生成图片加水印或标注
- 分享卡片包含 AIGC 标识

#### 隐式标识（法规要求"应当"，不是"可选"）
- 库内标记：AI 生成内容 `aigc_marked = 1`，并记录生成者、模型、时间（`ai_call_log`）
- **文本**：在生成内容的文件/数据层添加隐式标识（元数据字段 + 服务提供者编码；零宽字符水印作为补充手段，不作为唯一手段）
- **导出与分享产物必须同样带标识**：导出的 PDF 写 PDF 元数据（Producer/Keywords）、长图与分享卡片写 EXIF/图片元数据，不能只做界面上的显式标识
- 不得提供任何"去除标识"的能力：用户导出、转发、二次编辑后标识仍需保留（前端不要提供"隐藏 AI 标识"开关）
- 留痕可追溯：每条 AI 生成内容能反查到 `ai_call_log` 记录（模型、token、时间、traceId）

#### 生成式 AI 服务备案
- 向网信部门提交生成式 AI 服务备案
- 准备算法备案材料
- 确保使用的基础模型已通过备案（**含 embedding 模型**）

### 9.2 资质与备案

| 事项 | 说明 | 负责方 |
|------|------|--------|
| ICP 备案 | 服务器域名必须备案 | 公司主体 |
| 小程序类目 | 选择合适的类目（工具/生活服务/笔记等），AI 类目审核更严 | 运营 |
| 主体资质 | 建议企业主体，个人主体很多类目不支持（尤其 AI 相关） | 公司 |
| 算法备案 | 生成式 AI / 深度合成算法备案 | 公司 + 技术 |
| 生成式 AI 服务备案 | 网信办备案 | 公司 + 技术 |
| **等保备案** | 涉及个人信息 + 用户内容存储，建议做**网络安全等级保护二级**测评备案（上线后 30 日内到公安备案，测评周期通常 1–3 个月，需提前启动） | 公司 + 技术 |
| **数据安全评估** | 若用户量/数据量达到监管阈值，可能触发数据出境或个人信息保护影响评估（PIA）；本项目数据全在境内，主要是 PIA | 公司 |
| **小程序隐私指引** | 在公众平台配置《用户隐私保护指引》并逐项声明采集的隐私接口（见 9.5） | 运营 |

### 9.3 小程序域名白名单

在微信公众平台 → 开发 → 开发管理 → 服务器域名中配置：

| 域名类型 | 域名 | 说明 |
|---------|------|------|
| request 合法域名 | `https://api.yourdomain.com` | 后端 API |
| uploadFile 合法域名 | `https://oss-yourdomain.aliyuncs.com` | OSS 上传域名 |
| downloadFile 合法域名 | `https://oss-yourdomain.aliyuncs.com` | OSS 下载域名 |
| socket 合法域名 | （如用 WebSocket） | 可选 |

> 注意：域名必须是 HTTPS，必须已备案，不支持 IP 地址和端口号。

### 9.4 个人信息合规

#### 隐私政策必须包含的内容
- 收集的个人信息类型及目的
- 第三方 SDK / 服务商列表（大模型服务商、云服务、统计 SDK 等）
- 向第三方提供个人信息的说明（日记内容传给大模型进行 AI 处理）
- 用户权利（查询、更正、删除、注销账号、导出数据）
- 数据存储地点与期限
- 儿童个人信息保护（如有）

#### 数据出境合规
- 严禁将用户日记/语音等个人信息直接传输到境外大模型（如 OpenAI）
- 必须使用境内已备案的大模型服务（**含 embedding 与向量库：DashVector 需选境内地域**）
- 如使用外资企业的境内服务（如微软中国 OpenAI 服务），需确认数据不出境

#### 数据留存期限（PIPL「最短必要」原则，需写进隐私政策）

| 数据 | 留存期限 | 依据/说明 |
|------|---------|----------|
| 日记正文与事件 | 用户主动删除或注销后 30 天（冷静期）内可恢复，之后物理清除 | 用户唯一有价值的资产，不主动过期 |
| 对话消息（含已删除） | 有效消息长期保留；用户删除的消息**正文立即清除**，只留 id/时间等元数据 | 见 4.3 删除语义 |
| 语音/图片原文件 | 随消息删除同步删除；未绑定业务的上传文件 24h 内清理 | 见 5.5 生命周期 |
| 每日摘要 / 长期记忆 | 长期保留，可随记忆管理页手动删除 | 删除时同步删向量 |
| AI 调用日志 | 12 个月后归档，不含 prompt 原文 | 成本看板 + 合规追溯 |
| 应用日志 | **不少于 6 个月** | 《网络安全法》要求 |
| 后台审计日志（`admin_audit_log`） | **不少于 6 个月** | 《网络安全法》+《生成式 AI 服务管理暂行办法》合规追溯要求；6 个月后归档到冷存储，不物理删除；详见 4.15 |
| 导出文件 | 7 天（`export_task.expire_at`） | 到期删 OSS 文件 |
| 注销账号数据 | 30 天冷静期后可恢复，超期物理清除或不可逆匿名化 | 见 5.3 |

#### 敏感个人信息与单独同意
- 本项目可能触及的敏感个人信息：**定位（行踪轨迹）**、**语音（生物识别特征）**、**健康/情绪类内容**（用户可能主动描述身体状况）
- 处理这些信息需要**单独同意**，不能混在"一揽子同意"里：建议在开启定位取天气、首次使用录音、以及日记中出现健康类内容提示时，分别提供独立的说明与勾选
- 未成年人：若有疑似未成年人用户，需提供监护人同意路径与更严格的默认隐私设置（日记默认不公开、不参与任何分享）

#### 第三方清单（隐私政策必须逐项列明）
- 大模型服务商（通义/豆包/文心等，含 embedding）
- 向量库（阿里云 DashVector，境内地域）
- 云服务（OSS、短信/推送等）、统计与错误监控 SDK
- 微信开放能力（登录、手机号、内容安全、订阅消息）
- 每一家都要写清：公司名称、处理目的、信息类型、是否跨境

### 9.5 隐私授权链路完整方案

```
1. 后台配置：在微信公众平台配置《用户隐私保护指引》
2. 代码开启：manifest.json 中设置 __usePrivacyCheck__: true
3. 首次检测：App.onLaunch 调用 wx.getPrivacySetting() 检查状态
4. 弹窗展示：未同意时展示 PrivacyModal，包含完整协议链接
5. 同意按钮：<button open-type="agreePrivacyAuthorization">
6. 回调处理：bindagreeprivacyauthorization 回调中继续业务流程
7. 协议入口：设置页常驻「隐私政策」「用户协议」入口
```

### 9.6 必备页面与功能（审核 checklist）

- [ ] 用户协议详情页
- [ ] 隐私政策详情页
- [ ] 账号注销入口（我的 → 设置 → 注销账号）
- [ ] 意见反馈 / 客服入口（open-type="contact"）
- [ ] 全量个人信息导出入口
- [ ] AIGC 生成内容**显式标识**（对话消息、日记、分享卡片）
- [ ] AIGC **隐式标识**（导出的 PDF / 长图元数据，且不提供去除标识的能力）
- [ ] 隐私政策逐项声明**第三方清单**（大模型、embedding、向量库、云服务、统计 SDK）
- [ ] **敏感个人信息单独同意**（定位取天气 / 录音 / 健康类内容）
- [ ] 未成年人保护（监护人同意路径、日记默认不公开）
- [ ] 后台审核台账可导出（应对监管问询，留存 ≥ 6 个月）
- [ ] 等保二级备案与测评（上线后 30 日内公安备案）

### 9.7 管理后台 / 运营端

**定位**：不是"可选摆设"，而是三个硬需求的落点 —— ① 内容安全台账（监管要求可追溯的审核记录）② AI 成本看板 ③ 用户投诉/举报处理。

| 模块 | 功能 | 对应表/接口 |
|------|------|------------|
| 登录与权限 | 独立账号密码 + 角色（super_admin / auditor / operator / viewer）+ 失败锁定 + 可选二次验证 | `admin_user`、6.12 |
| 审核工单 | 统一队列（AI 输出复审、图片异步审核、用户举报、人工抽检）；处理动作：通过/屏蔽/删除内容/封禁/警告 | `content_audit_task` |
| 用户管理 | 查询（脱敏）、封禁/解封、查看注销状态 | `user` |
| 内容查看 | 审核需要时只读查看消息/日记（**查看即审计**） | `chat_message` / `diary` |
| 配置管理 | 功能开关、AI 配额、公告、最低支持版本（下发接口 6.9） | 配置中心 |
| 数据统计 | DAU、新增、日记生成数、对话轮数、留存、AI 调用量与费用、Kafka lag | `ai_call_log` / 埋点 |

**实现与部署建议**：
- 前端独立子工程（Vue3 + Element Plus），与小程序端代码仓库分开，打包后由 Nginx 单独域名/路径提供
- 后端复用同一 Spring Boot 服务，但 `/admin-api/**` 走独立拦截器 + 独立密钥；**不要把后台接口混进小程序端的 `/api/**` 白名单**
- 上线节奏：先做"登录 + 审核工单 + 用户封禁"三件套（能应付监管与投诉），报表与配置管理后续迭代

> 时间安排见 Phase 9。
---

## 十、工程化与安全

### 10.1 部署架构（生产环境）

```
                    ┌──────────────────┐
                    │   微信小程序端    │
                    └────────┬─────────┘
                             │
                    ┌────────▼─────────┐
                    │   CDN / 静态资源  │  （可选，H5 端用）
                    └────────┬─────────┘
                             │
                    ┌────────▼─────────┐
                    │   Nginx (SLB)     │ 负载均衡 + SSL 终止
                    │   WAF 防护        │
                    └────────┬─────────┘
                             │
              ┌──────────────┼──────────────┐
              │              │              │
         ┌────▼────┐    ┌────▼────┐   ┌────▼────┐
         │ App Pod1│    │ App Pod2│   │ App Pod3│  Spring Boot (K8s/ECS)
         └────┬────┘    └────┬────┘   └────┬────┘
              └──────────────┼──────────────┘
                             │ 内网 HTTP + Kafka trigger/callback
              ┌──────────────┼──────────────┐
              │              │              │
         ┌────▼─────┐   ┌────▼─────┐   ┌────▼─────┐
         │ AI Pod1  │   │ AI Pod2  │   │ AI Pod3  │  ⚠️ Python AI Service (FastAPI)
         │ FastAPI  │   │ FastAPI  │   │ FastAPI  │  LangChain + DashVector 连接
         └────┬─────┘   └────┬─────┘   └────┬─────┘
              └──────────────┼──────────────┘
                             │
          ┌──────────────────┼──────────────────┬─────────────────┐
          │                  │                  │                 │
     ┌────▼─────┐      ┌─────▼──────┐    ┌────▼─────┐    ┌──────▼──────┐
     │ MySQL 主从 │      │ Redis 集群 │    │ OSS 对象存│    │ Kafka 集群   │
     └────┬─────┘      └────────────┘    └──────────┘    │ (3 broker)  │
          │                                               │ KRaft,无 ZK │
          │                                               └─────────────┘
     ┌────▼─────┐
     │  XXL-Job  │  分布式调度中心（定时兜底扫描）
     └──────────┘
```

> **Kafka 生产注意事项**：3 broker + `min.insync.replicas=2` + 生产者 `acks=all`；Topic 保留 7 天（便于修 bug 后回放）；把 **consumer lag** 纳入监控告警；消费者实例数 ≤ 分区数。
>
> **托管依赖**：DashVector 与 DashScope（embedding）是阿里云托管服务，**不需要在自建集群里部署节点**，但需要：① 出口网络打通（生产建议走 VPC 内网 endpoint，不走公网）② 把它们的可用性纳入降级设计（见 7.2 降级表）③ 密钥进配置中心（10.2）。

### 10.2 配置管理与密钥安全

| 配置项 | 开发环境 | 生产环境 |
|--------|---------|---------|
| 数据库密码 | `.env` 文件（gitignore） | 配置中心 / K8s Secret |
| 大模型 API Key | `.env` 文件 | 配置中心（加密存储） |
| 微信 AppSecret | `.env` 文件 | 配置中心（加密存储） |
| OSS 密钥 | `.env` 文件 | 配置中心 / 实例 RAM 角色 |
| AES 加密密钥 | `.env` 文件 | 配置中心 / KMS |
| Kafka 地址 | `localhost:9092`（docker-compose） | 配置中心（broker 列表，支持 SASL/SSL） |
| DashVector | API Key + Cluster Endpoint | 配置中心（加密存储）；集合名 `diary_memory`、维度 1024 |
| DashScope | API Key（embedding 与通义共用） | 配置中心（加密存储） |

- **严禁将密钥提交到 Git 仓库**
- 配置文件按环境分离：`application-dev.yml` / `application-prod.yml`
- 生产环境推荐使用 Nacos / Apollo 配置中心，支持热更新

### 10.3 数据库工程化

- **Flyway 迁移**：SQL 脚本版本化管理，`V1__init_schema.sql` / `V2__add_xxx_table.sql`
- **索引规范**：所有 WHERE / JOIN / ORDER BY 字段需有对应索引
- **慢查询监控**：开启 MySQL slow log，定期优化
- **软删除**：所有业务表使用 `deleted` 字段（BIGINT，0=未删除，>0 为删除时间戳），唯一索引一律带 `deleted`；日志/任务类表显式豁免（见第四章约定）
- **敏感字段加密**：手机号等 PII 字段 AES 加密存储 + 哈希索引

### 10.4 日志与监控

#### 日志
- SLF4J + Logback
- 按级别 / 模块分文件
- 每请求一个 traceId（MDC），贯穿全链路
- **日志留存不少于 6 个月**（《网络安全法》要求），热数据 30 天、冷数据归档对象存储
- 错误日志自动告警

#### 监控指标
- **业务指标**：DAU、新增用户、日记生成数、对话轮数、留存率
- **AI 指标**：调用量、token 消耗、费用、成功率、平均耗时
- **系统指标**：CPU、内存、QPS、错误率、响应时间
- **Kafka 指标**：各消费者组 **lag**、DLT 消息数、单条消息处理耗时、rebalance 次数
- **告警规则**：错误率 > 5%、AI 日费用超阈值、服务宕机、**lag 持续 > 1000 或 5 分钟不下降**、**DLT 出现新消息**、定时任务连续失败

### 10.4.5 从零搭建与启动指南（v2.5 新增）

> 以下是 **Windows 本地开发** 的完整步骤。生产环境用 K8s/ECS 部署，见 10.1 架构图。

#### Step 0：环境准备

| 工具 | 版本 | 安装验证 | 备注 |
|------|------|---------|------|
| JDK | 21+ | `java -version` | Spring Boot 4.x 最低 17（Spring Framework 7），推荐 21（虚拟线程支持） |
| Maven | 3.9+ | `mvn -v` | |
| Node.js | 20+ | `node -v` | uni-app + Vite 依赖 |
| Python | 3.11+ | `python --version` | 必须 3.11+（LangChain 某些特性要求） |
| Docker Desktop | 4.27+ | `docker version` + `docker compose version` | Windows 必须开启 WSL2；本地开发 Kafka 用 docker-compose 单节点 |
| Git | 任意 | `git --version` | |
| HBuilderX | 3.99+ | 官网下载 | uni-app 官方 IDE（也可用 CLI） |

#### Step 1：Python AI 服务（先建骨架，Java 侧依赖它）

```powershell
# 1. 创建项目目录
mkdir D:\DayLive\daylive-python-ai
cd D:\DayLive\daylive-python-ai

# 2. 初始化虚拟环境（Windows PowerShell）
python -m venv .venv
.\.venv\Scripts\Activate.ps1

# 3. 安装依赖
pip install fastapi uvicorn pydantic langchain langchain-community pydashscope kafka-python python-dotenv

# 4. 创建目录结构（按 3.2 设计）
New-Item -ItemType Directory -Force -Path app\api, app\core\chains, app\core\retrievers, app\core\prompts, app\models\shared, app\models\request, app\models\response, app\kafka, app\infra

# 5. 创建 Mock SSE 接口（先打通链路，不调真实 LLM）
# 写 app\main.py、app\api\chat.py 返回 mock 流式响应
# 详细代码见 3.2 项目结构

# 6. 本地启动（端口 8081）
uvicorn app.main:app --host 0.0.0.0 --port 8081 --reload

# 验证：curl http://localhost:8081/docs → 能看到 Swagger 页面
# 验证 SSE：curl -N -X POST http://localhost:8081/internal/ai/chat/stream -H "Content-Type: application/json" -d '{}'
```

#### Step 2：Spring Boot 后端

> **⚠️ 关于 Tomcat**：Spring Boot 4.x 默认内嵌 Tomcat（版本 11.x），**不需要单独安装 Tomcat**。`mvn spring-boot:run` 或 `java -jar app.jar` 就能起。只有生产环境需要独立 Tomcat + 多应用部署时才用 war 包 + 外部 Tomcat，本项目推荐 **内嵌 Tomcat + Docker 打包**。

```powershell
# 1. 用 Spring Initializr 生成项目（或手动创建 pom.xml）
# 版本：Spring Boot 4.x（Initializr 默认；3.5.x OSS 支持已到期，新项目勿选）
# 依赖：Spring WebFlux（WebClient 转发 SSE 用，不是 Web）、MyBatis + PageHelper、Redis、Kafka、Flyway、LangChain4j（可选，Java 侧不再直接调 LLM）
# ⚠️ 依赖版本必须匹配 SB4 的新一代 starter 线（2026-07 发布）：
#    mybatis-spring-boot-starter  4.1.0   （3.x 线适配 SB3，SB4 项目用 4.x 线）
#    pagehelper-spring-boot-starter 4.1.1 （2.x 线适配 SB3，SB4 项目用 4.x 线；Initializr 不提供，pom 手动加）
# 配置：Java 21、打包方式 jar、内嵌 Tomcat

# 2. 创建目录结构（按 3.1 设计）
mkdir D:\DayLive\daylive-spring
cd D:\DayLive\daylive-spring
# pom.xml 放在根目录；src/main/java 下按 3.1 树创建包
# src/main/resources/mapper/ + db/migration/ + application.yml

# 3. 关键配置（application-dev.yml）
#   server: port: 8080
#   spring: data: redis: host: localhost port: 6379
#   mybatis: mapper-locations: classpath:mapper/*.xml
#   kafka: bootstrap-servers: localhost:9092
#   ai: proxy: base-url: http://localhost:8081  api-key: dev-key-123
#   flyway: enabled: true  locations: classpath:db/migration

# 4. 本地启动（内嵌 Tomcat，一键启动，不需要 docker-compose）
mvn spring-boot:run

# 验证：curl http://localhost:8080/api/auth/login-by-code → 应该返回 400（业务错误）或 401（未鉴权），不是 500
# 验证 SSE 转发：先启动 Python Mock → curl -N http://localhost:8080/api/chat/send -H "Content-Type: application/json" -d '{"msg_id":"test","turn_id":"t1","content":"hello"}'
```

#### Step 3：uni-app 前端

```powershell
# 方式 A：HBuilderX（推荐新手）
# 1. 安装 HBuilderX → 文件 → 新建 → 项目 → uni-app → 默认模板（Vue3 + Vite）
# 2. 把 D:\DayLive\AI日记微信小程序-框架大纲.md 第二章的前端目录结构对照调整
# 3. 配置 manifest.json（微信小程序 AppID、getLocation 权限等）
# 4. 配置 pages.json（tabBar、分包路由）
# 5. 开发运行：运行 → 运行到小程序模拟器 → 微信开发者工具
# 6. 发行：发行 → 小程序-微信 → 生成 dist/dev/mp-weixin → 微信开发者工具打开上传

# 方式 B：CLI（推荐熟练 Vue 的开发者）
npm create degit dcloudio/uni-preset-vue#vite-ts D:\DayLive\daylive-uni
cd D:\DayLive\daylive-uni
npm install
npm run dev:mp-weixin  # 开发模式，编译产物 dist/dev/mp-weixin
npm run build:mp-weixin # 生产构建，产物 dist/build/mp-weixin
# 微信开发者工具 → 导入项目 → 目录选 dist/dev/mp-weixin
```

#### Step 4：本地依赖（Redis + MySQL + Kafka 单节点）

```powershell
# 用 docker-compose 一键起本地依赖（不包含三个应用，应用在 IDE 里本地调试）
# 创建 docker-compose-local.yml（放在 D:\DayLive\daylive-infra）
docker compose -f docker-compose-local.yml up -d

# 验证：
# Redis:  redis-cli ping → PONG  （默认 6379）
# MySQL:  mysql -h localhost -P 3306 -u root -p123456 -e "SELECT 1"  （Flyway 自动建表）
# Kafka:  docker exec -it kafka kafka-topics.sh --bootstrap-server localhost:9092 --list
#         （应该能看到 5 个 trigger topic + 1 个 callback topic，没有就手动创建）
# 微信开发者工具 → 详情 → 本地设置 → 勾选「不校验合法域名」（否则调不到 localhost:8080）
```

**docker-compose-local.yml 最小示例**（只含依赖，应用本地起）：

```yaml
version: '3.8'
services:
  redis:
    image: redis:7-alpine
    ports: ["6379:6379"]

  mysql:
    image: mysql:8.0
    ports: ["3306:3306"]
    environment:
      MYSQL_ROOT_PASSWORD: 688748
      MYSQL_DATABASE: ai_diary
    volumes: ["mysql_data:/var/lib/mysql"]

  kafka:
    image: bitnami/kafka:3.6
    ports: ["9092:9092"]
    environment:
      KAFKA_NODE_ID: 1
      KAFKA_LISTENERS: PLAINTEXT://:9092,CONTROLLER://:9093
      KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://localhost:9092
      KAFKA_LISTENER_SECURITY_PROTOCOL_MAP: PLAINTEXT:PLAINTEXT,CONTROLLER:PLAINTEXT
      KAFKA_CONTROLLER_LISTENER_NAMES: CONTROLLER
      KAFKA_PROCESS_ROLES: broker,controller
      KAFKA_CONTROLLER_QUORUM_VOTERS: 1@localhost:9093
      ALLOW_PLAINTEXT_LISTENER: "yes"
      KAFKA_NUM_PARTITIONS: 3
      KAFKA_DEFAULT_REPLICATION_FACTOR: 1
    volumes: ["kafka_data:/bitnami/kafka"]

volumes:
  mysql_data:
  kafka_data:
```

#### Step 5：Docker 一键全量打包（可选，本地不想装工具时）

> **生产用 K8s，本地联调用 Docker compose**。三个应用各自一个 Dockerfile + docker-compose.yml 编排。

**Python AI 服务 Dockerfile**（`D:\DayLive\daylive-python-ai\Dockerfile`）：

```dockerfile
FROM python:3.11-slim
WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY . .
EXPOSE 8081
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8081"]
```

**Spring Boot Dockerfile**（`D:\DayLive\daylive-spring\Dockerfile`）：

```dockerfile
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline    # 利用 Docker 缓存层
COPY src ./src
RUN mvn package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

**docker-compose-all.yml**（三个应用 + 依赖，全量打包）：

```yaml
version: '3.8'
services:
  # —— 基础依赖 ——
  redis:          # 同 Step 4
  mysql:          # 同 Step 4
  kafka:          # 同 Step 4

  # —— 应用 ——
  ai-python:
    build: D:\DayLive\daylive-python-ai
    ports: ["8081:8081"]
    environment:
      - DASHSCOPE_API_KEY=sk-xxx
      - KAFKA_BOOTSTRAP_SERVERS=kafka:9092
      - PYTHON_ENV=dev
    depends_on: [kafka]

  ai-java:
    build: D:\DayLive\daylive-spring
    ports: ["8080:8080"]
    environment:
      - SPRING_PROFILES_ACTIVE=docker
      - REDIS_HOST=redis
      - MYSQL_HOST=mysql
      - KAFKA_BOOTSTRAP_SERVERS=kafka:9092
      - AI_PROXY_BASE_URL=http://ai-python:8081
      - AI_PROXY_API_KEY=dev-key-123
    depends_on: [ai-python, redis, mysql, kafka]

  # —— 小程序前端（H5 开发调试可选，微信小程序不需要）——
  # miniapp-h5:
  #   image: nginx:alpine
  #   ports: ["80:80"]
  #   volumes: ["./daylive-uni/dist/build/h5:/usr/share/nginx/html"]
  #   depends_on: [ai-java]
```

一键启动：
```powershell
cd D:\DayLive\daylive-infra
docker compose -f docker-compose-all.yml up -d --build
# 等镜像拉取 + 构建，第一次几分钟，之后秒起
docker compose ps        # 看三个应用是否 healthy
docker compose logs -f ai-java   # 看 Java 日志
docker compose logs -f ai-python # 看 Python 日志
# 微信开发者工具 → 导入 dist → 不校验域名 → 就能调了
```

#### Step 6：生产 Nginx 反向代理（微信小程序必须 HTTPS）

> **为什么需要 Nginx**：① 微信小程序强制 HTTPS，后端 Spring Boot 配 SSL 麻烦且证书管理难 ② SSL 终止放在 Nginx，后端 HTTP 通信 ③ 负载均衡 ④ SSE 特殊配置（不能缓冲）

**Nginx 关键配置**（`nginx.conf` 小程序域名 `api.aidiary.com`）：

```nginx
upstream aidiary_backend {
    server 10.0.0.11:8080;   # Spring Boot Pod
    server 10.0.0.12:8080;   # 生产至少 2 个 Pod 做负载
    # 注意：Python AI 服务**不对外暴露**，Nginx 只转发到 Java，Java 再调 Python
}

server {
    listen 443 ssl;
    server_name api.aidiary.com;

    # SSL 证书（阿里云/腾讯云申请，或 Let's Encrypt）
    ssl_certificate     /etc/nginx/ssl/api.aidiary.com.pem;
    ssl_certificate_key /etc/nginx/ssl/api.aidiary.com.key;

    # WAF 基础防护（可选，生产用阿里云 WAF 托管版）
    # 拒绝常见攻击路径
    location ~* \.(php|asp|aspx|jsp|cgi|pl)$ { deny all; }

    # SSE 对话接口（关键！不能缓冲）
    location /api/chat/send {
        proxy_pass http://aidiary_backend;
        proxy_http_version 1.1;
        proxy_set_header Connection '';
        proxy_buffering off;          # ⚠️ SSE 必须关缓冲，否则小程序收不到分片
        proxy_cache off;
        proxy_read_timeout 3600s;     # 流式可能持续 1 分钟以上
        proxy_send_timeout 3600s;
        chunked_transfer_encoding off;
    }

    # 其他普通接口
    location /api/ {
        proxy_pass http://aidiary_backend;
        proxy_http_version 1.1;
        proxy_set_header Connection '';
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_read_timeout 60s;
    }

    # WebSocket（如果将来用 WebSocket 替代 SSE）
    # location /ws/ { proxy_pass http://aidiary_backend; proxy_http_version 1.1; proxy_set_header Upgrade $http_upgrade; proxy_set_header Connection "upgrade"; }
}

# HTTP → HTTPS 强制跳转
server {
    listen 80;
    server_name api.aidiary.com;
    return 301 https://$host$request_uri;
}
```

**Nginx 用 Docker 启动（生产单机版示例）**：

```yaml
# docker-compose-prod.yml
services:
  nginx:
    image: nginx:alpine
    ports: ["80:80", "443:443"]
    volumes:
      - ./nginx.conf:/etc/nginx/nginx.conf:ro
      - ./ssl/:/etc/nginx/ssl/:ro   # 证书文件放这里
    depends_on: [ai-java-pod1, ai-java-pod2]
```

#### Step 7：微信小程序 mp 后台配置（上线卡点）

> **生产必须配，开发可以先跳过**：
> 1. 登录 mp.weixin.qq.com → 开发管理 → 开发设置 → **服务器域名**
> 2. request 合法域名：`https://api.aidiary.com`
> 3. uploadFile/downloadFile 合法域名：同上
> 4. socket 合法域名（如果用 WebSocket）：`wss://api.aidiary.com`
> 5. 接口设置 → **getLocation** 申请开通（见 Phase 0 checklist）
> 6. 隐私协议 → **已配置**（manifest.json `__usePrivacyCheck__` + 后台上传《用户隐私保护指引》）

#### 架构总结：哪个组件做什么

| 组件 | 端口（本地） | 职责 | Docker 化 | 说明 |
|------|------------|------|----------|------|
| **Python AI 服务** | 8081 | Prompt 组装、LangChain 执行、embedding、DashVector 读写 | ✅ Dockerfile 现成 | 只调 Java 回传的 payload，不碰业务库 |
| **Spring Boot** | 8080 | 鉴权/越权/限流/审核、SSE 转发、任务状态机、业务 CRUD | ✅ Dockerfile 现成 | 内嵌 Tomcat，**不需要单独装 Tomcat** |
| **Nginx** | 80/443（生产） | SSL 终止、负载均衡、SSE 不缓冲配置 | ✅ nginx.conf 现成 | Python 不对外暴露，Nginx 只转发到 Java |
| **MySQL 8.0** | 3306 | 业务库（Java 读写） | ✅ docker-compose-local.yml | Flyway 自动建表 |
| **Redis** | 6379 | Token、上下文、分布式锁、有效 ID 白名单 | ✅ docker-compose-local.yml | Python 只读 |
| **Kafka** | 9092 | AI trigger/callback topic + 业务 topic | ✅ docker-compose-local.yml | 生产至少 3 broker |
| **DashVector** | - | 向量库（Python 读写） | ❌ 阿里云托管，不用自建 | 需要出口网络打通 |
| **uni-app 前端** | - | 小程序代码 | ❌ 编译产物上传微信平台 | 生产不部署在自己服务器 |

#### 关于 Tomcat 的最终说明

> **本项目推荐内嵌 Tomcat + Docker 打包**，理由：
> 1. Spring Boot 4.x 默认内嵌 Tomcat 11.x，版本匹配、配置简单
> 2. `mvn package` 产出 jar → `java -jar app.jar` 一键起，Dockerfile 只两行
> 3. 独立 Tomcat 需要：下载 Tomcat → 配置 server.xml（端口、JDK 路径、日志）→ 打包 war → 放 webapps → 配置环境变量。适合一个 Tomcat 部署多个 war 的场景，本项目单服务没必要
> 4. 如果**必须用独立 Tomcat**（比如公司运维规范强制），步骤：
>    - pom.xml `<packaging>war</packaging>` + SpringBootServletInitializer
>    - 下载 Tomcat 10 → 修改 conf/server.xml 的 port/redirectPort
>    - 把 target/xxx.war 放进 Tomcat/webapps/
>    - `bin/startup.bat`（Windows）启动，日志在 logs/catalina.out
>    - 好处：Tomcat 自带管理页；坏处：多一层运维复杂度

---

> **文档版本**：v2.6（新增 10.4.5 从零搭建与启动指南）

### 10.5 安全设计

| 安全项 | 方案 |
|--------|------|
| 越权访问 | 所有查询/修改接口校验数据归属 user_id |
| SQL 注入 | MyBatis 使用 `#{}`，动态 SQL 用标签，严禁字符串拼接 |
| XSS | 用户输入输出转义，富文本白名单过滤 |
| CSRF | JWT + Referer 校验 |
| 接口限流 | 用户级 + 全局限流（Redis 令牌桶） |
| 敏感数据 | 手机号加密存储、日志脱敏（138****1234） |
| HTTPS | 全站 HTTPS，HSTS |
| 密码/密钥 | 不存储明文密码（本项目微信登录无密码），密钥用配置中心 |

### 10.6 测试策略

| 测试类型 | 范围 | 工具 |
|---------|------|------|
| 单元测试 | Service 层核心逻辑、工具类、Prompt 解析 | JUnit 5 + Mockito |
| 接口测试 | API 全量覆盖，含越权/限流/参数校验 | Postman / JMeter |
| Prompt 回归测试 | 固定测试集，验证 AI 输出格式与质量 | 自建测试框架 + 自动评估 |
| 内容安全测试 | 违规内容是否被正确拦截 | 手工 + 自动化 |
| 性能测试 | 并发用户数、接口响应时间、AI 调用耗时 | JMeter / k6 |
| 安全测试 | SQL 注入、越权、XSS、敏感信息泄露 | 渗透测试 + 代码审查 |

---

## 十一、开发阶段规划

### Phase 0：前置准备（审核/资质/配置）

> 建议在代码开发前同步启动，否则开发完也无法上线。

- [ ] 小程序主体注册 + 类目审核
- [ ] ICP 备案 + 域名
- [ ] 微信开放平台账号 + 小程序 AppID
- [ ] **mp 后台「开发管理 → 接口设置」申请开通 `getLocation` 等需后台审批的隐私接口权限**（2022 年起必填单独申请，审核看类目资质；manifest.json 里声明了 `requiredPrivateInfos:["getLocation"]` 但**只写代码不申请接口权限是无法调起的**）；`scope.record` 属于**运行时授权**（用户首次使用录音时弹窗获取，`wx.authorize({scope:'scope.record'})`），不需要后台单独申请
- [ ] 大模型服务申请（国内已备案模型）
- [ ] OSS / 云服务器购买
- [ ] 生成式 AI 服务备案 / 算法备案（启动申请，审核周期长）
- [ ] 《用户隐私保护指引》《用户协议》文案撰写

### Phase 1：项目脚手架与基础能力

- 前后端项目初始化
- 数据库建表 + Flyway 迁移
- MyBatis + PageHelper 配置
- Redis 集成
- 统一返回 / 全局异常 / 工具类
- 小程序基础框架搭建（uni-app + tabBar + 分包配置）
- 基础 UI 组件库搭建

### Phase 2：用户登录与合规基础

- 微信授权登录（code2Session + JWT）
- 隐私协议弹窗 + 协议详情页
- 头像昵称设置（chooseAvatar + nickname 输入）
- 内容安全 msgSecCheck 接入（文本审核）
- 手机号绑定（新版 getPhoneNumber）
- 账号注销（软删除 + 冷静期）
- 越权校验框架 + 基础限流

### Phase 3：基础对话与媒体（⚠️ v2.5 重构：加 Python AI 服务阶段）

#### Phase 3a：Python AI 服务骨架（并行启动，Java 侧依赖）
- FastAPI 项目初始化 + Dockerfile + docker-compose（Python 3.11 + LangChain + DashScope + Kafka-Python）
- Python AI 服务 `/internal/ai/chat/stream`（POST）返回 Mock SSE 流（不调真实 LLM，先打通链路）
- Java AiProxyService + WebClient 转发层打通（Java → Python SSE → Java → 小程序）
- Python 侧 `/internal/ai/cancel` + Java 取消链路（双跳反向）
- Kafka 本地单节点 + 5 个 trigger topic + 1 个 callback topic 创建
- Python consumer 注册（消费 trigger，先只打日志）
- Java AiCallbackConsumer 注册（消费 callback，先只打日志）

#### Phase 3b：Java 侧对话 + 媒体
- 当天时间线（`GET /api/chat/today` 自动创建 + 04:00 日切换行）
- 文字消息收发 + 流式输出（SSE，**Java 侧不再直接调 LlmClient，改调 AiProxyService**）+ `belong_date` 落库
- 小程序端 SSE 解析（onChunkReceived）+ 取消生成（调 Java → 通知 Python）
- AI 调用日志记录（ai_call_log，由 Java AiCallbackConsumer 在 callback 时写入）
- OSS 直传（图片）
- 图片消息 + mediaCheckAsync 异步审核 + 回调
- 语音消息 + 云端 ASR
- 断流续传机制
- 消息治理：删除（级联回收事件/记忆/摘要）/ 不写入日记 / 清空上下文

### Phase 4：日记核心功能（⚠️ v2.5 改为投递 Kafka → Python 执行）

- **Phase 4a：Python 侧事件提取 + 日记生成 Chain**
  - `event_extract_chain`（with_structured_output + pydantic EventExtractResult）
  - `diary_chain`（with_structured_output + pydantic DiaryGenerateResult，含 exclude_turn_ids 过滤）
  - `api/diary.py` POST `/internal/ai/diary/generate`（Python 非流式返回结构化 JSON）
  - Python Kafka consumer 注册：消费 `ai.diary.generate.trigger` / `ai.event.extract.trigger` → 执行 → 投 callback
- **Phase 4b：Java 侧日记**
  - 事件提取：对话后批量投递 `ai.event.extract.trigger` → Python callback 落 diary_event → Java 侧 event_date 回填 belong_date
  - 日记生成：5.8 定时任务投递 `ai.diary.generate.trigger`（payload 含 exclude_turn_ids）→ Python callback → Java AiCallbackConsumer 更新 async_retry_task + 落 diary 行 + 置 generated_at
  - 日记重新生成（三重触发源）
  - 日记列表 / 详情 / 日历视图 / 心情天气编辑 / 软删除 / 全文搜索 / 统计

### Phase 5：AI 记忆系统（⚠️ v2.5 Python 侧全实现，Java 侧只投 trigger + 管理状态机）

#### Phase 5a：Python 侧记忆/向量/召回全栈
- `memory_extract_chain` + `summary_chain`（with_structured_output + pydantic）
- `hybrid_retriever.py`（DashVector Top20 + 关键词 Top20 → 融合 → Top10，**含白名单安全过滤**）
- `infra/llm_factory.py`（模型工厂 + 自动降级 + 按任务选模型）
- `infra/dashvector_client.py`（DashVector 封装：upsert/delete/query，按 user_id partition）
- `infra/dashscope_client.py`（text-embedding-v3，1024 维，批量）
- Python Kafka consumer 注册：消费 `ai.memory.extract.trigger` / `ai.daily.summary.trigger` / `ai.memory.embedding.trigger` → 执行 → 投 callback
- `retrievers/keyword_retriever.py`（关键词抽取）
- `core/truncation.py`（Token 截断策略，优先级：老消息→摘要→低重要度记忆）

#### Phase 5b：Java 侧记忆业务（CRUD + 状态机）
- 每日摘要生成：投递 `ai.daily.summary.trigger` → Python callback 覆盖 daily_summary（recalc_status 置 0）
- 长期记忆提取：投递 `ai.memory.extract.trigger` → Python callback 落 user_memory → 投递 embedding trigger
- 记忆召回：**Java 不再执行召回逻辑**，对话时 payload 里带 `valid_memory_ids`（从 Redis 读）给 Python，Python 侧 `HybridRetriever` 完成召回
- 记忆管理页（列表/新增/编辑/删除）
- 记忆向量重建：Java 投递 `ai.memory.embedding.trigger`（补 embedding_status != 1）→ Python 调 DashVector upsert
- 向量对账：Java 读 MySQL 有效集合 → 刷新 Redis `user:valid_memories:{userId}` → Python 侧 retriever 二次过滤兜底 → callback 回传差集 → Java 落 embedding_status
- **向量一致性三联动（Java+Python 协作）**：删除记忆/消息 → Java 软删 + 投 embedding_delete callback → Python 删 DashVector 向量 → Java AiCallbackConsumer 更新 embedding_status=0
- 用户配额管理 + 限流完善

### Phase 6：订阅消息与提醒

- 订阅消息模板申请
- 订阅授权流程
- 订阅额度管理（subscribe_record 表，唯一键 + 原子扣减）
- 定时推送任务（每分钟扫描，按 timezone 折算 + 联合索引）
- 推送幂等与日志（subscribe_push_log 唯一键占位）
- 提醒设置页（开关 + 时间选择）
- 订阅消息点击事件回调处理（`/api/wechat/callback`）

### Phase 7：引入 Kafka（边学边写，不阻塞主线）

> 前置：Phase 3–6 的异步链路已用 `async_retry_task` + 定时扫描跑通（此时系统完全不需要 Kafka）。本阶段只做"加速"，不做"替换"。

- 本地起单节点 Kafka（KRaft，`docker-compose.kafka.yml`），显式创建 `diary.event.extract` 等主题
- `AsyncTaskPublisher` 抽象 + `KafkaAsyncTaskPublisher` 实现（写表 → 发消息）
- 只接一个消费者（建议 `AsrConsumer` 或 `EventExtractConsumer`）跑通手动 ack + 幂等抢占
- `TaskStateService`：`status=0` 条件更新（幂等闸门）、`lock_until` 超时回收、乐观锁状态流转
- 死信主题 `diary.async.dlt` + `DefaultErrorHandler` + DLT 告警
- lag 监控接入（10.4），压测调 `concurrency` 与分区数
- **全程保留定时扫描兜底**，并演练"停掉 Kafka 系统只是变慢"的降级验证

### Phase 8：体验增强

- 新手引导页
- 后端渲染导出（长图 / PDF / 纯文本）+ `export_task` 进度轮询
- 分享卡片（后端渲染，含 AIGC 标识）+ onShareAppMessage
- 全量个人数据导出（PIPL 可携带权）
- 历史时间线回看（昨天/更早，只读）
- 搜索增强（多维度筛选）
- 配置下发接口（功能开关 / 协议链接 / 客服入口）
- 埋点与前端错误上报接入（`/api/track/**`）
- 意见反馈 / 客服入口
- 版本更新提示（UpdateManager）

### Phase 9：管理后台（运营与审核）

> 前置：Phase 2–6 已产生真实内容与工单需求。**至少要能应付"监管问询 + 用户举报"**，所以不要拖到最后。

- 后台账号体系：`admin_user` + 独立 JWT + 角色（super_admin / auditor / operator / viewer）+ 登录失败锁定
- 审核工单：`content_audit_task` 队列列表 + 处理动作（通过/屏蔽/删除内容/封禁/警告）
- 用户管理：脱敏查询、封禁/解封、注销状态查看
- 内容只读查看（审核用途）+ **操作审计日志**（谁看了什么、改了什么，留存 ≥ 6 个月）
- 配置管理：功能开关 / AI 配额 / 公告 / 最低支持版本（对接 6.9 下发接口）
- 统计报表：DAU、日记数、AI 调用量与费用、Kafka lag 概览
- 部署：独立前端子工程（Vue3 + Element Plus），`/admin-api/**` 走独立拦截器 + IP 白名单/VPN

### Phase 10：工程化与上线

- Docker 容器化
- Kafka 集群化部署（3 broker + `min.insync.replicas=2`）+ 主题初始化脚本
- CI/CD 流水线
- 监控告警接入（Prometheus + Grafana / 云监控，含 Kafka lag 与 DLT）
- 压力测试 + 性能优化
- 安全审计 + 渗透测试
- 等保二级测评备案（提前 1–3 个月启动）
- 小程序代码审核提审
- 灰度发布
- 正式上线 + 运营数据监控

---

> **文档版本**：v2.5
> **最后更新**：2026-10-12

### 变更记录

**v2.5（⚠️ 架构重大变更：单体 → Java + Python 双服务）**

> **变更概要**：AI 核心能力（Prompt 组装、多模型路由、LangChain 结构化输出、记忆混合召回、Token 截断、embedding）从 Java 后端迁移到**独立 Python AI 微服务**（FastAPI + LangChain）。Java 侧只做业务权威（鉴权/越权/限流/审核/任务状态机），AI 密集任务通过 Kafka trigger topic 投递 → Python 执行 → Python 投 callback topic → Java 消费落库。

- **1.1 技术栈**：新增 Python 3.11 + FastAPI + LangChain 行；新增"服务边界"段落（Java=业务权威/Python=AI 执行器）
- **1.2 架构图**：新增 Python AI Service Pod；两条通信线（内网 HTTP + Kafka trigger/callback）
- **1.3 Java↔Python 通信契约（新增）**：
  - 同步 REST 6 个内部接口（chat/stream、chat/complete、diary/generate、memory/recall、memory/embedding、cancel）
  - Kafka 7 个 topic（5 trigger + 1 callback + 2 业务侧 asr/subscribe）
  - 枚举/结构体共享方案（JSON Schema + 双侧 codegen）
  - Python 侧 DashVector 安全边界（白名单二次过滤、delete/注销冷静期排除、exclude turn 过滤）
- **1.4 已有修复→新架构映射表（新增）**：18 项修复逐一标注在 Java 保留/Python 重写/双侧重写
- **3.1 Java 模块树**：`config/AiConfig.java` → `config/AiProxyConfig.java`（只存 Python AI 服务地址/API Key）；**新增 `modules/ai/`**（AiProxyService + AiCallbackConsumer + 5 个 DTO/VO）
- **3.2 Python AI 服务目录结构（新增）**：完整 app/api/core/models/kafka/infra + docs/shared/schemas + Dockerfile + requirements
- **4.x**：不变（Java 侧仍是唯一数据写者）
- **5.1 对话流程**：删除"召回长期记忆 + 组装 Prompt + 调用大模型"三步骤 → 改为"组装 AiChatRequest payload → 调 AiProxyService.chatStream() → Java WebClient 转发 Python SSE → 取消链路双跳反向"
- **5.8 任务清单**：AI 密集任务全部改为"Java 投递 Kafka trigger → Python 执行 → Python 投 callback → Java 消费更新 async_retry_task"（日记生成/摘要/记忆提取/事件提取/向量重建）；向量对账改为"Java 读 MySQL 有效集合 + 刷新 Redis 白名单 → Python 对比 DashVector 差集 → callback 回传"
- **5.9.1 Kafka 主题设计**：重构为 5 个 trigger topic（ai.memory.extract.trigger / ai.daily.summary.trigger / ai.event.extract.trigger / ai.memory.embedding.trigger / ai.diary.generate.trigger）+ 1 个 callback topic（ai.result.callback，唯一回传通道）+ 2 个业务侧 topic（asr/subscribe push）；Java 消费组前缀 ai-java-、Python 前缀 ai-python-
- **6.2 SSE 事件契约后新增"Java→Python SSE 转发层"**：WebClient 配置、帧格式对齐、取消链路双跳反向、7 项关键实现细节
- **7.4 改写为 Python LangChain 组件设计**：删除 Java 侧 LlmClient/EmbeddingClient 接口 → 改为 Python 侧 llm_factory.py + 5 个 LangChain Chain（全部 with_structured_output + pydantic）+ HybridRetriever（含白名单安全过滤）+ DashVector 封装 + Python 侧安全过滤清单
- **10.1 部署图**：Spring Boot Pod 旁边加 Python AI Service Pod；Java ↔ Python 内网 HTTP + Kafka
- **11 Phase 规划重构**：Phase 3a（Python AI 服务骨架，并行启动）→ Phase 3b（Java 侧对话+媒体）；Phase 4a（Python 侧事件提取+日记生成 Chain）→ Phase 4b（Java 侧日记业务）；Phase 5a（Python 侧记忆/向量/召回全栈）→ Phase 5b（Java 侧记忆业务）
- **兼容性**：Python 不连业务库（MySQL）、不写业务表、不对外暴露接口；向量库访问权转移到 Python；枚举/结构体用 JSON Schema 共享，禁止双侧硬编码漂移；async_retry_task 状态机仍由 Java 侧管理，Python 不感知
- **状态机收口**：`diary` 新增 `generated_at`（V3 迁移随建）+ 重新生成三触发源（删除 / 不进日记 / 生成后继续聊天）；5.1 恢复判定改为**三条都相对 `generated_at` 的相对条件**（原绝对条件会导致"删过一次消息后 status 永远回不到 1"）
- **生成期竞态修复**：5.1 状态机分支补 `status=0 生成中` 的处理 —— 生成完成回写时按 `async_retry_task.payload.startedAt` 二次校验，有新消息则写 `status=3` 而非 1
- **exclude 语义泄漏修复**：exclude 同步软删该轮 `diary_event`、重生成按 turn 过滤、include 同步恢复；过滤 SQL 由 `NOT IN` 改为 **相关子查询 `NOT EXISTS` + 显式保留手动事件**（`NOT IN` 遇 NULL 会静默丢弃全部事件）；exclude 同时置 `daily_summary.recalc_status = 1`
- **审核兜底补齐**：5.4 新增 fail-close 策略（同步场景一律拦截 + 50010 + 降级提示；异步场景暂不召回 + 告警）与**语音专条**；5.8 新增「审核补扫任务」（每小时，覆盖语音/AI 输出/**图片 mediaCheckAsync 滞留**）
- **审计日志落地**：新增 4.15 `admin_audit_log`（14 字段 + 脱敏快照 + 6 个月留存 + 冷归档）、`AdminAuditLogMapper.xml`、`V3__add_admin_audit_log_and_generated_at.sql`、6.12 查询与导出接口；写入策略为 `REQUIRES_NEW` 独立事务 + 写失败不回滚主操作 + 告警 + **补偿落 `async_retry_task(task_type=audit_log_compensate)`**
- **其他**：`chat_message` 补 `updated_at`；`diary_event.event_date` 改为**不可空**（无法确定 `event_time` 时按 `source_turn_id → chat_message.belong_date` 回填）；`async_retry_task.task_type` 枚举补齐 `audit_rescan` / `audit_log_compensate`；Phase 0 补充「mp 后台接口设置申请 `getLocation`」并区分 `scope.record` 属运行时授权

**v2.3**
- **向量召回落地为阿里云 DashVector（托管）+ DashScope `text-embedding-v3`**：1.1 技术栈新增行；3.1 `memory` 模块补 `MemoryRecallService` / `MemoryEmbeddingService` / `vector/`（`VectorStoreClient` + DashVector 实现），`ai/client` 补 `EmbeddingClient`（由"可选"改为**必选**）
- 4.6 `user_memory` 补 `embedding_id` / `embedding_status` / `embedding_model`，并写明**删除记忆/消息必须级联删向量**（否则已删内容仍会被召回）
- 7.2 召回算法重写为**混合召回**（向量 Top20 + 关键词 Top20 → 融合 → Top10）+ 降级/冷启动表；7.4 补向量库规范（partition、维度、正文只在 MySQL）；5.8 新增「记忆向量重建」与「向量对账」两个定时任务；`ai_call_log.call_type` 与 `async_retry_task.task_type` 补 `embedding` / `memory_embedding`
- **合规补强**：隐式标识从"可选"改为法规口径的"应当"（含导出 PDF 元数据、图片 EXIF，且不得提供去标识能力）；9.2 补等保二级备案、数据安全评估、隐私指引；9.4 新增「数据留存期限」表与「敏感个人信息单独同意」（定位/语音/健康内容）及第三方清单要求
- **管理后台补齐落地件**：新增 4.13 `content_audit_task`（统一审核工单：AI 复审/图片审核/举报/抽检）与 4.14 `admin_user`（与小程序用户完全隔离、角色模型、独立 JWT、审计要求）；3.1 `admin` 模块补 Auth/Audit/Config/Stats 与审计拦截器；新增 6.12 `/admin-api/**` 接口清单；9.7 重写为可执行的模块表 + 部署建议
- **OSS 权限与生命周期**：Bucket 改**私有读**，前端展示用后端签发临时签名 URL，`mediaCheckAsync` 单独签 30 分钟 URL；DB 只存 objectKey；新增媒体生命周期表（删除级联清文件、孤儿文件 24h 清理、审核驳回即删、导出 7 天过期）+ `MediaLifecycleService` + `media_cleanup` 任务
- **字段映射与审核流转**：新增 7.5「枚举字典与字段映射」（DB 存英文 code、前端映射中文、Prompt 与库内 code 对齐）与 `event_time` 拼接规则（按 belong_date + 04:00 日切修正）；5.4 新增「审核状态流转」表，明确图片/语音入库即"审核中"、`audit_status != 2` 不得进入日记/摘要/记忆
- Phase 规划重排：`Phase 7：引入 Kafka`、`Phase 8：体验增强`、**新增 `Phase 9：管理后台`**、`Phase 10：工程化与上线`（含等保测评前置）

**v2.2**
- **消息队列定型为 Apache Kafka（KRaft）**：1.1 技术栈、1.2 架构图、10.1 部署图同步更新；新增 5.9「Kafka 落地方案与学习路线」（主题设计、本地 docker-compose、Spring 配置、8 个概念、7 个坑、5 步推进顺序）
- 明确 **Kafka 只做触发，`async_retry_task` 仍是唯一状态机与兜底**：先写表再发消息、消费端 `status=0` 条件更新做幂等、长退避交回定时任务、DLT 承接最终失败；`async_retry_task` 补 `locked_by` / `lock_until` / `version`
- 3.1 后端：`async_task` 模块补 `publisher/`、`consumer/`、`TaskStateService`、`KafkaTopicConstants`；新增 `config/KafkaConfig`
- 接口版本化定型为**不带版本前缀**：第 6 章新增 `X-Client-Version` 约定与 `40006 客户端版本过低` 错误码；8.1 改写为「只加不减 + 破坏性变更新开路径/请求头分流 + 配置中心下发最低支持版本 + `UpdateManager` 强制更新」
- 监控补 Kafka lag / DLT / rebalance 告警；日志补"留存不少于 6 个月"

**v2.1**
- 对话模型改为「当天时间线（单窗口）」：`chat_session` 一天一行（`uk_user_date`）、页面视觉连续 + 数据按 04:00 日切分；移除会话列表页/分包与创建、详情、删除会话接口
- 消息治理：新增消息级删除（级联回收事件/记忆/摘要 + 媒体删除）、「不写入日记」、取消生成、清空上下文；新增 `MessageActionSheet.vue`
- 新增 **SSE 事件契约**（`meta`/`delta`/`done`/`error` + 心跳 + 幂等重放 + 取消），并明确"统一返回格式"的例外与流前/流后错误边界
- 日记聚合口径改为按 `chat_message.belong_date`（新增字段 + `idx_user_belong` 索引）；定时任务全部改到 04:00 日切点之后（摘要 04:10 / 日记 04:20 / 记忆 04:30）
- 软删除统一为 `deleted BIGINT`（0=未删除，>0 为删除时间戳），唯一索引一律带 `deleted`；并显式列出豁免表
- 补齐缺件：`share`、`app_config`、`track` 模块，`AsrService`、`DiaryExportService`、`WxCryptoUtils`、`SubscribePushLog` 三层；新增 `export_task` 表与全量数据导出接口
- 订阅推送加固：`subscribe_record` 唯一键 + 额度原子扣减、`subscribe_push_log` 唯一键占位防重复推送、提醒扫描按 `timezone` 折算 + `idx_remind` 索引
- 其他：`msg_id` 幂等键改为 `(user_id, msg_id)`；首字节超时的占位消息先入库并返回 `msgId`；`diary` 增加 `version` 乐观锁与「需重新生成」状态；manifest 补 `networkTimeout`/`lazyCodeLoading`

**v2.0**
- 平台声明与 `platform/` 适配层、AIGC 与资质合规章节、订阅消息额度模型、小程序端 SSE 实现方式、隐私授权链路、管理后台与测试策略

### 待办（框架已自洽，剩下的是"做的时候再定"）

前几轮列出的结构性问题（MQ 定位、`/api/v1`、任务执行锁、向量召回、隐式标识、等保/留存期限/单独同意、管理后台落地件、OSS 权限与文件回收、枚举字典与审核流转）**均已落盘**。剩余项都属于实现期细节，不阻塞开工：

- **注销功能已定稿，不再细化**：按现有设计（软删除 + 30 天冷静期 + 两条撤销路径 + 超期物理清除含 DashVector partition）执行，交互文案与边缘场景不再展开
- 向量对账/重建任务的**批量大小与限流参数**需按 DashVector 实际配额压测后确定
- Kafka 分区数与 `concurrency` 的最终取值需按压测结果调整（起步值已给）
- 管理后台前端子工程的**仓库与发布方式**（同仓 monorepo vs 独立仓库）待团队规范确认
- 未成年人保护的具体产品形态（监护人同意 / 青少年模式）需产品决策后再补章节
