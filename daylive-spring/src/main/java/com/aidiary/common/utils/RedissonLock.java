package com.aidiary.common.utils;

import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 定时任务分布式锁(Redisson)
 * key:daylive:lock:task:{taskName}
 * */
@Component
public class RedissonLock {

    private static final String PREFIX = "daylive:lock:task:";

    @Autowired
    private RedissonClient redissonClient;

    /**
     * 固定租期加锁（看门狗关闭）
     * @param taskName  任务名
     * @param leaseTime 租期
     * @param unit      时间单位
     * @return true=抢到锁
     */
    public boolean tryLock(String taskName, long leaseTime, TimeUnit unit){
        // 获取锁对象
        RLock lock = redissonClient.getLock(PREFIX + taskName);
        try {
            /*
            waitTime:0, leaseTime:leaseSeconds, unit:TimeUnit.SECONDS
            传入leaseTime参数，表示锁的租期，单位为秒。此时看门狗将不会自动续期。
            * */
            return lock.tryLock(0, leaseTime, unit);
        } catch (InterruptedException e) {
            // 恢复中断状态
            Thread.currentThread().interrupt();
            return false;
        }
    }

    public void unlock(String taskName){
        RLock lock = redissonClient.getLock(PREFIX + taskName);
        // isHeldByCurrentThread:判断锁是否被当前线程持有
        if (lock.isHeldByCurrentThread()){
            lock.unlock();
        }
    }

    public boolean tryLockWatchDog(String taskName){
        RLock lock = redissonClient.getLock(PREFIX + taskName);
        try {
            /*
            waitTime:0, unit:TimeUnit.SECONDS
            传入waitTime参数，表示等待时间，单位为秒。如果锁被其他线程持有，则当前线程将等待指定时间。
            不传入leaseTime参数，看门狗将自动续期。
            * */
            return lock.tryLock(0,TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
