package com.aidiary.diary.service.impl;


import com.aidiary.chat.mapper.ChatMessageMapper;
import com.aidiary.chat.mapper.ChatSessionMapper;
import com.aidiary.common.exception.BusinessException;
import com.aidiary.common.result.ResultCode;
import com.aidiary.common.utils.DateUtils;
import com.aidiary.common.utils.JsonUtils;
import com.aidiary.common.vo.OkVO;
import com.aidiary.diary.dto.DiaryEventDTO;
import com.aidiary.diary.dto.DiaryGenerateDTO;
import com.aidiary.diary.dto.DiaryQueryDTO;
import com.aidiary.diary.dto.DiaryUpdateDTO;
import com.aidiary.diary.entity.AsyncRetryTask;
import com.aidiary.diary.entity.Diary;
import com.aidiary.diary.entity.DiaryEvent;
import com.aidiary.diary.mapper.AsyncRetryTaskMapper;
import com.aidiary.diary.mapper.DiaryEventMapper;
import com.aidiary.diary.mapper.DiaryMapper;
import com.aidiary.diary.service.DiaryGenerateExecutor;
import com.aidiary.diary.service.DiaryService;
import com.aidiary.diary.vo.*;
import com.aidiary.framework.constant.UserContext;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

@Slf4j
@Service
public class DiaryServiceImpl implements DiaryService {
    /** 任务类型：日记生成 */
        private static final String TASK_TYPE_DIARY_GENERATE = "diary_generate";
    /** async_retry_task.status 取值 */
    private static final int TASK_PENDING = 0;
    private static final int TASK_SUCCESS = 2;
    /** diary.status 取值 */
    private static final int DIARY_STATUS_GENERATING = 0;

    /** 日期时间格式化器 */
    private static final DateTimeFormatter DATE_TIME_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("HH:mm");

    @Autowired
    private DiaryMapper diaryMapper;
    @Autowired
    private ChatMessageMapper chatMessageMapper;
    @Autowired
    private ChatSessionMapper chatSessionMapper;
    @Autowired
    private AsyncRetryTaskMapper asyncRetryTaskMapper;
    @Autowired
    private DiaryGenerateExecutor diaryGenerateExecutor;
    @Autowired
    private DiaryEventMapper diaryEventMapper;

    @Override
    public DiariesPageVO getDiaries(DiaryQueryDTO query){
        Long userId = UserContext.getUserId();
        if (userId == null){
            throw BusinessException.of(ResultCode.UNAUTHORIZED);
        }
        // 如果页码或页大小为空，则使用默认值
        int pageNum = query.getPageNum() == null ? 1 : query.getPageNum();
        int pageSize = query.getPageSize() == null ? 20 : query.getPageSize();

        PageHelper.startPage(pageNum, pageSize);
        List<DiaryVO> list = diaryMapper.selectDiariesPage(query, userId);
        PageInfo<DiaryVO> page = new PageInfo<>(list);

        DiariesPageVO vo = new DiariesPageVO();
        vo.setTotal(page.getTotal());
        vo.setList(page.getList());
        return vo;
    }

    @Override
    public DiaryGenerateVO generateDiary(DiaryGenerateDTO queryDate){
        Long userId = UserContext.requireUserId();
        // 1.获取需要生成日记的日期 如果为空则使用最后一个已结束的日期
        LocalDate date = queryDate.getDiaryDate();
        if (date == null){
            date = DateUtils.toBelongDate(LocalDateTime.now().minusDays(1));
        }
        // 2.有效消息数为 0 → 40046
        int msgCount = chatMessageMapper.countForDiary(userId, date);
        if (msgCount == 0){
            throw BusinessException.of(ResultCode.DIARY_NO_MESSAGE);
        }
        // 3.已有日记且已成功 → 40043
        Diary existing = diaryMapper.selectByDate(userId, date);
        if (existing != null && Integer.valueOf(1).equals(existing.getStatus())){
            throw BusinessException.of(ResultCode.DIARY_ALREADY_EXISTS);
        }
        // 4.确保日记行存在且为生成中（必须在建任务前完成）
        Long diaryId;
        if (existing == null){
            try {
                diaryMapper.insertGenerating(userId, date);
                diaryId = diaryMapper.selectByDate(userId, date).getId();
            } catch (DuplicateKeyException e){
                // 并发下已被另一个请求建行，重查即可
                Diary again = diaryMapper.selectByDate(userId, date);
                diaryId = again.getId();
                diaryMapper.markGenerating(userId, date);
            }
        } else {
            diaryId = existing.getId();
            diaryMapper.markGenerating(userId, date);
        }
        // 5.防重复任务
        DiaryGenerateVO vo = new DiaryGenerateVO();
        vo.setDiaryId(diaryId);
        String bizId = userId + ":" + date;
        AsyncRetryTask active = asyncRetryTaskMapper.selectActiveByBizId(TASK_TYPE_DIARY_GENERATE, bizId);
        if (active != null){
            vo.setTaskId(active.getId());
            return vo;
        }
        // 6.新建任务
        AsyncRetryTask task = AsyncRetryTask.builder()
                .taskType(TASK_TYPE_DIARY_GENERATE)
                .bizId(bizId)
                .payload("{\"userId\":\"" + userId + "\",\"diaryDate\":\"" + date + "\"}")
                .status(TASK_PENDING)
                .retryCount(0)
                .maxRetry(3)
                .build();
        asyncRetryTaskMapper.insert(task);
        vo.setTaskId(task.getId());
        // 7.所有写库完成后再提交执行器（本方法不能加事务）
        diaryGenerateExecutor.submit(task.getId(), userId, date);
        return vo;
    }

    @Override
    public DiaryTaskStatusVO getGenerateStatus(Long taskId){
        Long userId = UserContext.requireUserId();
        // 1.查询任务
        AsyncRetryTask task = asyncRetryTaskMapper.selectById(taskId);
        if (task == null || !belongsTo(task.getBizId(), userId)){
            throw BusinessException.of(ResultCode.TASK_NOT_FOUND);
        }

        // 2.获取任务状态 如果status为空则默认pending
            // 2.1 否则根据status的值返回对应状态
        Integer st = task.getStatus();
        String statusText = st == null ? "pending" : switch (st){
            case 1 -> "processing";
            case 2 -> "success";
            case 3 -> "failed";
            default -> "pending";
        };

        // 3.获取任务进度 如果status为空则默认0  否则根据status的值返回对应进度
        Integer progress = st == null ? 0 : switch (st){
            case 1 -> 50;
            case 2 -> 100;
            default -> 0;
        };

        // 4.返回任务状态
        DiaryTaskStatusVO vo = new DiaryTaskStatusVO();
        vo.setTaskId(taskId);
        vo.setStatus(statusText);
        vo.setProgress(progress);
        vo.setErrorMessage(task.getErrorMsg());
        vo.setBelongDate(parseBizDate(task.getBizId()));

        // 5.成功后回填diaryId
        if (st == TASK_SUCCESS){
            LocalDate date = parseBizDate(task.getBizId());
            if (date != null){
                Diary diary = diaryMapper.selectByDate(userId,date);
                if (diary != null){
                    vo.setDiaryId(diary.getId());
                }
            }
        }
        return vo;
    }

    // 判定该任务是否属于当前用户
    private boolean belongsTo(String bizId,Long userId){
        // startsWith意思是判断bizId是否以userId + ":"开头
        return bizId != null && bizId.startsWith(userId + ":");
    }
    // 解析bizId中的日期 非法格式返回null
    private LocalDate parseBizDate(String bizId){
        if (bizId == null){
            return null;
        }
        String[] parts = bizId.split(":");
        if (parts.length < 2){
            return null;
        }
        try {
            return LocalDate.parse(parts[1]);
        } catch (DateTimeParseException e){
            return null;
        }
    }
    @Override
    public TodayDiaryStatusVO getTodayStatus(){
        Long userId = UserContext.requireUserId();

        LocalDate today = DateUtils.toBelongDate(LocalDateTime.now());
        Diary diary = diaryMapper.selectByDate(userId, today);
        TodayDiaryStatusVO vo = new TodayDiaryStatusVO();
        if (diary == null){
            vo.setHasDiary(false);
            vo.setStatus(0);
            vo.setDiaryId(null);
        } else {
            vo.setHasDiary(true);
            vo.setStatus(diary.getStatus());
            vo.setDiaryId(diary.getId());
        }
        return vo;
    }
    @Override
    public DiaryDetailVO getDiaryDetail(Long id){
        Long userId = UserContext.requireUserId();

        // 1.查询日记详情
        Diary diary = diaryMapper.selectDetailById(id,userId);
        if (diary == null){
            throw BusinessException.of(ResultCode.DIARY_NOT_FOUND);
        }
        // 2.查询事件表
        List<DiaryEvent> events = diaryEventMapper.selectByDiaryId(diary.getId());
        List<DiaryEventVO> eventVOs = new ArrayList<>(events.size());
        for (DiaryEvent e : events){
            DiaryEventVO ev = DiaryEventVO.builder()
                    .eventId(e.getId())
                    .eventType(e.getEventType())
                    .eventName(e.getEventName())
                    .eventTime(e.getEventTime() == null
                            ? null : e.getEventTime().format(TIME_FMT))
                    .location(e.getEventLocation())
                    .emotion(e.getEmotion())
                    .summary(e.getSummary())
                    .peopleInvolved(JsonUtils.parseList(e.getPeopleInvolved(), String.class))
                    .source("manual".equals(e.getSourceTurnId()) ? "manual" : "auto")
                    .build();
            eventVOs.add(ev);
        }
        DiaryDetailVO vo = DiaryDetailVO.builder()
                .id(diary.getId())
                .belongDate(diary.getDiaryDate() == null ? null : diary.getDiaryDate().toString())
                .title(diary.getTitle())
                .content(diary.getContent())
                .mood(diary.getMood())
                .weather(diary.getWeather())
                .wordCount(diary.getWordCount())
                .status(diary.getStatus())
                .aigcMarked(1)
                .generatedAt(diary.getGeneratedAt() == null ? null : diary.getGeneratedAt().format(DATE_TIME_FMT))
                .createdAt(diary.getCreatedAt() == null ? null : diary.getCreatedAt().format(DATE_TIME_FMT))
                .events(eventVOs)
                .build();
        return vo;
    }

    @Transactional
    @Override
    public OkVO updateDiary(Long id, DiaryUpdateDTO dto){
        Long userId = UserContext.requireUserId();
        // 1.判断日记是否存在
        Diary diary = diaryMapper.selectDetailById(id, userId);
        if (diary == null){
            throw BusinessException.of(ResultCode.DIARY_NOT_FOUND);
        }
        // 1.1 生成中不允许编辑，避免覆盖进行中的任务
        if (Integer.valueOf(DIARY_STATUS_GENERATING).equals(diary.getStatus())){
            throw BusinessException.of(ResultCode.OPERATION_NOT_ALLOWED);
        }
        // 2.重新统计正文数
        Integer wordCount = dto.getContent() == null ? null : countChars(dto.getContent());
        // 3.更新日记
        diaryMapper.updateDetail(userId,id,dto,wordCount);

        // 4.只替换手动事件：先删 manual，再插新 manual（AI 事件保留）
        if (dto.getEvents() != null){
            diaryEventMapper.deleteManualEventsByDiaryId(diary.getId(), 3);
            if (!dto.getEvents().isEmpty()){
                List<DiaryEvent> events = buildEvents(diary, dto.getEvents());
                diaryEventMapper.batchInsert(events);
            }
        }
        return OkVO.of();
    }

    /** 统计正文数 */
    private Integer countChars(String content){
        return content.replaceAll("\\s", "").length();
    }
    // 构建事件列表
    private List<DiaryEvent> buildEvents(Diary diary, List<DiaryEventDTO> eventDTOs){
        List<DiaryEvent> list = new ArrayList<>(eventDTOs.size());
        for (DiaryEventDTO dto : eventDTOs){
            DiaryEvent event = new DiaryEvent();
            event.setDiaryId(diary.getId());
            event.setUserId(diary.getUserId());
            event.setSourceTurnId("manual");
            event.setEventType(dto.getEventType());
            event.setEventName(dto.getEventName());
            event.setEventTime(toEventTime(diary.getDiaryDate(), dto.getEventTime()));
            event.setEventDate(diary.getDiaryDate());
            event.setEventLocation(dto.getLocation());
            event.setEmotion(dto.getEmotion());
            event.setSummary(dto.getSummary());
            if (dto.getPeopleInvolved() != null && !dto.getPeopleInvolved().isEmpty()){
                event.setPeopleInvolved(JsonUtils.toJson(dto.getPeopleInvolved()));
            }
            list.add(event);
        }
        return list;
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

    @Override
    public OkVO deleteDiary(Long id){
        Long userId = UserContext.requireUserId();
        // 1.判断日记是否存在
        Diary diary = diaryMapper.selectDetailById(id, userId);
        if (diary == null){
            throw BusinessException.of(ResultCode.DIARY_NOT_FOUND);
        }
        // 2.软删除日记
        int rows = diaryMapper.softDelete(userId, id);
        if (rows == 0 ){
            return OkVO.of();
        }
        // 3.软删除日记事件（deleted_source=1 表示随日记删除）
        diaryEventMapper.deleteEventsByDiaryId(diary.getId(), 1);
        // 4.更改会话状态 为记录中
        chatSessionMapper.updateStatusByDate(userId,diary.getDiaryDate(),0);

        return OkVO.of();
    }

    @Override
    public DiaryCalendarVO getCalendar(String yearMonth) {
        Long userId = UserContext.requireUserId();

        // 1.解析年月
        YearMonth yearmonth;
        try {
            // 1.1 YearMonth内置parse方法自动解析是否为日期
            yearmonth = YearMonth.parse(yearMonth);
        } catch (Exception e){
            throw BusinessException.of(ResultCode.PARAM_ERROR);
        }
        // 2.获取当月第一天与最后一天
        LocalDate start = yearmonth.atDay(1);
        LocalDate end = yearmonth.atEndOfMonth();

        // 3.查本月有日记的日记 给到map
        List<Diary> rows = diaryMapper.selectByMonth(userId, start, end);
        Map<String,Diary> byDate = new HashMap<>();
        for (Diary d : rows){
            byDate.put(d.getDiaryDate().toString(), d);
        }
        // 4.计算本月天数
        int daysInMonth = yearmonth.lengthOfMonth();
        // 4.1 创建days列表
        List<DiaryCalendarVO.DiaryDayVO> days = new ArrayList<>(daysInMonth);
        for (int day = 1;day <= daysInMonth;day++){
            // 4.1.1 atDay方法获取日期
            String dateStr = yearmonth.atDay(day).toString();
            // 4.1.2 获取该日期的日记
            Diary hit = byDate.get(dateStr);
            DiaryCalendarVO.DiaryDayVO item = new DiaryCalendarVO.DiaryDayVO();
            item.setDate(dateStr);
            item.setHasDiary(hit != null);
            item.setMood(hit == null ? null : hit.getMood());
            days.add(item);
        }
        // 5.构建日历VO
        DiaryCalendarVO vo = new DiaryCalendarVO();
        vo.setMonth(yearMonth);
        vo.setDays(days);
        return vo;
    }

    @Override
    public DiaryStatsVO getStats() {
        Long userId = UserContext.requireUserId();
        YearMonth yearMonth = YearMonth.now();
        LocalDate start = yearMonth.atDay(1);
        LocalDate end = yearMonth.atEndOfMonth();

        Integer totalCount = diaryMapper.countAll(userId); //日记总数
        Integer thisMonthCount = diaryMapper.countByMonth(userId, start, end); //当月日记总数
        Integer thisMonthWordCount = diaryMapper.sumWordsByMonth(userId, start, end); //当月日记总字数
        List<LocalDate> dates = diaryMapper.selectAllDates(userId);
        int[] streaks = calcStreak(dates);
        int currentStreak = streaks[0];
        int maxStreak = streaks[1];

        DiaryStatsVO vo = new DiaryStatsVO();
        vo.setTotalCount(totalCount.longValue());
        vo.setThisMonthCount(thisMonthCount);
        vo.setThisMonthWordCount(thisMonthWordCount);
        vo.setCurrentStreak(currentStreak);
        vo.setMaxStreak(maxStreak);
        return vo;
    }
    private int[] calcStreak(List<LocalDate> dates){
        // 1.判断日期列表是否为空
        if (dates.isEmpty()){
            return new int[]{0,0};
        }
        // 2.初始化最大连续天数和当前连续天数
        int maxStreak = 1;
        int currentRun = 1;
        // 3.遍历日期列表
        for (int i = 1; i < dates.size(); i++){
            // 3.1 判断当前日期是否连续 使用当天减去1天 与 数组下标i-1的位置进行比较
            if (dates.get(i).minusDays(1).equals(dates.get(i - 1))){
                currentRun++;
            } else currentRun = 1;
            // 3.2 更新最大连续天数maxStreak与currentRun对比谁大选谁
            maxStreak = Math.max(maxStreak,currentRun);
        }
        // 4.计算当前连续天数
        LocalDate today = DateUtils.toBelongDate(LocalDateTime.now());
        LocalDate lastDay = dates.get(dates.size() - 1);
        // 4.1 初始化当前连续天数 如果最后一天打卡不是今天或者昨天 那么当前连续打卡日期为0否则返回上面循环的currentRun
            int currentStreak = 0;
        // 5.判断最后一天是否是今天或昨天
        if (lastDay.equals(today) || lastDay.isEqual(today.minusDays(1))){
            currentStreak = currentRun;
        }
        return new int[]{currentStreak,maxStreak};
    }
    @Override
    public DiaryGenerateVO regenerate(Long id) {
        Long userId = UserContext.requireUserId();
        // 1.判断指定id的日记是否存在
        Diary diary = diaryMapper.selectDetailById(id,userId);
        if (diary == null){
            throw BusinessException.of(ResultCode.DIARY_NOT_FOUND);
        }
        DiaryGenerateVO vo = new DiaryGenerateVO();
        vo.setDiaryId(diary.getId());
        // 2.防重复：进行中的任务直接复用
        String bizId = userId + ":" + diary.getDiaryDate();
        AsyncRetryTask active = asyncRetryTaskMapper.selectActiveByBizId(TASK_TYPE_DIARY_GENERATE, bizId);
        if (active != null){
            vo.setTaskId(active.getId());
            return vo;
        }
        // 3.置生成中：0/1/2/3 一律 → 0，旧正文保留
        diaryMapper.markGenerating(userId, diary.getDiaryDate());
        // 4.新建任务
        AsyncRetryTask task = AsyncRetryTask.builder()
                .taskType(TASK_TYPE_DIARY_GENERATE)
                .bizId(bizId)
                .payload("{\"userId\":\"" + userId + "\",\"diaryDate\":\"" + diary.getDiaryDate() + "\"}")
                .status(TASK_PENDING)
                .retryCount(0)
                .maxRetry(3)
                .build();
        asyncRetryTaskMapper.insert(task);
        vo.setTaskId(task.getId());
        // 5.提交任务
        diaryGenerateExecutor.submit(task.getId(), userId, diary.getDiaryDate());
        return vo;
    }


    @Override
    public RecyclePageVO getDeletedDiaries(int pageNum, int pageSize) {
       Long userId = UserContext.requireUserId();

       PageHelper.startPage(pageNum, pageSize);
       List<RecycleDiaryVO> list = diaryMapper.selectRecyclePage(userId);
       PageInfo<RecycleDiaryVO> page = new PageInfo(list);

        RecyclePageVO vo = new RecyclePageVO();
       vo.setList(page.getList());
       vo.setTotal(page.getTotal());
       return vo;
    }

    @Transactional
    @Override
    public OkVO restoreDiary(Long id) {
        Long userId = UserContext.requireUserId();
        // 1.从回收站中查询指定id的日记
        Diary diary = diaryMapper.selectDeletedById(id,userId);
        if (diary == null){
            // 1.1日记不存在
            throw BusinessException.of(ResultCode.DIARY_NOT_FOUND);
        }

        // 2.判断日记是否在恢复期内
        long now = System.currentTimeMillis() / 1000;
        long expireBefore = now - 30L * 24 * 3600;
        if (diary.getDeleted() == null || diary.getDeleted() < expireBefore){
            throw BusinessException.of(ResultCode.DIARY_RECOVERY_PERIOD_OVER);
        }

        // 3.从回收站中查询指定id的日记的日期
        LocalDate date = diary.getDiaryDate();
        Diary restored = diaryMapper.selectByDate(userId,date);
        if (restored != null){
            // 3.1日记已存在 无法恢复
            throw BusinessException.of(ResultCode.DIARY_ALREADY_EXISTS);
        }
        // 4.恢复日记
        try {
        int rows = diaryMapper.restoreDiary(id,userId);
        if (rows == 0){
                throw BusinessException.of(ResultCode.DIARY_NOT_FOUND);
            }
        } catch (DuplicateKeyException e){
            throw BusinessException.of(ResultCode.DIARY_ALREADY_EXISTS);
        }
        // 5.恢复日记事件
        Long diaryId = id;
        diaryEventMapper.restoreDiaryById(diaryId);
        int sessionStatus = Integer.valueOf(1).equals(diary.getStatus()) ? 1 : 0;
        chatSessionMapper.updateStatusByDate(userId, date, sessionStatus);
        return OkVO.of();
    }

    @Transactional
    @Override
    public OkVO permanentDiary(Long id) {
        Long userId = UserContext.requireUserId();
        // 1.从回收站中查询指定id的日记
        Diary diary = diaryMapper.selectDeletedById(id,userId);
        if (diary == null){
            // 1.1日记不存在
            throw BusinessException.of(ResultCode.DIARY_NOT_FOUND);
        }
        // 2.物理删除事件
        Long diaryId = id;
        diaryEventMapper.deletePhysicallyByDiaryId(diaryId);
        // 3.物理删除日记
        diaryMapper.permanentDiary(id,userId);
        return OkVO.of();
    }
}
