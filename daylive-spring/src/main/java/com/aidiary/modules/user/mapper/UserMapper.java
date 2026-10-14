package com.aidiary.modules.user.mapper;

import com.aidiary.modules.user.entity.User;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

public interface UserMapper {

    /**
     * 根据openid查询用户
     * 登录主路径
     * @param主要作用是将方法参数传递给SQL语句中的占位符
     */
    User selectByOpenid(@Param("openid") String openid);

    /**
     * 按 openid 查「任意状态」的最新一条（含已注销 deleted > 0）
     * 用于识别注销冷静期：正常查不到时，再看这条是不是注销中的账号
     * 唯一索引是 (openid, deleted)，同一 openid 可能有多行，按 id 倒序取最新
     */ User selectLatestByOpenid ( @Param("openid") String openid) ;

     /**
     * 插入用户
     */
     int insert(User user);

     /**
      * 最后一次登录时间
      */
     int updateLastLoginAt(@Param("id") Long id,@Param("lastLoginAt") LocalDateTime lastLoginAt);


}
