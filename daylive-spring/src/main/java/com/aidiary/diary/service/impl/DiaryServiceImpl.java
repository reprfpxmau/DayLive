package com.aidiary.diary.service.impl;


import com.aidiary.common.exception.BusinessException;
import com.aidiary.common.result.ResultCode;
import com.aidiary.diary.dto.DiaryQueryDTO;
import com.aidiary.diary.mapper.DiaryMapper;
import com.aidiary.diary.service.DiaryService;
import com.aidiary.diary.vo.DiariesPageVO;
import com.aidiary.diary.vo.DiaryVO;
import com.aidiary.framework.constant.UserContext;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class DiaryServiceImpl implements DiaryService {
    @Autowired
    private DiaryMapper diaryMapper;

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
}
