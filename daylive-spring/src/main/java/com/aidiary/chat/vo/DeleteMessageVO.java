package com.aidiary.chat.vo;

import lombok.Data;


/**
 * 删除消息结果
 * 判定是否需要重新生成日记
 * */
@Data
public class DeleteMessageVO {
    /**
     * 是否需要重新生成当天日记
     * true = 该消息所属日期已有成功日记，且该消息原本参与生成
     */
    private Boolean needRegenerateDiary;
}
