package com.aidiary.chat.service.impl;

import com.aidiary.chat.dto.ChatSessionDTO;
import com.aidiary.chat.mapper.ChatSessionMapper;
import com.aidiary.chat.service.ChatService;
import com.aidiary.chat.vo.ChatTodayVO;
import com.aidiary.chat.vo.SessionPageVO;
import com.aidiary.common.exception.BusinessException;
import com.aidiary.common.result.ResultCode;
import com.aidiary.common.utils.DateUtils;
import com.aidiary.framework.constant.UserContext;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
public class ChatServiceImpl implements ChatService {

    @Autowired
    private ChatSessionMapper chatSessionMapper;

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
}
