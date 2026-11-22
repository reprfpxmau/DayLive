package com.aidiary.chat.service.impl;

import com.aidiary.ai.service.AiProxyService;
import com.aidiary.chat.dto.ChatSessionDTO;
import com.aidiary.chat.dto.request.ChatSendRequest;
import com.aidiary.chat.dto.request.ChatStreamRequest;
import com.aidiary.chat.entity.ChatMessage;
import com.aidiary.chat.mapper.ChatMessageMapper;
import com.aidiary.chat.mapper.ChatSessionMapper;
import com.aidiary.chat.service.ChatService;
import com.aidiary.chat.vo.*;
import com.aidiary.common.exception.BusinessException;
import com.aidiary.common.result.ResultCode;
import com.aidiary.common.utils.DateUtils;
import com.aidiary.diary.mapper.DiaryEventMapper;
import com.aidiary.diary.service.EventExtractService;
import com.aidiary.framework.constant.UserContext;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class ChatServiceImpl implements ChatService {

    @Autowired
    private ChatSessionMapper chatSessionMapper;
    @Autowired
    private ChatMessageMapper chatMessageMapper;
    @Autowired
    private DiaryEventMapper diaryEventMapper;
    @Autowired
    private AiProxyService aiProxyService;
    @Autowired
    private EventExtractService eventExtractService;
    @Resource(name = "diaryTaskExecutor")
    private ThreadPoolTaskExecutor diaryTaskExecutor;


    /**
     * 今日时间线
     * @return ChatTodayVO
     * */
    @Override
    public ChatTodayVO getToday() {
        // 1.获取当前用户ID
        Long userId = UserContext.getUserId();
        if(userId == null){
            throw BusinessException.of(ResultCode.UNAUTHORIZED);
        }
        // 2.获取日切点
        LocalDate belongData = DateUtils.toBelongDate(LocalDateTime.now());
        // 3.查询今日会话
        ChatTodayVO vo = chatSessionMapper.selectTodayVO(userId, belongData);
        // 对话未创建则创建对话
        if(vo == null){
            try {
                ChatSessionDTO dto = new ChatSessionDTO();
                dto.setUserId(userId);
                dto.setDiaryDate(belongData);
                chatSessionMapper.insert(dto);
            } catch (DuplicateKeyException e) {
                log.info( "并发创建冲突,userId={},belongDate={},重查" , userId, belongData);
            }
        }
        vo = chatSessionMapper.selectTodayVO(userId, belongData);
        if(vo == null){
            throw BusinessException.of(ResultCode.INTERNAL_ERROR,"时间线创建失败");
        }
        return vo;
    }

    /**
     * 获取历史会话
     * @param pageNum
     * @param pageSize
     * @return
     * */
    @Override
    public SessionPageVO getHistory(int pageNum, int pageSize) {
        Long userId = UserContext.getUserId();
        if(userId == null){
            throw BusinessException.of(ResultCode.UNAUTHORIZED);
        }
        LocalDate belongData = DateUtils.toBelongDate(LocalDateTime.now());

        // 分页：紧挨着此代码的下一行查询会被自动分页
        PageHelper.startPage(pageNum, pageSize);
        List<ChatTodayVO> list = chatSessionMapper.selectHistory(userId, belongData); //该查询结果被PageHelper分页封装
        PageInfo<ChatTodayVO> page = new PageInfo<>(list); // list被PageHelper封装后赋值给page构造对象

        SessionPageVO vo = new SessionPageVO();
        vo.setTotal(page.getTotal());
        vo.setList(page.getList());
        return vo;
    }

    /**
     * 发送消息到AI服务端
     * */
    @Override
    public void sendMessage(ChatSendRequest req, SseEmitter emitter){
        Long userId = UserContext.getUserId();
        if (userId == null){
            throw BusinessException.of(ResultCode.UNAUTHORIZED);
        }
        // 1.复用getToday方法获取/创建今日会话
        ChatTodayVO today = getToday();
        Long sessionId = today.getSessionId();
        LocalDate belongDate = today.getBelongDate();

        // 2.查询历史消息构建上下文消息
        List<ChatStreamRequest.ChatMessage> history = buildContext(sessionId);
        // 3.保存用户消息
        saveUserMessage(req, userId, sessionId, belongDate);
        // 4.落助手占位
        String aiMsgId = UUID.randomUUID().toString().replace("-", "");
        saveAiPlaceholder(aiMsgId, sessionId, userId, belongDate, req.getTurnId());

        // 5.组装发给Python的请求
        ChatStreamRequest pyReq = new ChatStreamRequest();
        pyReq.setUserId(userId);
        pyReq.setTurnId(req.getTurnId());
        pyReq.setContent(req.getContent());
        pyReq.setMessages(history);

        // 6.转发调用AI服务端 落库 + 更新统计
        aiProxyService.chatStream(
                pyReq,
                emitter,
                aiMsgId,
                sessionId,
                belongDate,
                (fullText, tokens) -> {
                    markAiDone(userId, aiMsgId, fullText, tokens);
                    chatSessionMapper.updateStats(sessionId, 2, LocalDateTime.now());
                    // TODO 事件抽取 已完成
                    String turnId = req.getTurnId();
                    diaryTaskExecutor.execute(() -> {
                        try {
                            eventExtractService.extract(userId,belongDate,turnId);
                        } catch (Exception e){
                            log.warn("事件抽取任务异常 userId={}, turnId={}", userId, turnId, e);
                        }
                    });
                },
                status -> markAiEnded(userId, aiMsgId, status));
    }
    /** 占位 */
    private void saveAiPlaceholder(String aiMsgId, Long sessionId, Long userId,
                                   LocalDate belongDate, String turnId) {
        ChatMessage msg = ChatMessage.builder()
                .msgId(aiMsgId)
                .sessionId(sessionId)
                .userId(userId)
                .belongDate(belongDate)
                .role("assistant")
                .messageType("text")
                .turnId(turnId)
                .generateStatus(0)
                .build();
        chatMessageMapper.insertPlaceholder(msg);
    }

    /** 正常结束：写正文 + tokens + 状态 1 */
    private void markAiDone(Long userId, String msgId, String content, Integer tokens){
        int rows = chatMessageMapper.updateAssistantDone(
                userId, msgId, content, tokens == null ? 0 : tokens);
        if (rows == 0){
            log.warn("助手消息已结束或不存在，跳过更新 msgId={}", msgId);
        }
    }

    /** 失败/取消：2 或 3 */
    private void markAiEnded(Long userId, String msgId, Integer status){
        int rows = chatMessageMapper.updateGenerateStatus(userId, msgId, status);
        if (rows == 0){
            log.info("助手消息已结束，忽略状态回写 msgId={}, status={}", msgId, status);
        }
    }


    /**
     * 根据会话ID构建上下文消息
     * 最近20条
     * */
    private List<ChatStreamRequest.ChatMessage> buildContext(Long sessionId){
        List<ChatMessage> rows = chatMessageMapper.selectRecent(sessionId,20);
        Collections.reverse(rows); // 反转

        List<ChatStreamRequest.ChatMessage> list = new ArrayList<>(rows.size());
        for (ChatMessage row : rows){
            if(!"user".equals(row.getRole()) && !"assistant".equals(row.getRole())){
                continue;
            }
            ChatStreamRequest.ChatMessage m = new ChatStreamRequest.ChatMessage();
            m.setRole(row.getRole());
            m.setContent(row.getContent());
            list.add(m);
        }
        return list;
    }

    /**
     * 用户消息保存
     * */
    private void saveUserMessage(ChatSendRequest req,Long userId,
                                 Long sessionId,LocalDate belongDate){
        ChatMessage msg = ChatMessage.builder()
                .msgId(req.getMsgId())
                .sessionId(sessionId)
                .userId(userId)
                .belongDate(belongDate)
                .role("user")
                .content(req.getContent())
                .messageType(req.getMessageType())
                .mediaUrl(req.getMediaUrl())
                .turnId(req.getTurnId())
                .build();
        try {
            chatMessageMapper.insert(msg);
            // 首条消息落库时补写时间线标题（SQL 仅在 title 为空时生效）
            String title = buildSessionTitle(req);
            if (title != null && !title.isEmpty()){
                chatSessionMapper.updateTitleIfEmpty(sessionId, title);
            }
        } catch (DuplicateKeyException e){
            log.info("消息重复提交，已忽略，msgId={}",req.getMsgId());
        }
    }

    /** 时间线标题：取首条消息摘要，最多 30 个字符 */
    private String buildSessionTitle(ChatSendRequest req){
        if ("image".equals(req.getMessageType())){
            return "[图片]";
        }
        if ("audio".equals(req.getMessageType())){
            return "[语音]";
        }
        if (req.getContent() == null){
            return null;
        }
        String text = req.getContent().trim().replaceAll("\\s+", " ");
        if (text.isEmpty()){
            return null;
        }
        return text.length() > 30 ? text.substring(0, 30) : text;
    }

    /**
     * 消息列表分页查询
     * */
    @Override
    public MessagePageVO getMessages(int pageNum, int pageSize, LocalDate belongDate) {
        Long userId = UserContext.getUserId();
        if(userId == null){
            throw BusinessException.of(ResultCode.UNAUTHORIZED);
        }

        // 1.令下方的查询结果进行分页
        PageHelper.startPage(pageNum, pageSize);
        List<ChatMessage> rows = chatMessageMapper.selectPageByDate(userId, belongDate);
        // 1.1 获取分页结果 将rows封装到pageInfo对象中
        PageInfo<ChatMessage> pageInfo = new PageInfo<>(rows);

        // 2.将ChatMessage转换为ChatMessageVO 将rows给voList
        List<ChatMessageVO> voList = new ArrayList<>(rows.size());
            // 2.1 增强for循环 遍历rows将每个row转换为ChatMessageVO并添加到voList
        for (ChatMessage row : rows){
            voList.add(toMessageVO(row));
        }
        // 3.构建结果VO
        MessagePageVO vo = new MessagePageVO();
        vo.setTotal(pageInfo.getTotal());
        vo.setList(voList);
        return vo;
    }
    // 日期时间格式化器
    private static final DateTimeFormatter DATE_TIME_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    // 将ChatMessage转换为ChatMessageVO
    private ChatMessageVO toMessageVO(ChatMessage m){
        ChatMessageVO vo = ChatMessageVO.builder()
                .id(m.getId())
                .turnId(m.getTurnId())
                .role(m.getRole())
                .messageType(m.getMessageType())
                .content(m.getContent())
                .mediaUrl(m.getMediaUrl())
                .asrText(null)
                .generateStatus(m.getGenerateStatus() == null ? 1 : m.getGenerateStatus())
                .excludeFromDiary(parseIntOrZero(m.getExcludeFromDiary()))
                .aigcMarked(parseIntOrZero(m.getAigcMarked()))
                .createdAt(m.getCreatedAt() == null ? null : m.getCreatedAt().format(DATE_TIME_FMT))
                .msgId(m.getMsgId())
                .build();
        return vo;
    }
    // 将字符串转换为整数，失败时返回0
    private Integer parseIntOrZero(String s){
        if (s == null || s.isEmpty()){
            return 0;
        }
        try {
            return Integer.valueOf(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * 根据消息ID获取消息
     * */
    @Override
    public ChatMessageVO getMessage(String msgId) {
        Long userId = UserContext.getUserId();
        if (userId == null){
            throw BusinessException.of(ResultCode.UNAUTHORIZED);
        }
        ChatMessage message = chatMessageMapper.selectByMsgId(userId,msgId);
        if (message == null){
            throw  BusinessException.of(ResultCode.MESSAGE_NOT_FOUND);
        }
        ChatMessageVO vo = toMessageVO(message);
        return vo;
    }

    /**
     * 根据消息ID删除消息
     * */
    @Transactional(rollbackFor = Exception.class)
    @Override
    public DeleteMessageVO deleteMessage(String msgId){
        Long userId = UserContext.getUserId();
        if(userId == null){
            throw BusinessException.of(ResultCode.UNAUTHORIZED);
        }
        // 1. 根据消息ID查询当前要删除的消息
        ChatMessage msg = chatMessageMapper.selectByMsgId(userId,msgId);
        if (msg == null){
            throw BusinessException.of(ResultCode.MESSAGE_NOT_FOUND);
        }
        // 2.新建calcNeedRegenerateDiary私有方法用来计算三个维度判定是否需要重新生成日记
        Boolean needRegenerate = calcNeedRegenerateDiary(userId,msg);

        // 3.deleted设置删除时间，清空正文与媒体文件
        int rows = chatMessageMapper.softDelete(userId,msgId);
        if (rows == 0){
            //  rows为0则有0条消息被更新 所以会返回0 代表删除失败
            log.warn("消息已被并发删除，msgId={}", msgId);
        }
        // 4.消息数量 - 1 rows被更新1条数据时才将减少消息数量
        if (rows > 0){
            chatSessionMapper.decreaseMessageCount(msg.getSessionId(),rows);
            // 5.级联事件：该轮抽出的事件失效（deleted_source=2 表示因删消息删除）
            diaryEventMapper.softDeleteByTurnId(userId, msg.getTurnId(), 2);
            // 6.日记已生成时置为需重算（SQL 内限定 status=1）
            if (Boolean.TRUE.equals(needRegenerate)){
                chatMessageMapper.markDiaryNeedRegenerate(userId, msg.getBelongDate());
            }
        }

        // 5.构建结果VO
        DeleteMessageVO vo = new DeleteMessageVO();
        vo.setNeedRegenerateDiary(needRegenerate);
        return vo;
    }
    private Boolean calcNeedRegenerateDiary(Long userId,ChatMessage msg){
        // 维度1:查会话状态
        ChatTodayVO day = chatSessionMapper.selectTodayVO(userId, msg.getBelongDate());
        if (day == null || day.getDiaryStatus() == null ) {
            // 1.1 如果日记状态不存在，则不需要重新生成
            return false;
        }
        // 维度2:查日记是否生成
        if (day.getDiaryStatus() != 1){
            // 2.1 如果日记未生成则不需要重新生成
            return false;
        }
        // 维度3:查看是否为不写入日记
        if ("1".equals(msg.getExcludeFromDiary())){
            // 2.1 如果是不写入日记，则不需要重新生成 (1为是)
            return false;
        }
        return true;
    }

    /**
     * 根据消息ID标记消息为不写入日记*/
    @Transactional(rollbackFor = Exception.class)
    @Override
    public DiaryMarkVO excludeFromDiary(String msgId) {
        return markDiaryInclusion(msgId, 1);
    }
    /**
     * 根据消息ID标记消息为取消不写入日记*/
    @Transactional(rollbackFor = Exception.class)
    @Override
    public DiaryMarkVO includeInDiary(String msgId) {
        return markDiaryInclusion(msgId, 0);
    }
    /**
     * 查询当前日期的日记状态
     * */
    private Integer getCurrentDiaryStatus(Long userId, LocalDate date){
        ChatTodayVO day = chatSessionMapper.selectTodayVO(userId, date);
        if (day == null || day.getDiaryStatus() == null){
            return 0;
        }
        return day.getDiaryStatus();
    }
    /**
     * 抽离不写入日记/取消不写入日记方法
     * */
    private DiaryMarkVO markDiaryInclusion(String msgId, int flag) {
        Long userId = UserContext.getUserId();
        if (userId == null){
            throw BusinessException.of(ResultCode.UNAUTHORIZED);
        }
        // 1. 根据消息ID查询当前要标记的消息
        ChatMessage msg = chatMessageMapper.selectByMsgId(userId,msgId);
        if (msg == null){
            throw BusinessException.of(ResultCode.MESSAGE_NOT_FOUND);
        }
        // 2. 标记消息为不写入日记 flag
        Integer rowsEx = chatMessageMapper.markExcludeFromDiary(userId,msgId,flag);
        DiaryMarkVO vo = new DiaryMarkVO();
        if (rowsEx == 0){
            vo.setOk(false);
            vo.setDiaryStatus(getCurrentDiaryStatus(userId, msg.getBelongDate()));
        }
        // 3.标记会话为需要重新生成日记
        Integer diaryRows = chatMessageMapper.markDiaryNeedRegenerate(userId, msg.getBelongDate());
        if (diaryRows > 0){
            diaryRows = 3;
        }else {
            diaryRows = getCurrentDiaryStatus(userId, msg.getBelongDate());
        }
        vo.setOk(true);
        vo.setDiaryStatus(diaryRows);
        return vo;
    }
}

