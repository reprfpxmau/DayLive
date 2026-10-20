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
    private LocalDateTime createAt;

    // 静态工厂:实体转VO
    public static UserInfoVO of(User user){
        UserInfoVO vo = new UserInfoVO();
        vo.setId(user.getId());
        vo.setOpenid(maskOpenid(user.getOpenid()));
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatarUrl());
        vo.setGender(user.getGender());
        vo.setPhoneMasked(null);
        vo.setCreateAt(user.getCreateAt());
        return vo;
    }

    // 静态工厂:脱敏处理openid 隐藏前6位和后4位
    private static String maskOpenid(String openid){
        if (openid == null || openid.length() <= 8) {
            return openid;
        }
        return openid.substring(0,6) + "****" + openid.substring(openid.length() - 4);
    }
}
