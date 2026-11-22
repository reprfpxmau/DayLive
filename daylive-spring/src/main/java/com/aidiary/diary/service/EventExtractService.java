package com.aidiary.diary.service;

import com.aidiary.chat.entity.ChatMessage;
import com.aidiary.chat.mapper.ChatMessageMapper;
import com.aidiary.diary.dto.request.EventAiRequest;
import com.aidiary.diary.dto.request.EventAiResult;
import com.aidiary.diary.entity.Diary;
import com.aidiary.diary.entity.DiaryEvent;
import com.aidiary.diary.mapper.DiaryEventMapper;
import com.aidiary.diary.mapper.DiaryMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Slf4j
@Service
public class EventExtractService {

    private static final String REDIS_KEY_PREFIX = "daylive:event:extract:";
    private static final Duration DEDUPE_TTL = Duration.ofHours(24);
    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");

    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    @Autowired
    private ChatMessageMapper chatMessageMapper;
    @Autowired
    private DiaryEventMapper diaryEventMapper;
    @Autowired
    private WebClient aiWebClient;
    @Autowired
    private DiaryMapper diaryMapper;
    @Autowired
    private DiaryEventWriter diaryEventWriter;


    public void extract(Long userId, LocalDate belongDate,String turnId){
        if (userId ==null || belongDate == null || turnId == null || turnId.isBlank()){
            return;
        }
        String key = REDIS_KEY_PREFIX + userId + ":" + turnId;
        if (!tryAcquire(key)) {
            log.info("该轮次已抽取，userId：{}，turnId：{}", userId, turnId);
            return;
        }
        try {
            if (diaryEventMapper.existsByTurnId(userId, turnId) > 0) {
                log.info("该轮事件已存在，跳过 userId={}, turnId={}", userId, turnId);
                return;
            }
            // 1.判断轮次消息是否存在
            List<ChatMessage> messages = chatMessageMapper.selectTurnUserMessages(userId, turnId);
            if (messages.isEmpty()){
                return;
            }
            // 2.构建请求并发送
            EventAiRequest request = buildRequest(userId,belongDate,messages);
            EventAiResult result = aiWebClient.post()
                    .uri("/internal/ai/chat/complete")
                    .bodyValue(request)
                    .retrieve()
                    .bodyToMono(EventAiResult.class)
                    .block(Duration.ofSeconds(60));
            // 3.入库
            Diary diary = diaryMapper.selectByDate(userId,belongDate);
            Long diaryId = diary == null ? null : diary.getId();
            diaryMapper.markNeedRecalculateAfter(userId, belongDate, turnId);
            if (result == null || result.getEvents() == null || result.getEvents().isEmpty()){
                return;
            }
            diaryEventWriter.write(diaryId, userId, belongDate, result.getEvents());
            log.info("事件抽取完成 userId={}, turnId={}, count={}", userId, turnId, result.getEvents().size());
        } catch (Exception e){
            release(key);
            log.warn("事件抽取失败 userId={}, turnId={}", userId, turnId, e);
        }
    }
    // Redis幂等
    private boolean tryAcquire(String key){
        try {
            Boolean first = stringRedisTemplate.opsForValue().setIfAbsent(key, "1", DEDUPE_TTL);
            return first != null && first;
        } catch (Exception e){
            log.warn("Redis幂等键写入失败，降级为DB幂等key：{}", key);
            return true;
        }
    }
    private EventAiRequest buildRequest(Long userId, LocalDate belongDate, List<ChatMessage> messages){
        EventAiRequest request = new EventAiRequest();
        request.setUserId(userId);
        request.setBelongDate(belongDate.toString());
        for (ChatMessage m : messages){
            EventAiRequest.Message msg = new EventAiRequest.Message();
            msg.setTurnId(m.getTurnId());
            msg.setRole(m.getRole());
            msg.setContent(m.getContent());
            request.getMessages().add(msg);
        }
        List<DiaryEvent> events = diaryEventMapper.selectByUserDate(userId, belongDate);
        for (DiaryEvent e : events){
            EventAiRequest.ExistingEvent existing = new EventAiRequest.ExistingEvent();
            existing.setEventType(e.getEventType());
            existing.setEventName(e.getEventName());
            existing.setEventTime(e.getEventTime() == null ? null : e.getEventTime().format(HM));
            request.getExistingEvents().add(existing);
        }
        return request;
    }
    private void release(String key){
        try {
            stringRedisTemplate.delete(key);
        } catch (Exception e){
            log.warn("释放key失败：{}", key);
        }
    }
}
