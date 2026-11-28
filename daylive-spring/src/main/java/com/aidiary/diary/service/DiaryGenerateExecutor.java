package com.aidiary.diary.service;

import com.aidiary.chat.entity.ChatMessage;
import com.aidiary.chat.mapper.ChatMessageMapper;
import com.aidiary.chat.mapper.ChatSessionMapper;
import com.aidiary.diary.dto.request.DiaryAiRequest;
import com.aidiary.diary.dto.request.DiaryAiResult;
import com.aidiary.diary.dto.request.EventAiResult;
import com.aidiary.diary.entity.Diary;
import com.aidiary.diary.mapper.AsyncRetryTaskMapper;
import com.aidiary.diary.mapper.DiaryMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

/**
 * 日记生成执行器
 * 该类用于处理日记生成的异步任务
 * */
@Slf4j
@Component
public class DiaryGenerateExecutor {
    /** async_retry_task.status */
    public static final int TASK_PROCESSING = 1; // 任务处理中
    public static final int TASK_SUCCESS = 2; // 任务成功
    public static final int TASK_FAILURE = 3; // 任务失败
    /** diary.status */
    public static final int DIARY_STATUS_SUCCESS = 1; // 日记生成成功
    public static final int DIARY_STATUS_FAILURE = 2; // 日记生成失败
    /** chat_session.status */
    public static final int SESSION_STATUS_GENERATED = 1; // 会话生成成功
    /** diary.generate_type */
    public static final int GENERATE_TYPE_AUTO = 1; // 自动生成

    /** 时间 */
    private static final DateTimeFormatter MSG_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /** 任务锁租期：10 分钟，够 AI 生成 + 事件重算 */
    private static final int LOCK_SECONDS = 10 * 60;
    /** 当前实例标识，用于 locked_by */
    private static final String INSTANCE_ID = UUID.randomUUID().toString();

    @Autowired
    private AsyncRetryTaskMapper asyncRetryTaskMapper;
    @Autowired
    private ChatMessageMapper chatMessageMapper;
    @Autowired
    private ChatSessionMapper chatSessionMapper;
    @Autowired
    private DiaryMapper diaryMapper;
    @Autowired
    private WebClient aiWebClient;
    @Autowired
    private DiaryEventWriter diaryEventWriter;

    @Resource
    private ThreadPoolTaskExecutor executor;
    // 提交任务 创建线程
    public void submit(Long taskId, Long userId, LocalDate date){
        executor.execute(() -> run(taskId, userId, date));
        }

    // 执行任务
    public void run(Long taskId, Long userId, LocalDate date){
        try {
            // 1. 更新任务状态为处理中
            asyncRetryTaskMapper.markProcessing(taskId,INSTANCE_ID,LOCK_SECONDS);
            // 2.查询当天对话有效消息
            List<ChatMessage> rows = chatMessageMapper.selectForDiary(userId, date);
            if (rows.isEmpty()) {
                throw new IllegalStateException("当天没有可用的对话内容");
            }
            // 3.调用Python生成日记
            DiaryAiResult result = callPython(userId, date, rows);
            if (result == null || result.getContent() == null || result.getContent().isBlank()) {
                throw new IllegalStateException("AI生成日记失败");
            }
            // 4.保存日记
            Long diaryId = saveDiary(userId, date, rows, result);
            if (diaryId == null) {
                throw new IllegalStateException("日记保存后未取得 ID");
            }

            // 4.1 全量重算事件
            List<EventAiResult.EventItem> events = result.getEvents() == null ? List.of() : result.getEvents();
            diaryEventWriter.replaceAutoEvents(diaryId,userId,date,events);

            // 5.会话设置为已生成
            chatSessionMapper.updateStatusByDate(userId, date, SESSION_STATUS_GENERATED);
            // 6.更新任务状态为成功
            asyncRetryTaskMapper.updateStatus(taskId, TASK_SUCCESS, null);
            log.info("日记生成成功taskId={}，userId={}，date={}", taskId, userId, date);

        } catch (Exception e) {
            log.error("日记生成失败taskId={}，userId={}，date={}", taskId, userId, date, e);
            String errMsg = e.getMessage();
            if (errMsg == null){
                errMsg = "未知错误";
            }else if (errMsg.length() > 2000){
                errMsg = errMsg.substring(0, 2000);
            }
            asyncRetryTaskMapper.updateStatus(taskId, TASK_FAILURE, errMsg); // 更新任务状态为失败
            try {
                diaryMapper.markFailed(userId, date); // 更新日记状态为失败
            } catch (Exception ex) {
                log.error("回写日记失败状态异常 userId={}, date={}", userId, date, ex);
            }

        }


    }
    private DiaryAiResult callPython(Long userId, LocalDate date, List<ChatMessage> rows){
        // 1.取预建的日记行
        Diary diary = diaryMapper.selectByDate(userId, date);
        // 2.构造请求参数DiaryAiRequest
        DiaryAiRequest req = new DiaryAiRequest();
        req.setDiaryId(diary.getId());
        req.setBelongDate(date.toString());
        // 3.将消息转换为DiaryAiRequest.Message列表（带 turn_id 供事件回溯）
        req.setMessages(rows.stream().map(msg -> {
            DiaryAiRequest.Message m = new DiaryAiRequest.Message();
            m.setTurnId(msg.getTurnId());
            m.setRole(msg.getRole());
            m.setContent(msg.getContent());
            m.setCreatedAt(msg.getCreatedAt() == null ? null : msg.getCreatedAt().format(MSG_TIME_FMT));
            return m;
        }).toList());
        // 4.记忆/排除轮次暂为空：消息已在 SQL 里过滤
        req.setValidMemoryIds(List.of());
        req.setExcludeTurnIds(List.of());
        // 5.调用AI服务生成日记
        return aiWebClient.post()
                .uri("internal/ai/diary/generate")
                .bodyValue(req)
                .retrieve()
                .bodyToMono(DiaryAiResult.class)
                .block(); // 块式调用，会阻塞等待结果
    }
    private Long saveDiary(Long userId, LocalDate date, List<ChatMessage> rows, DiaryAiResult result){
        // 1.判断日记是否存在 不存在则插入日记存在即更新
        Diary existing = diaryMapper.selectByDate(userId, date);
            // 1.1 拼接原始对话记录transcript
            String transcript = buildTranscript(rows);

        if (existing == null){
            Diary diary = Diary.builder()
                    .userId(userId)
                    .diaryDate(date)
                    .title(result.getTitle())
                    .content(result.getContent())
                    .wordCount(countChars(result.getContent()))
                    .mood(result.getMood())
                    .weather(result.getWeather())
                    .rawTranscript(transcript)
                    .status(DIARY_STATUS_SUCCESS)
                    .generateType(GENERATE_TYPE_AUTO)
                    .generatedAt(LocalDateTime.now())
                    .build();
            diaryMapper.insert(diary);
            return diary.getId();

        } else {
            existing.setTitle(result.getTitle());
            existing.setContent(result.getContent());
            existing.setWordCount(countChars(result.getContent()));
            existing.setMood(result.getMood());
            existing.setWeather(result.getWeather());
            existing.setRawTranscript(transcript);
            existing.setStatus(DIARY_STATUS_SUCCESS);
            existing.setGeneratedAt(LocalDateTime.now());
            diaryMapper.updateContent(existing);
            return existing.getId();
        }
    }

    /** 字数：去掉所有空白字符后的长度，由 Java 重算 */
    private Integer countChars(String content){
        if (content == null){
            return 0;
        }
        return content.replaceAll("\\s", "").length();
    }

    private String buildTranscript(List<ChatMessage> rows){
        // 1. StringBuilder用于拼接字符串
        StringBuilder transcript = new StringBuilder();
        for (ChatMessage msg : rows){
            transcript.append(msg.getRole()).append(": ").append(msg.getContent()).append("\n");
        }
        return transcript.toString();
    }
}

