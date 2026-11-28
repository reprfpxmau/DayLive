package com.aidiary.diary.service;

import com.aidiary.common.utils.JsonUtils;
import com.aidiary.diary.entity.AsyncRetryTask;
import com.aidiary.diary.entity.Diary;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Map;

/**
 * 异步任务分发器
 */
@Slf4j
@Service
public class AsyncTaskDispatcher {
    public static final String TASK_TYPE_DIARY_GENERATE = "diary_generate";

    @Autowired
    private DiaryGenerateExecutor diaryGenerateExecutor;
    @Autowired
    private ThreadPoolTaskExecutor executor;

    public void dispatch(AsyncRetryTask task){
        // 如果任务类型正确，则分发任务
        if (TASK_TYPE_DIARY_GENERATE.equals(task.getTaskType())){
            dispatchDiaryGenerate(task);
            return;
        }
        log.warn("未知任务类型，跳过 taskId={}，类型{}", task.getId(), task.getTaskType());
    }

    public void dispatchDiaryGenerate(AsyncRetryTask task){
        // 解析Json里的Map
        Map<String, Object> payload = JsonUtils.parseMap(task.getPayload());
        Object userIdObj = payload.get("userId");
        Object dateObj = payload.get("diaryDate");
        if (userIdObj == null || dateObj == null){
            log.error("日记生成任务payload非法 taskId={}，payload={}", task.getId(), payload);
            return;
        }
        Long userId = Long.valueOf(String.valueOf(userIdObj));
        LocalDate date = LocalDate.parse(String.valueOf(dateObj));
        executor.execute(() -> diaryGenerateExecutor.run(task.getId(),userId,date));
    }
}
