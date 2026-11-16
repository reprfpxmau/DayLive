package com.aidiary.ai.service;

import com.aidiary.chat.dto.request.ChatStreamRequest;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDate;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
/**
 * AI 代理服务：Java → Python AI 网关
 *
 * <p>分层原则：
 * <ul>
 *   <li>Controller 只持有 SseEmitter，不碰响应式类型（Flux/Mono）</li>
 *   <li>Flux 的 subscribe + SSE 解析 + emitter.send 全部下沉到 ServiceImpl</li>
 * </ul>
 */
public interface AiProxyService {

    /**
     * 流式对话：异步订阅 Python AI 网关的 SSE 流，转推到 MVC 的 SseEmitter
     *
     * <p>本方法立即返回（不阻塞 Servlet 线程），实际流式推送在 WebClient 的 Reactor 线程内完成。
     *
     * @param request 流式对话请求
     * @param emitter MVC SseEmitter，由 Controller 实例化后传入
     */
    void chatStream(ChatStreamRequest request,
                    SseEmitter emitter,
                    String msgId,
                    Long sessionId,
                    LocalDate belongDate,
                    BiConsumer<String,Integer> onComplete,
                    Consumer<Integer> onEnd);

    /**
     * 非流式调用：事件提取 / 记忆提取等批量任务用，阻塞返回结果
     */
    String chatComplete(ChatStreamRequest request);
}
