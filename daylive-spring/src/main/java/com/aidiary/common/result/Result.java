package com.aidiary.common.result;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;

/**
 * 统一返回格式：{ code, message, data }
 *
 * <p>约定见框架大纲第六章：code=0 表示成功，非 0 见 {@link ResultCode}。
 * data 为 null 时序列化阶段直接省略该字段。
 *
 * @param <T> 业务数据类型
 */
@Getter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Result<T> {

    /** 业务状态码，0 = 成功 */
    private final int code;

    /** 提示信息 */
    private final String message;

    /** 业务数据，失败时可为 null（省略） */
    private final T data;

    private Result(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    // ---------------- 成功 ----------------

    public static <T> Result<T> ok() {
        return new Result<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getMessage(), null);
    }

    public static <T> Result<T> ok(T data) {
        return new Result<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getMessage(), data);
    }

    // ---------------- 失败 ----------------

    public static <T> Result<T> fail(ResultCode resultCode) {
        return new Result<>(resultCode.getCode(), resultCode.getMessage(), null);
    }

    /** 失败 + 自定义提示信息（覆盖枚举默认 message） */
    public static <T> Result<T> fail(ResultCode resultCode, String message) {
        return new Result<>(resultCode.getCode(), message, null);
    }

    /** 失败 + 附加数据（如 40005 注销态返回 canRestore / restore_deadline） */
    public static <T> Result<T> fail(ResultCode resultCode, String message, T data) {
        return new Result<>(resultCode.getCode(), message, data);
    }

    /** 仅错误码 + 自定义 message（用于非枚举的动态错误） */
    public static <T> Result<T> fail(int code, String message) {
        return new Result<>(code, message, null);
    }

    /** 仅错误码 + 自定义 message + 附加数据（用于非枚举的动态错误） */
    public static <T> Result<T> fail(int code, String message, T data) {
        return new Result<>(code, message, data);
    }
}
