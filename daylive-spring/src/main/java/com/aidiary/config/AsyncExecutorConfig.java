package com.aidiary.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
public class AsyncExecutorConfig {
    // 线程名称前缀
    public static final String THREADNAME = "diary-gen";
    // 线程池核心线程数
    public static final int CORE_POOL_SIZE = 2;
    // 线程池最大线程数
    public static final int MAX_POOL_SIZE = 4;
    // 线程池等待任务完成的最长时间
    public static final int AWAIT_TERMINATION_SECONDS = 120;
    /*
     * 日记生成异步执行器
     * corePoolSize: 核心线程数 2足够 ollama对同一模型是串行处理的
     *
     */

    @Bean("diaryTaskExecutor")
    public ThreadPoolTaskExecutor diaryTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(CORE_POOL_SIZE); // 核心线程数
        executor.setMaxPoolSize(MAX_POOL_SIZE); // 最大线程数
        executor.setThreadNamePrefix(THREADNAME); // 线程名称前缀，用于标识线程
        executor.setWaitForTasksToCompleteOnShutdown(true); // 等待任务完成后再关闭线程池
        executor.setAwaitTerminationSeconds(AWAIT_TERMINATION_SECONDS); // 等待任务完成的最长时间，单位为秒
        executor.initialize(); // 初始化线程池
        return executor;
    }
}
