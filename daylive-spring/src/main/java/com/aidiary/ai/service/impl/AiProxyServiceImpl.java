package com.aidiary.ai.service.impl;


import com.aidiary.ai.service.AiProxyService;
import com.aidiary.chat.dto.request.ChatStreamRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import tools.jackson.databind.ObjectMapper;

// TODO 框架完成后实现 —— AI 代理核心
// 实现要点（避免踩坑）：
//   1. chatStream 最终签名改为 void chatStream(req, SseEmitter emitter)
//      —— 内部用 aiWebClient.post().uri("/internal/ai/chat/stream").bodyValue(req).retrieve().bodyToFlux(String.class)
//      —— 解析 SSE 原始行 "data: {\"content\":\"x\"}\n\n"，提取 content 字段（Jackson readTree）
//      —— 过滤 done=true 控制消息
//      —— .subscribe() 异步执行，不阻塞 Servlet 线程（Netty 线程池）
//      —— doOnNext → emitter.send(event().data(text))，前端断开时 catch IOException 仅 debug log
//      —— doOnComplete → send("[DONE]") + emitter.complete()
//      —— doOnError → emitter.completeWithError(e)
//   2. chatComplete：调 /internal/ai/chat/complete，.block() 拿结果（短请求可阻塞）
//   3. extractContent(SSE原始行) 私有方法：跳过 "data:" 前缀，JSON parse，取 content
// 配置来源：AiProxyConfig#aiWebClient（baseUrl=ai.proxy.base-url, defaultHeader X-Internal-Key）
@Slf4j
@Service
public class AiProxyServiceImpl implements AiProxyService {
    @Autowired
    private WebClient aiWebClient;
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public Flux<String> chatStream(ChatStreamRequest request) {
        // TODO 实现见上方注释
        return null;
    }

    @Override
    public String chatComplete(ChatStreamRequest request) {
        // TODO 实现见上方注释
        return null;
    }

}
