package com.aidiary.diary.service;

import com.aidiary.diary.dto.DiaryQueryDTO;
import com.aidiary.diary.vo.DiariesPageVO;


public interface DiaryService {

    /**
     * 获取日记分页列表
     * @param query 查询条件
     * @return 日记分页列表
     */
    DiariesPageVO getDiaries(DiaryQueryDTO query);
}
