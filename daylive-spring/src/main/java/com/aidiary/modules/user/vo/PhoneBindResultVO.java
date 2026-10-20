package com.aidiary.modules.user.vo;


import lombok.Data;

@Data
public class PhoneBindResultVO {
    private String phoneMasked; // 手机号脱敏
    public static PhoneBindResultVO of(String phone){
        PhoneBindResultVO vo = new PhoneBindResultVO();
        vo.setPhoneMasked(maskPhone(phone));
        return vo;
    }

    public static String maskPhone(String phone){
        if(phone == null || phone.length() < 7){
            return phone;
        }
    return phone.substring(0,3) + "****" + phone.substring(phone.length()-4);
    }
}
