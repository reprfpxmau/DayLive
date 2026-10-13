package com.aidiary.ai.service;

import com.aidiary.chat.dto.request.ChatStreamRequest;
import reactor.core.publisher.Flux;

public interface AiProxyService {

    // TODO 框架完成后调整签名 —— 改为 void chatStream(ChatStreamRequest request, SseEmitter emitter)
    // 原因：不把 Flux 泄漏到 Controller，ServiceImpl 内部闭环完成 WebClient 调用 → Flux.subscribe() → emitter.send()
    // 当前临时返回 Flux 仅为骨架占位，Controller 不应直接订阅
    /**
     * 流式返回聊天结果（占位签名，最终改为 void + SseEmitter）
     * */
    Flux<String> chatStream(ChatStreamRequest request);

    /**
     * 非流式调用：事件提取 / 记忆提取等批量任务用
     * */
    String chatComplete(ChatStreamRequest request);
}
