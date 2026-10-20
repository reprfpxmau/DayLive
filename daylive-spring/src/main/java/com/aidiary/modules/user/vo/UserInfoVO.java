package com.aidiary.modules.user.vo;

import com.aidiary.modules.user.entity.User;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserInfoVO {
    private Long id;
    private String openid;
    private String nickname;
    private String avatar;
    private Integer gender;
    private String phoneMasked;
    private LocalDateTime createdAt;


    // 静态工厂:无手机号场景调用(AuthServiceImpl登录/刷新用),转发给重载版
    public static UserInfoVO of (User user) {
        return of(user,null);
    }
    // 静态工厂:实体转VO,接收解密后的明文手机号(getCurrentUser调用)
    public static UserInfoVO of(User user,String phonePlain){
        UserInfoVO vo = new UserInfoVO();
        vo.setId(user.getId());
        vo.setOpenid(maskOpenid(user.getOpenid()));
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatarUrl());
        vo.setGender(user.getGender());
        vo.setPhoneMasked(phonePlain == null ? null : maskPhone(phonePlain));
        vo.setCreatedAt(user.getCreatedAt());
        return vo;
    }

    // 静态工厂:脱敏处理openid 隐藏前6位和后4位
    private static String maskOpenid(String openid){
        if (openid == null || openid.length() <= 8) {
            return openid;
        }
        return openid.substring(0,6) + "****" + openid.substring(openid.length() - 4);
    }

    private static String maskPhone(String phone){
        if (phone == null || phone.length() < 7){
            return phone;
        }
        return phone.substring( 0 , 3 ) + "****" + phone.substring(phone.length() - 4 );
    }
}
