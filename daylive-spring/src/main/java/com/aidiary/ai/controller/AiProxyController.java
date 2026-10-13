package com.aidiary.ai.controller;

// TODO 框架搭建完成后实现 —— AI 代理 Controller
// 最终职责（协议层，只做薄适配）：
//   1. 实例化 SseEmitter(10min)，turnId 为空时补 UUID
//   2. 一行调用 AiProxyService.chatStream(request, emitter)，不碰 Flux
//   3. 返回 emitter（SseEmitter 由 ServiceImpl 内部闭环订阅 Flux）
// 分层原则：
//   - Controller 不碰响应式类型（Flux/Mono）
//   - Flux 的 subscribe + SSE 解析 + emitter.send 全部下沉到 ServiceImpl
//   - Service 接口签名最终改为 void chatStream(req, SseEmitter)，而非返回 Flux<String>
// 参考实现：交接文档"完整项目分层结构"章节
public class AiProxyController {

    // TODO POST /api/ai/proxy/chat/stream → SseEmitter
    // TODO POST /api/ai/proxy/chat/complete → String
}
