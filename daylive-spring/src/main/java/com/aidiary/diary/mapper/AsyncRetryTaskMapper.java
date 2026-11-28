package com.aidiary.diary.mapper;

import com.aidiary.diary.entity.AsyncRetryTask;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AsyncRetryTaskMapper {

    // 根据业务ID查询活跃任务
    AsyncRetryTask selectActiveByBizId(
                                @Param("taskType") String taskType,
                                @Param("bizId") String bizId);
    // 根据ID查询任务
    AsyncRetryTask selectById(@Param("id") Long id);

    // 插入任务
    int insert(AsyncRetryTask task);

    // 更新任务状态
    int updateStatus(@Param("id") Long id,
                     @Param("status") int status,
                     @Param("errorMsg") String errorMsg);
}
