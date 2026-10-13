package com.aidiary.common.exception;

import com.aidiary.common.result.ResultCode;
import lombok.Getter;

/**
 * 业务异常：携带错误码，由 {@link GlobalExceptionHandler} 统一转换为 Result 返回
 *
 * <p>用法示例：
 * <pre>
 *     throw BusinessException.of(ResultCode.MESSAGE_NOT_FOUND);
 *     throw BusinessException.of(ResultCode.DIARY_NOT_FOUND, "日记不存在或已删除");
 *     throw BusinessException.of(ResultCode.ACCOUNT_DELETED, "账号已注销", restoreVO);
 * </pre>
 */
@Getter
public class BusinessException extends RuntimeException {

    /** 业务错误码，对应 ResultCode */
    private final int code;

    /** 附加数据，可空；用于 40005 注销态等需要附带 canRestore/restore_deadline 的场景 */
    private final transient Object data;

    public BusinessException(ResultCode resultCode) {
        super(resultCode.getMessage());
        this.code = resultCode.getCode();
        this.data = null;
    }

    public BusinessException(ResultCode resultCode, String message) {
        super(message);
        this.code = resultCode.getCode();
        this.data = null;
    }

    public BusinessException(ResultCode resultCode, String message, Object data) {
        super(message);
        this.code = resultCode.getCode();
        this.data = data;
    }

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
        this.data = null;
    }

    // ---------------- 静态工厂 ----------------

    public static BusinessException of(ResultCode resultCode) {
        return new BusinessException(resultCode);
    }

    public static BusinessException of(ResultCode resultCode, String message) {
        return new BusinessException(resultCode, message);
    }

    public static BusinessException of(ResultCode resultCode, String message, Object data) {
        return new BusinessException(resultCode, message, data);
    }

    public static BusinessException of(int code, String message) {
        return new BusinessException(code, message);
    }
}
