package com.aidiary.diary.vo;

import lombok.Data;

import java.util.List;

@Data
public class RecyclePageVO {
    private Long total;
    private List<RecycleDiaryVO> list;
}