package com.aidiary.diary.controller;

import com.aidiary.common.result.Result;
import com.aidiary.common.vo.OkVO;
import com.aidiary.diary.dto.DiaryGenerateDTO;
import com.aidiary.diary.dto.DiaryQueryDTO;
import com.aidiary.diary.dto.DiaryUpdateDTO;
import com.aidiary.diary.service.DiaryService;
import com.aidiary.diary.vo.*;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/diaries")
public class DiaryController {

    @Autowired
    private DiaryService diaryService;

    @GetMapping
    public Result<DiariesPageVO> getDiaries(@Valid DiaryQueryDTO query){
        return Result.ok(diaryService.getDiaries(query));
    }

    /**
     * 传入需要生成日记的日期，返回任务ID
     * */
    @PostMapping("/generate")
    public Result<DiaryGenerateVO> generate(@RequestBody DiaryGenerateDTO queryDate){
        return Result.ok(diaryService.generateDiary(queryDate));
    }

    @GetMapping("/generate/{taskId}")
    public Result<DiaryTaskStatusVO> generateStatus(@PathVariable Long taskId){
        return Result.ok(diaryService.getGenerateStatus(taskId));
    }

    @GetMapping("today/status")
    public Result<TodayDiaryStatusVO> getTodayStatus(){
        return Result.ok(diaryService.getTodayStatus());
    }

    @GetMapping("{id}")
    public Result<DiaryDetailVO> getDiaryDetail(@PathVariable Long id){
        return Result.ok(diaryService.getDiaryDetail(id));
    }

    @PutMapping("{id}")
    public Result<OkVO> updateDiary(@PathVariable Long id,
                                    @RequestBody DiaryUpdateDTO updateDTO){
        return Result.ok(diaryService.updateDiary(id, updateDTO));
    }

    @DeleteMapping("{id}")
    public Result<OkVO> deleteDiary(@PathVariable Long id){
        return Result.ok(diaryService.deleteDiary(id));
    }

    @GetMapping("calendar")
    public Result<DiaryCalendarVO> getCalender(String yearMonth){
        return Result.ok(diaryService.getCalendar(yearMonth));
    }
    @GetMapping("/stats")
    public Result<DiaryStatsVO> getStats(){
        return Result.ok(diaryService.getStats());
    }
    @PostMapping("/{id}/regenerate")
    public Result<DiaryGenerateVO> regenerate(@PathVariable Long id){
        return Result.ok(diaryService.regenerate(id));
    }

    @GetMapping("/recycle")
    public Result<RecyclePageVO> getDeletedDiaries(@RequestParam int pageNum,
                                                   @RequestParam int pageSize){
        return Result.ok(diaryService.getDeletedDiaries(pageNum, pageSize));
    }


    @PostMapping("/{id}/restore")
    public Result<OkVO> restore(@PathVariable Long id){
        return Result.ok(diaryService.restoreDiary(id));
    }

    @DeleteMapping("/{id}/permanent")
    public Result<OkVO> permanentDelete(@PathVariable Long id){
        return Result.ok(diaryService.permanentDiary(id));
    }

}
