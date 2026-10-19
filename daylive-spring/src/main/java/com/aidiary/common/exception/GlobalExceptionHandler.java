package com.aidiary.common.exception;

import com.aidiary.common.result.Result;
import com.aidiary.common.result.ResultCode;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.stream.Collectors;

/**
 * 全局异常处理器：所有异常统一转换为 Result JSON 返回，HTTP 状态码恒为 200（业务码在 body 中）
 *
 * <p>本项目运行时栈为 Spring MVC（Servlet 容器），异常类型按 MVC 体系处理：
 * <ul>
 *   <li>Body 解析失败抛 {@link HttpMessageNotReadableException}</li>
 *   <li>@Valid 校验失败抛 {@link MethodArgumentNotValidException}</li>
 *   <li>Content-Type 不支持抛 {@link HttpMediaTypeNotSupportedException}</li>
 * </ul>
 *
 * <p>注：项目保留 spring-boot-starter-webflux 依赖，仅因 Service 层调 Python AI 网关时使用 WebClient。
 * Spring Boot 在 web 与 webflux 共存时默认启动 Servlet 容器（MVC 模式）。
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 业务异常：错误码与提示信息来自异常本身；data 非空时附带 */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Result<Object>> handleBusiness(BusinessException ex) {
        log.warn("业务异常 code={} message={}", ex.getCode(), ex.getMessage());
        if (ex.getData() != null) {
            return ResponseEntity.ok(Result.fail(ex.getCode(), ex.getMessage(), ex.getData()));
        }
        return ResponseEntity.ok(Result.fail(ex.getCode(), ex.getMessage()));
    }

    /** @Valid 请求体校验失败：聚合所有字段错误信息 */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result<Void>> handleValidation(MethodArgumentNotValidException ex) {
        String detail = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + " " + fe.getDefaultMessage())
                .collect(Collectors.joining("; "));
        log.warn("参数校验失败: {}", detail);
        return ResponseEntity.ok(Result.fail(ResultCode.PARAM_ERROR, detail));
    }

    /** 方法级 @Validated 参数校验失败（路径变量 / 请求参数上的约束注解） */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Result<Void>> handleConstraint(ConstraintViolationException ex) {
        String detail = ex.getConstraintViolations().stream()
                .map(v -> v.getPropertyPath() + " " + v.getMessage())
                .collect(Collectors.joining("; "));
        log.warn("参数约束失败: {}", detail);
        return ResponseEntity.ok(Result.fail(ResultCode.PARAM_ERROR, detail));
    }

    /** 请求体 JSON 解析失败 / 缺 Body */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Result<Void>> handleUnreadable(HttpMessageNotReadableException ex) {
        log.warn("请求体解析失败: {}", ex.getMessage());
        return ResponseEntity.ok(Result.fail(ResultCode.PARAM_ERROR, "请求体格式错误"));
    }

    /** 参数类型不匹配（如路径变量传了非数字） */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Result<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        log.warn("参数类型错误: {}", ex.getMessage());
        return ResponseEntity.ok(Result.fail(ResultCode.PARAM_ERROR, "参数类型错误"));
    }

    /** Content-Type 不支持 */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<Result<Void>> handleUnsupportedMedia(HttpMediaTypeNotSupportedException ex) {
        log.warn("不支持的媒体类型: {}", ex.getMessage());
        return ResponseEntity.ok(Result.fail(ResultCode.PARAM_ERROR, "不支持的请求类型"));
    }

    /** JWT 已过期（refresh/access 超时），返回 40002 提示刷新 */
    @ExceptionHandler(ExpiredJwtException.class)
    public ResponseEntity<Result<Void>> handleExpiredJwt(ExpiredJwtException ex) {
        log.warn("JWT 已过期: {}", ex.getMessage());
        return ResponseEntity.ok(Result.fail(ResultCode.TOKEN_EXPIRED));
    }

    /** JWT 无效：签名不符 / 格式错误 / 其他 JwtException（不含过期，过期已被上面分支接走） */
    @ExceptionHandler(JwtException.class)
    public ResponseEntity<Result<Void>> handleJwt(JwtException ex) {
        log.warn("JWT 无效: {}", ex.getMessage());
        return ResponseEntity.ok(Result.fail(ResultCode.UNAUTHORIZED, "Token 无效"));
    }

    /** 兜底：未预期异常，不打原始堆栈给前端 */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Result<Void>> handleUnexpected(Exception ex) {
        log.error("未预期异常", ex);
        return ResponseEntity.ok(Result.fail(ResultCode.SYSTEM_ERROR));
    }
}
