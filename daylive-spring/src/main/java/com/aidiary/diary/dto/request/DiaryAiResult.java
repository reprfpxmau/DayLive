package com.aidiary.diary.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class DiaryAiResult {
    private String title;
    private String content;
    private String mood;
    private String weather;

    @JsonProperty("word_count")
    private Integer wordCount;

}
