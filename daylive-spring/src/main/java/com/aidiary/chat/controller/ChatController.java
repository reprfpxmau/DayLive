package com.aidiary.chat.controller;

import com.aidiary.chat.service.ChatService;
import com.aidiary.chat.vo.ChatTodayVO;
import com.aidiary.chat.vo.SessionPageVO;
import com.aidiary.common.result.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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
}
