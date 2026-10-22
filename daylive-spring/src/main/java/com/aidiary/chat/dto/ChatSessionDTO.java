package com.aidiary.chat.dto;

import lombok.Data;
import java.time.LocalDate;

@Data
public class ChatSessionDTO {
    private Long id;
    private Long userId;
    private LocalDate diaryDate;
}
