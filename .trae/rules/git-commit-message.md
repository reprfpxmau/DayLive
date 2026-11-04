---
alwaysApply: true
scene: git_message
---

# Git Commit Message 生成规则

## 格式（必须严格遵守）

```
<type>(<scope>): <subject>

<body>

```

全部使用**中文**，subject 和 body 禁止英文。

## type 取值

| type | 使用场景 |
|------|---------|
| feat | 新功能（包括从 mock 接真实接口、重构后实现完整功能） |
| fix | bug 修复 |
| refactor | 重构（既不是新功能也不是修 bug，纯代码结构/命名/拆分调整） |
| docs | 文档变更（注释、README、大纲） |
| style | 代码格式（空格、分号、缩进，不影响逻辑） |
| perf | 性能优化 |
| test | 测试用例增删改 |
| build | 构建/依赖变更（pom.xml、package.json、Dockerfile） |
| ci | CI/CD 配置 |
| chore | 杂项（不属于以上任何 type 的工程性调整） |

## scope 取值

从以下 scope 中选**最具体**的一个，禁止写泛化 scope：

| scope | 含义 |
|-------|------|
| diary | 日记模块（生成/列表/详情/编辑/删除/事件） |
| chat | 聊天模块（对话/SSE/消息/时间线/历史/删除/不进日记） |
| user | 用户模块（登录/信息/统计/提醒/绑定） |
| memory | 记忆模块（长期记忆/召回/向量/摘要） |
| page / pages | 页面层（各页面接入真实数据、布局优化） |
| app | 应用级（入口、全局配置、工具函数、通用组件、mock→真实替换） |
| bind-phone | 手机号绑定（独立子域，错误处理特殊） |
| api | 接口契约（DTO/VO/ResultCode/通用返回） |
| infra | 基础设施（Flyway 迁移、Mapper SQL、Redis、Kafka 配置） |
| ai-python | Python AI 服务（FastAPI/LangChain/Kafka consumer/DashVector） |
| ai-proxy | Java 侧 AI 代理层（AiProxyService/SSE 转发/callback consumer） |
| docker | Docker 相关（Dockerfile、docker-compose、Nginx 配置） |
| git | 仓库配置（.gitignore、hooks、本规则文件） |

如果变更跨越多个 scope，选**改动量最大**的那个写在括号里，subject 里点出其他模块。

## subject 规则

- 以**动词**开头：新增/修复/重构/优化/实现/接入/替换/添加/完善/移除/更新/拆分/合并
- 不写"修复 bug"、"更新代码"这种空洞描述，要具体到做了什么
- 字数控制在 50 字以内（含 type 和 scope），超出换行
- 结尾不加句号

✅ 好例子：`feat(diary): 新增日记删除功能`
✅ 好例子：`fix(chat): 修复断流续传时消息内容丢失问题`
✅ 好例子：`feat(diary): 接入真实接口替换静态 mock 数据`
❌ 坏例子：`feat: update diary`（英文 + 无 scope）
❌ 坏例子：`fix: 修复了一个bug`（空洞）
❌ 坏例子：`feat(diary): 新增日记删除功能，包括软删除日记、级联删除关联事件、更新会话状态`（太长，把细节放 body）

## body 规则

- 每项以 `- ` 开头，**单横线空格**，不允许 `*`、数字或其他符号
- 每条写**一个具体改动**，按影响范围从大到小排列
- 控制在 3-8 条之间，太少说明 subject 写得太啰嗦，太多说明一个 commit 干了太多事（应该拆分）
- 每条约 40 字以内，不要写长句

✅ 好例子：
```
- 在 DiaryController 中添加 DELETE 接口用于删除日记
- 在 DiaryMapper 中新增 softDelete 方法及对应 SQL 实现
- 实现删除日记业务逻辑：校验存在性、软删日记及关联事件、更新会话状态
```

❌ 坏例子：
```
* 改了 DiaryController
* 改了 DiaryMapper
* 改了 Service 层
```（用了 `*` 而且每条都是"改了 XX"，没有说改了什么）

## 禁止事项

- 禁止空 body（只有 subject 没有 body）——本项目每个 commit 都要写清楚改了什么
- 禁止使用英文 subject 或英文 type
- 禁止 type 写成 `Feature`、`Fix`（必须小写）
- 禁止 scope 写成 `backend`、`frontend`、`global` 这种无法定位的词
- 禁止在 commit message 里贴大段代码或错误堆栈
- 禁止把多个独立改动揉成一个 commit（比如同时改日记接口 + 改前端布局 + 改 Mapper SQL，如果三者没有强依赖，就拆成三个 commit）
