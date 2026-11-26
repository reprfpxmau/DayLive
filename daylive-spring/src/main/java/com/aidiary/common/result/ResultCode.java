package com.aidiary.common.result;

import lombok.Getter;

/**
 * 全局错误码枚举（与框架大纲第六章错误码表一一对应，禁止私自增删语义）
 *
 * <p>分段规则：
 * <ul>
 *   <li>0        —— 成功</li>
 *   <li>400xx    —— 通用参数 / 鉴权 / 账号状态</li>
 *   <li>4001x    —— 内容安全</li>
 *   <li>4002x    —— 配额与限流</li>
 *   <li>4003x    —— 手机号</li>
 *   <li>4004x    —— 业务资源不存在 / 状态冲突</li>
 *   <li>4005x    —— 文件与存储</li>
 *   <li>4006x    —— 订阅消息</li>
 *   <li>500xx    —— 系统与第三方依赖异常</li>
 * </ul>
 */
@Getter
public enum ResultCode {

    SUCCESS(0, "ok"),

    // ---------- 通用 ----------
    PARAM_ERROR(40000, "参数错误"),
    UNAUTHORIZED(40001, "未登录或 Token 无效"),
    TOKEN_EXPIRED(40002, "Token 已过期"),
    FORBIDDEN(40003, "无权限"),
    ACCOUNT_DISABLED(40004, "账号被禁用"),
    CLIENT_VERSION_TOO_LOW(40006, "客户端版本过低"),

    // ---------- 内容安全 ----------
    CONTENT_VIOLATION(40010, "内容违规"),
    NICKNAME_VIOLATION(40011, "昵称违规"),

    // ---------- 配额与限流 ----------
    QUOTA_EXCEEDED(40020, "超过配额"),
    RATE_LIMITED(40021, "请求过于频繁"),

    // ---------- 手机号 ----------
    PHONE_ALREADY_BOUND(40030, "手机号已绑定"),
    PHONE_AUTH_FAILED(40031, "手机号授权失败"),

    // ---------- 业务资源 ----------
    SESSION_NOT_FOUND(40040, "时间线不存在"),
    MESSAGE_NOT_FOUND(40041, "消息不存在"),
    DIARY_NOT_FOUND(40042, "日记不存在"),
    DIARY_ALREADY_EXISTS(40043, "今日日记已存在"),
    OPERATION_NOT_ALLOWED(40044, "当前不可操作"),
    TASK_NOT_FOUND(40045, "任务不存在"),
    DIARY_NO_MESSAGE(40046, "当天无可生成消息"),
    DIARY_RECOVERY_PERIOD_OVER(40047, "日记已超恢复期限"),

            // ---------- 文件与存储 ----------
    FILE_TOO_LARGE(40050, "文件过大"),
    FILE_TYPE_NOT_SUPPORTED(40051, "文件格式不支持"),
    OSS_SIGN_FAILED(40052, "OSS 签名失败"),

    // ---------- 订阅消息 ----------
    SUBSCRIBE_QUOTA_EXCEEDED(40060, "订阅额度不足"),
    SUBSCRIBE_TEMPLATE_INVALID(40061, "订阅模板无效"),


    // ---------- 系统与第三方 ----------
    SYSTEM_ERROR(50000, "服务器内部错误"),
    INTERNAL_ERROR(50000, "内部错误"),
    AI_SERVICE_UNAVAILABLE(50001, "AI 服务不可用"),
    AI_RESPONSE_TIMEOUT(50002, "AI 响应超时"),
    ASR_FAILED(50003, "ASR 识别失败"),
    WECHAT_API_ERROR(50010, "微信接口调用失败"),
    DB_ERROR(50020, "数据库操作失败"),
    SYSTEM_BUSY(50030, "系统繁忙"),;

    private final int code;
    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    /** 按错误码反查枚举，未命中返回 null */
    public static ResultCode of(int code) {
        for (ResultCode rc : values()) {
            if (rc.code == code) {
                return rc;
            }
        }
        return null;
    }
}
