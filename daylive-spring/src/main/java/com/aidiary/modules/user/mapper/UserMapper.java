package com.aidiary.modules.user.mapper;

import com.aidiary.modules.user.dto.RemindUpdateDTO;
import com.aidiary.modules.user.entity.User;
import com.aidiary.modules.user.vo.RemindVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

@Mapper
public interface UserMapper {

    /**
     * 根据openid查询用户
     * 登录主路径
     * @param主要作用是将方法参数传递给SQL语句中的占位符
     */
    User selectByOpenid(@Param("openid") String openid);

     /**
     * 插入用户
     */
     int insert(User user);

     /**
      * 最后一次登录时间
      */
     int updateLastLoginAt(@Param("id") Long id,@Param("lastLoginAt") LocalDateTime lastLoginAt);

    /**
     * 根据id查询用户
     * @param id
     * @return
     */
    User selectById(@Param("id") Long id);

    /**
     * 根据id更新用户
     * @param user
     * @return
     */
    void updateById(User user);

    /**
     * 按手机号哈希查用户
     * @param phoneHash
     */
    User selectByPhoneHash(@Param("phoneHash") String phoneHash);

    /**
     * 绑定手机号
     */
    int updatePhone(
            @Param("id") Long id,
            @Param("phoneEncrypted") String phoneEncrypted,
            @Param("phoneHash") String phoneHash
    );

    /**
     * 更新提醒设置
     * */
    void updateRemind(
            @Param("id") Long id,
            @Param("remindEnabled") Integer remindEnabled,
            @Param("remindTime") String remindTime
    );

    /**
     * 统计日记数
     * @param userId
     * @return
     */
    long diaryCount(@Param("id") Long userId);
    /**
     * 统计连续记录天数
     * @param userId
     * @return
     */
    int currentStreak(@Param("id") Long userId);
    /**
     * 统计字数
     * @param userId
     * @return
     */
    long totalWordCount(@Param("id") Long userId);
    /**
     * 长期记忆条数
     * @param userId
     * @return
     */
    int memoryCount(@Param("id") Long userId);
}
