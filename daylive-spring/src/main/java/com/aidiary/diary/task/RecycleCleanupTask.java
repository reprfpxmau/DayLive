package com.aidiary.diary.task;

import com.aidiary.common.utils.RedissonLock;
import com.aidiary.diary.service.RecycleCleanupService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class RecycleCleanupTask {

    // 锁key
    private static final String LOCK_KEY = "recycle_cleanup";
    // 租期（秒）
    private static final long LOCK_TTL_SECONDS = 30 * 60;

    @Autowired
    private RecycleCleanupService recycleCleanupService;
    @Autowired
    private RedissonLock redissonLock;

    @Scheduled(cron = "${daylive.cleanup.recycle-cron:0 0 2 * * ?}", zone = "Asia/Shanghai")
    public void clean(){
        // 尝试获取锁
        boolean isLocked = redissonLock.tryLock(LOCK_KEY,LOCK_TTL_SECONDS,TimeUnit.SECONDS);
        if (!isLocked){
            log.info("回收站清理任务：未获取到锁，跳过本次执行");
            return;
        }
        // 尝试获取锁成功，执行回收站清理任务
        long start = System.currentTimeMillis();
        try {
            // 执行回收站清理任务
            int count = recycleCleanupService.cleanExpired();
            log.info("回收站清理任务完成，清理了{}条数据，耗时{}", count, System.currentTimeMillis() - start);
        } catch (Exception e){
            log.error("回收站清理任务执行异常", e);
        } finally {
            redissonLock.unlock(LOCK_KEY);
        }
    }
}
