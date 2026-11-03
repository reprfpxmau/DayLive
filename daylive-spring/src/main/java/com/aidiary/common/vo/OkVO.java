package com.aidiary.common.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class OkVO {
    private Boolean ok;

    public static OkVO of(){
        return new OkVO(true);
    }
}
