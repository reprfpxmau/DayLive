package com.aidiary.diary.service;

import com.aidiary.diary.dto.request.EventAiRequest;
import com.aidiary.diary.dto.request.EventAiResult;
import com.aidiary.diary.entity.Diary;
import com.aidiary.diary.entity.DiaryEvent;
import com.aidiary.diary.mapper.DiaryEventMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Component
public class DiaryEventWriter {

    @Autowired
    private DiaryEventMapper diaryEventMapper;

    public  void write(Long diaryId, Long userId, LocalDate eventDate,
                       List<EventAiResult.EventItem> items){
        if (items == null || items.isEmpty()){
            return;
        }
        for (EventAiResult.EventItem item : items){
            if (item.getEventName() == null || item.getEventName().isBlank()){
                continue;
            }
            LocalDateTime eventTime = toEventTime(eventDate, item.getEventTime());
            List<String> turns = item.getSourceTurnIds() == null ? List.of() : item.getSourceTurnIds();
            String turnsJson = toJsonArray(turns);
            List<String> people = item.getPeopleInvolved() == null ? List.of() : item.getPeopleInvolved();
            String peopleJson = toJsonArray(people);
            DiaryEvent existing = diaryEventMapper.selectByDedupeKey(userId,eventDate,item.getEventType(), item.getEventName(),eventTime);
            if (existing != null) {
                diaryEventMapper.updateFromAi(existing.getId(),diaryId,item.getLocation(),item.getEmotion(),item.getSummary(),turnsJson,peopleJson);
                continue;
            }
            DiaryEvent event = DiaryEvent.builder()
                    .diaryId(diaryId)
                    .userId(userId)
                    .sourceTurnId(turns.isEmpty() ? "auto" : turns.get(0))
                    .sourceTurnIds(turnsJson)
                    .eventType(item.getEventType())
                    .eventName(item.getEventName())
                    .eventTime(eventTime)
                    .eventDate(eventDate)
                    .eventLocation(item.getLocation())
                    .peopleInvolved(peopleJson)
                    .emotion(item.getEmotion())
                    .summary(item.getSummary())
                    .build();
            diaryEventMapper.insertOne(event);

        }
    }
    // 将日期和时间字符串转换为LocalDateTime
    private LocalDateTime toEventTime(LocalDate date,String hhmm){
        if (date == null || hhmm == null || hhmm.isBlank()){
            return null;
        }
        try {
            return LocalDateTime.of(date, LocalTime.parse(hhmm));
        } catch (Exception e){
            return null;
        }
    }
    // 将字符串列表转换为JSON数组字符串
    private String toJsonArray(List<String> ids){
        if (ids == null || ids.isEmpty()){
            return null;
        }
        return ids.stream()
                .map(id -> "\"" + id.replace("\"", "\\\"") + "\"")
                .collect(Collectors.joining(",", "[", "]"));
    }


    @Transactional
    public void replaceAutoEvents(Long diaryId, Long userId, LocalDate eventDate,
                                  List<EventAiResult.EventItem> items){
        // 1.作废当天预抽取的事件
        diaryEventMapper.deleteAutoEventsByUserDate(userId, eventDate, 3);
        // 2.写入全量抽取结果
        write(diaryId,userId,eventDate,items);
    }
}
