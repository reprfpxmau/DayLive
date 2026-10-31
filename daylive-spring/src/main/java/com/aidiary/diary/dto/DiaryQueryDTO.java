package com.aidiary.diary.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Data
public class DiaryQueryDTO {

    private String keyword;
    private String mood;
    private String eventType;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;

    @Min(value = 1, message = "页码从 1 开始")
    private Integer pageNum;
    @Min(value = 1, message = "每页至少 1 条")
    @Max(value = 100, message = "每页最多显示 100 条数据")
    private Integer pageSize;

}
