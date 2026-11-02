package com.aidiary.diary.mapper;

import com.aidiary.diary.entity.AsyncTask;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AsyncTaskMapper {

    // 根据业务ID查询活跃任务
    AsyncTask selectActiveByBizId(
                                @Param("taskType") String taskType,
                                @Param("bizId") String bizId);
    // 根据ID查询任务
    AsyncTask selectById(@Param("id") Long id);

    // 插入任务
    int insert(AsyncTask task);

    // 更新任务状态
    int updateStatus(@Param("id") Long id,
                     @Param("status") int status,
                     @Param("errorMsg") String errorMsg);
}
