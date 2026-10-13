package com.aidiary.common.constant;

/**
 * Redis Key 常量表（统一前缀 daylive:，避免与其他业务共用实例时冲突）
 *
 * <p>占位符用 %s（String.format），调用 {@link #formatKey} 生成最终 key。
 * 增删 key 必须同步更新对应 Service 的注释与过期时间说明。
 */
public final class RedisKeyConstants {

    private RedisKeyConstants() {
    }

    /** 全局前缀 */
    public static final String KEY_PREFIX = "daylive:";

    // ---------------- 认证与会话 ----------------

    /** Token 黑名单：注销 / 登出时双 Token（access + refresh）同时拉黑；值为 1，TTL = Token 剩余有效期 */
    public static final String AUTH_TOKEN_BLACKLIST = KEY_PREFIX + "auth:blacklist:%s";

    /** 用户登录态 refresh_token 白名单（可选，用于踢下线/单设备登录）；值 = 当前有效 refresh_token 标识 */
    public static final String AUTH_REFRESH_TOKEN = KEY_PREFIX + "auth:refresh:%s";

    // ---------------- 对话 ----------------

    /** 当天时间线上下文（即时记忆层，最近 20 轮消息 JSON）；TTL = 至次日 04:00 日切 */
    public static final String CHAT_CONTEXT = KEY_PREFIX + "chat:context:%s";

    /** 消息幂等标记：客户端 msg_id 去重（SSE 重发场景）；值 = 已生成的助手消息 ID */
    public static final String CHAT_MSG_IDEMPOTENT = KEY_PREFIX + "chat:msgid:%s";

    // ---------------- 记忆与向量 ----------------

    /** 用户有效记忆 ID 集合（Set）：向量召回白名单，Java 定期刷新；Python 侧只读 */
    public static final String USER_VALID_MEMORIES = KEY_PREFIX + "user:valid_memories:%s";

    // ---------------- 微信平台 ----------------

    /** 微信 access_token 缓存（多实例共享，防止重复刷新）；TTL 按微信返回有效期提前 5 分钟过期 */
    public static final String WECHAT_ACCESS_TOKEN = KEY_PREFIX + "wechat:access_token";

    // ---------------- 任务与调度 ----------------

    /** 定时任务分布式锁：值 = 持有者实例 ID，TTL = 锁超时时间 */
    public static final String TASK_LOCK = KEY_PREFIX + "lock:task:%s";

    /** 接口限流（令牌桶/计数器）：%s = 规则名，第二个 %s = 用户 ID 或 IP */
    public static final String RATE_LIMIT = KEY_PREFIX + "rate_limit:%s:%s";

    /** 异步任务去重/状态缓存（可选加速，权威状态在 async_retry_task 表） */
    public static final String ASYNC_TASK_STATE = KEY_PREFIX + "async:task:%s";

    // ---------------- 配置 ----------------

    /** 应用配置下发缓存（GET /api/config/app），TTL 60s；来源：配置中心覆盖 + app-config.yml 兜底 */
    public static final String APP_CONFIG = KEY_PREFIX + "config:app";

    /**
     * 按模板生成最终 key
     *
     * @param template 含 %s 占位符的模板常量
     * @param args     占位参数
     * @return 最终 Redis key
     */
    public static String formatKey(String template, Object... args) {
        return String.format(template, args);
    }
}
