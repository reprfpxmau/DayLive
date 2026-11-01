package com.aidiary.diary.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.time.LocalDate;

@Data
public class DiaryGenerateDTO {

    // 反JSON序列化时，使用@JsonProperty注解指定JSON中的字段名
    @JsonProperty("diary_date")
    @JsonFormat(shape = JsonFormat.Shape.STRING,pattern = "yyyy-MM-dd")
    private LocalDate diaryDate;
}
