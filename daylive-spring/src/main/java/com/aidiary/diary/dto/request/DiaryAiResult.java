package com.aidiary.diary.dto.request;

import lombok.Data;

/**
 * 日记生成结果（Python → Java）
 * 事件抽取部分由后续独立功能补充
 * */
@Data
public class DiaryAiResult {
    private String title;
    private String content;
    private String mood;
    private String weather;
}
