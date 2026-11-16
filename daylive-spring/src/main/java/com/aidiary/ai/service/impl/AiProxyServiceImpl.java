package com.aidiary.ai.service.impl;


import com.aidiary.ai.service.AiProxyService;
import com.aidiary.chat.dto.request.ChatStreamRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.Disposable;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

// TODO 框架完成后实现 —— AI 代理核心
// 实现要点（避免踩坑）：
//   1. chatStream：用 aiWebClient.post().uri("/internal/ai/chat/stream").bodyValue(req).retrieve().bodyToFlux(String.class)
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

    /**
     * 流式对话
     * @param request 流式对话请求
     * @param emitter MVC SseEmitter，由 Controller 实例化后传入
     * @param msgId
     * @param sessionId
     * @param belongDate
     */
    @Override
    public void chatStream(ChatStreamRequest request,
                           SseEmitter emitter,
                           String msgId,
                           Long sessionId,
                           LocalDate belongDate,
                           BiConsumer<String, Integer> onComplete,
                           Consumer<Integer> onEnd) {
        // TODO 实现见上方注释
        // 1.原子性计数器AtomicInteger
        AtomicInteger seq = new AtomicInteger();
            // 1.1 AtomicInteger线程安全的盒子 存放可打断的Disposable对象
        AtomicReference<Disposable> subRef = new AtomicReference<>();
            // 1.2 StringBuilder线程不安全的字符串拼接工具
        StringBuilder fullText = new StringBuilder();

        AtomicBoolean terminal = new AtomicBoolean(false);


        // 2.客户端打断
        emitter.onCompletion(() -> {
            dispose(subRef);
            if (terminal.compareAndSet(false, true)){
                log.info("客户端已断开，标记取消，msgId={}",msgId);
                onEnd.accept(3);
            }
        });
        emitter.onTimeout(() -> {
            log.warn("SSE超时，msgId={}",msgId);
            dispose(subRef);
            emitter.complete();
        });
        emitter.onError(e -> {
            log.warn("SSE异常，msgId={}",msgId,e);
        });

        // 3.对话数据
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("msgId",msgId);
        meta.put("turnId",request.getTurnId());
        meta.put("sessionId",sessionId);
        meta.put("belongDate",String.valueOf(belongDate));
        send(emitter,"meta",toJson(meta));
        // 4.定义disposable对象并发起http请求
        Disposable disposable = aiWebClient.post()
                .uri("/internal/ai/chat/stream")
                // 4.1发送请求到python
                .bodyValue(request)
                .retrieve()
                .bodyToFlux(String.class)
                // 4.2订阅Flux流 从python获取数据发送到前端
                .subscribe(
                        // 处理成功
                        raw -> {
                            String text = extractContent(raw);
                            if (text == null || text.isEmpty())
                                return;
                            fullText.append(text); // 线程不安全的字符串拼接
                            Map<String,Object> delta = new LinkedHashMap<>();
                            delta.put("seq",seq.getAndIncrement());
                            delta.put("text",text);
                            send(emitter,"delta",toJson(delta));
                        },
                        // 处理错误
                        error ->{
                            log.error("Python AI流式调用失败，msgId={}",msgId,error);
                            Map<String,Object> err = new LinkedHashMap<>();
                            err.put("code",50001);
                            err.put("message","AI服务暂时不可用");
                            err.put("retryable",true); //
                            send(emitter,"error",toJson(err));
                            if (terminal.compareAndSet(false, true)) {
                                onEnd.accept(2);
                            }
                            emitter.complete();
                        },
                        // 请求完成
                        () -> {
                            Map<String,Object> done = new LinkedHashMap<>();
                            done.put("msgId",msgId);
                            done.put("finishReason","stop");
                            done.put("tokens",0); //TODO Python 侧没有返回用量 后续补充
                            done.put("aigcMarked",1);
                            send(emitter,"done",toJson(done));
                            // 先 CAS 再 complete：complete 会触发 onCompletion，避免成功被误判为取消
                            if (terminal.compareAndSet(false, true)) {
                                onComplete.accept(fullText.toString(), 0);
                            }
                            emitter.complete();
                        }
                );
        subRef.set(disposable);
    }


    // 释放资源 与Disposable配套
    private void dispose(AtomicReference<Disposable> ref) {
        Disposable d = ref.getAndSet(null);
        if(d != null && !d.isDisposed()){
            d.dispose();
        }
    }
    // 发送SSE帧
    private void send(SseEmitter emitter,String event,String json){
        try {
            emitter.send(SseEmitter.event().name(event).data(json, MediaType.TEXT_PLAIN));
        } catch (Exception e){
            log.debug("客户端连接已断开，忽略帧: event={}",event);
        }
    }
    // JSON序列化
    private String toJson(Object obj){
        try {
            return mapper.writeValueAsString(obj);
        } catch (Exception e){
            throw new IllegalStateException("JSON序列化失败",e);
        }
    }
    // Python 输出 data: {"content":"x"}；兼容带前缀和裸 JSON 两种形态
    private String extractContent(String raw) {
        if (raw == null)
            return null;
        String s = raw.trim(); //trim() 去除两端空格
        if (s.isEmpty()) //判断是否为空
            return null;
        if (s.startsWith("data:")) // 判断是否以 "data:" 开头
            s = s.substring(5).trim(); //去除5个字符 "data:"
        if (!s.startsWith("{")) // 判断是否以 "{" 开头
            return null;
        try {
            Map<?,?> map = mapper.readValue(s,Map.class);
            Object content = map.get("content");
            return content == null ? null : content.toString();
        } catch (Exception e){
            return null;
        }


    }
    @Override
    public String chatComplete(ChatStreamRequest request) {
        // TODO 实现见上方注释
        return null;
    }


}
