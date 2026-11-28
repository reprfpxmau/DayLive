package com.aidiary.diary.mapper;

import com.aidiary.diary.entity.AsyncRetryTask;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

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

    // 标记任务为处理中，并写入锁定信息
    int markProcessing(@Param("id") Long id,
                       @Param("lockedBy") String lockedBy,
                       @Param("lockSeconds") int lockSeconds);

    // 查询重试候选任务
    List<AsyncRetryTask> selectRetryCandidates(@Param("limit") int limit);

    // 抢占任务
    int claimTask(@Param("id") Long id,
                  @Param("fromStatus") int fromStatus,
                  @Param("lockedBy") String lockedBy,
                  @Param("lockSeconds") int lockSeconds);
}
