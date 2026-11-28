package com.aidiary.diary.task;

import com.aidiary.common.utils.RedissonLock;
import com.aidiary.diary.entity.AsyncRetryTask;
import com.aidiary.diary.mapper.AsyncRetryTaskMapper;
import com.aidiary.diary.service.AsyncTaskDispatcher;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;


/**
 * 定时任务：异步任务重试
 * 每分钟扫描status=0，到期任务，status=1且锁到期任务
 * */
@Slf4j
@Service
public class AsyncTaskRetryTask {

    private static final String LOCK_KEY = "async_task_retry";
    // 锁租期
    private static final int LOCK_SECONDS = 5 * 60;
    // 单次扫描数量
    private static final int BATCH_SIZE = 60;
    // 任务锁租期 最大任务耗时
    private static final int TASK_LOCK_TTL_SECONDS = 10 * 60;
    // 当前实例标识UUID
    private static final String LOCKED_BY = UUID.randomUUID().toString();

    @Autowired
    private AsyncRetryTaskMapper asyncRetryTaskMapper;
    @Autowired
    private AsyncTaskDispatcher asyncTaskDispatcher;
    @Autowired
    private RedissonLock redissonLock;

    @Scheduled(cron = "${daylive.task.retry-cron:0 * * * * ?}",zone = "Asia/Shanghai")
    public void retry(){
        if (!redissonLock.tryLock(LOCK_KEY,LOCK_SECONDS, TimeUnit.SECONDS)){
            return;
        }
        try {
            List<AsyncRetryTask> candidates = asyncRetryTaskMapper.selectRetryCandidates(BATCH_SIZE);
            if (candidates.isEmpty()){
                return;
            }
            int claimed = 0;
            for (AsyncRetryTask task : candidates){
                int rows = asyncRetryTaskMapper.claimTask(task.getId(), task.getStatus(),LOCKED_BY, TASK_LOCK_TTL_SECONDS);
                if (rows == 0){
                    continue;
                }
                int attempts = task.getRetryCount() == null ? 1 : task.getRetryCount() + 1;
                if (attempts >= task.getMaxRetry()){
                    asyncRetryTaskMapper.updateStatus(task.getId(), 3, "超过最大重试次数");
                    log.warn("任务超过最大尝试次数，任务ID：{}", task.getId());
                    continue;
                }
                asyncTaskDispatcher.dispatch(task);
                claimed++;
            }
            log.info("异步任务重试：候选{}条，派发{}条",candidates.size(),claimed);
        } catch (Exception e){
            log.error("异步任务重试失败", e);
        } finally {
            redissonLock.unlock(LOCK_KEY);
        }
    }
}
