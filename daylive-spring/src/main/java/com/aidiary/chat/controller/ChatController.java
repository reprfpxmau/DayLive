package com.aidiary.chat.controller;

import com.aidiary.chat.service.impl.ChatServiceImpl;
import com.aidiary.chat.vo.ChatTodayVO;
import com.aidiary.common.result.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    @Autowired
    private ChatServiceImpl chatService;

    @GetMapping("/today")
    public Result<ChatTodayVO> getToday(){
        return Result.ok(chatService.getToday());
    }

}
