package com.aidiary.diary.controller;

import com.aidiary.common.result.Result;
import com.aidiary.diary.dto.DiaryQueryDTO;
import com.aidiary.diary.service.DiaryService;
import com.aidiary.diary.vo.DiariesPageVO;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/diaries")
public class DiaryController {

    @Autowired
    private DiaryService diaryService;

    @GetMapping
    public Result<DiariesPageVO> getDiaries(@Valid DiaryQueryDTO query){
        return Result.ok(diaryService.getDiaries(query));
    }
}
