package com.aidiary.chat.controller;

import com.aidiary.chat.dto.request.ChatSendRequest;
import com.aidiary.chat.service.ChatService;
import com.aidiary.chat.vo.*;
import com.aidiary.common.result.Result;
import jakarta.validation.Valid;
import org.apache.ibatis.annotations.Delete;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    @Autowired
    private ChatService chatService;

    @GetMapping("/today")
    public Result<ChatTodayVO> getToday(){
        return Result.ok(chatService.getToday());
    }

    @GetMapping("/sessions")
    public Result<SessionPageVO> getHistory(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize){
        return Result.ok(chatService.getHistory(pageNum, pageSize));
    }

    /**
     * 定义一个SseEmitter长连接
     * */
    @PostMapping(value = "/send",produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter send(@RequestBody @Valid ChatSendRequest req){
        SseEmitter emitter = new SseEmitter(300_000L); // 模型5分钟超时
        chatService.sendMessage(req,emitter);
        return emitter;
    }

    /**
     * 消息列表
     * @return MessagePageVO
     * */
    @GetMapping("/messages")
    public Result<MessagePageVO> getMessage(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)LocalDate belongDate,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize){
        return Result.ok(chatService.getMessages(pageNum, pageSize,belongDate));
    }

    /**
     * 消息详细
     * @param msgId
     * @return ChatMessageVO
     * */
    @GetMapping("/messages/{msgId}")
    public Result<ChatMessageVO> getMessageById(@PathVariable String msgId){
        return Result.ok(chatService.getMessage(msgId));
    }

    @DeleteMapping("/messages/{msgId}")
    public Result<DeleteMessageVO> deleteMessage(@PathVariable String msgId){
        return Result.ok(chatService.deleteMessage(msgId));
    }

    /**
     * 不进日记
     * */
    @PostMapping("/messages/{msgId}/exclude-from-diary")
    public Result<DiaryMarkVO> excludeFromDiary(@PathVariable String msgId){
        return Result.ok(chatService.excludeFromDiary(msgId));
    }

    /**
     * 取消不进日记
     */
    @PostMapping("/messages/{msgId}/include-in-diary")
    public Result<DiaryMarkVO> includeInDiary(@PathVariable String msgId){
        return Result.ok(chatService.includeInDiary(msgId));
    }
}
