package com.aidiary.modules.user.service.impl;

import com.aidiary.common.exception.BusinessException;
import com.aidiary.common.result.ResultCode;
import com.aidiary.common.utils.AESUtils;
import com.aidiary.framework.constant.UserContext;
import com.aidiary.modules.user.dto.BindPhoneDTO;
import com.aidiary.modules.user.dto.OverviewVO;
import com.aidiary.modules.user.dto.RemindUpdateDTO;
import com.aidiary.modules.user.dto.UserUpdateDTO;
import com.aidiary.modules.user.entity.User;
import com.aidiary.modules.user.mapper.UserMapper;
import com.aidiary.modules.user.service.UserService;
import com.aidiary.modules.user.vo.PhoneBindResultVO;
import com.aidiary.modules.user.vo.RemindVO;
import com.aidiary.modules.user.vo.UserInfoVO;
import com.aidiary.modules.wechat.service.WechatService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private UserMapper userMapper;
    @Autowired
    private WechatService wechatService;

    @Value("${encrypt.key}")
    private String encryptKey;

    /**
     * 获取当前用户信息
     * @return UserInfoVO
     */
    @Override
    public UserInfoVO getCurrentUser() {
        // 1.从ThreadLocal拿当前用户id
        Long userId = UserContext.getUserId();
        if (userId == null){
            throw BusinessException.of(ResultCode.UNAUTHORIZED);
        }

        // 2.查询用户信息
        User user = userMapper.selectById(userId);
        if (user == null){
            throw BusinessException.of(ResultCode.UNAUTHORIZED,"用户不存在或已注销");
        }

        // 3.提取手机号
        String phonePlain = null;
        if(user.getPhoneEncrypted() != null){
            phonePlain = AESUtils.decrypt(user.getPhoneEncrypted(),encryptKey);
        }
        return UserInfoVO.of(user,phonePlain);
    }

    /**
     * 更新用户信息
     * @Param UserUpdateDTO
     * */
    @Override
    public void updateUserInfo(UserUpdateDTO userUpdateDTO) {
        // 1.从ThreadLocal拿当前用户id
        Long userId = UserContext.getUserId();
        if (userId == null){
            throw BusinessException.of(ResultCode.UNAUTHORIZED);
        }
        // 2.查询用户信息是否存在
        User user = userMapper.selectById(userId);
        if ( user == null){
            throw BusinessException.of(ResultCode.UNAUTHORIZED,"用户不存在或已注销");
        }
        // 3.更新用户信息
            user.setId(userId);
            user.setNickname(userUpdateDTO.getNickname());
            user.setAvatarUrl(userUpdateDTO.getAvatarUrl());
            user.setGender(userUpdateDTO.getGender());
        // 4.更新数据库
            userMapper.updateById(user);
    }

    /**
     * 存入加密后的手机号
     */
    @Override
    public PhoneBindResultVO bindPhone(BindPhoneDTO dto){
        // 1.查找当前用户信息
        Long userId = UserContext.getUserId();
        User user = userMapper.selectById(userId);
        if(user == null){
            throw BusinessException.of(ResultCode.UNAUTHORIZED,"用户不存在或已注销");
        }
        // 2.微信获取手机号明文
        String phone = wechatService.getPhoneNumber(dto.getCode());

        // 3.唯一性校验 使用哈希查重
        String phoneHash = AESUtils.sha256Hex(phone);
        User exist = userMapper.selectByPhoneHash(phoneHash);
        if (exist != null && !exist.getId().equals(userId)){
            throw BusinessException.of(ResultCode.PHONE_ALREADY_BOUND);
        }

        // 4.加密储存到数据库
        String encrypted = AESUtils.encrypt(phone,encryptKey);

        // 5.更新数据库
        userMapper.updatePhone(userId,encrypted,phoneHash);
        return PhoneBindResultVO.of(phone);
    }

    /**
     * 获取提醒信息
     * @return RemindVO
     */
    @Override
    public RemindVO getRemind() {
        Long userId = UserContext.getUserId();
        if (userId == null){
            throw BusinessException.of(ResultCode.UNAUTHORIZED);
        }
        User user = userMapper.selectById(userId);
        if(user == null){
            throw BusinessException.of(ResultCode.UNAUTHORIZED,"用户不存在或已注销");
        }
        RemindVO vo = RemindVO.builder()
                .enabled(user.getRemindEnabled() != null && user.getRemindEnabled() == 1)
                .remindTime(user.getRemindTime())
                .build();
        return vo;
    }

    /**
     * 更新提醒设置
     * @param dto
     * */
    @Override
    public void updateRemind(RemindUpdateDTO dto) {
        Long userId = UserContext.getUserId();
        if (userId == null){
            throw BusinessException.of(ResultCode.UNAUTHORIZED);
        }

        if (Boolean.TRUE.equals(dto.getEnabled()) && dto.getRemindTime() == null){
            throw BusinessException.of(ResultCode.PARAM_ERROR,"提醒时间不能为空");
        }

        Integer enabled = Boolean.TRUE.equals(dto.getEnabled()) ? 1 : 0;
        String remindTime = dto.getRemindTime();
        userMapper.updateRemind(userId,enabled,remindTime);
    }

    /**
     * 获取用户概览信息
     * @return OverviewVO
     */
    @Override
    public OverviewVO getOverview() {
        Long userId = UserContext.getUserId();
        if (userId == null){
            throw BusinessException.of(ResultCode.UNAUTHORIZED);
        }
        OverviewVO vo = new OverviewVO();
        vo.setDiaryCount(userMapper.diaryCount(userId));
        vo.setCurrentStreak(userMapper.currentStreak(userId));
        vo.setTotalWordCount(userMapper.totalWordCount(userId));
        vo.setMemoryCount(userMapper.memoryCount(userId));
        return vo;

    }
}

