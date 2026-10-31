package com.aidiary.diary.vo;

import lombok.Data;

import java.util.List;

@Data
public class DiariesPageVO {
    private Long total;
    private List<DiaryVO> list;
}
