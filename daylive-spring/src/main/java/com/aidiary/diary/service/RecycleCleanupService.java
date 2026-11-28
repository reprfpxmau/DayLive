package com.aidiary.diary.service;

import com.aidiary.diary.mapper.DiaryEventMapper;
import com.aidiary.diary.mapper.DiaryMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

@Slf4j
@Service
public class RecycleCleanupService {

    // 一批处理数量
    private static final int BATCH_SIZE = 200;

    @Autowired
    private DiaryMapper diaryMapper;
    @Autowired
    private DiaryEventMapper diaryEventMapper;

    // 事务管理器
    @Autowired
    private PlatformTransactionManager transactionManager;

    @Value("${daylive.cleanup.recycle-retention-days:30}")
    private int retentionDays;

    public int cleanExpired() {

        long before = System.currentTimeMillis() / 1000 - retentionDays * 24L * 3600;
        // 创建事务模板
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        int total = 0; // 总处理数量
        while(true){
            // 查询过期的删除的日记ID列表
            List<Long> ids = diaryMapper.selectExpiredDeletedIds(before, BATCH_SIZE);
            if (ids.isEmpty()) break;
            tx.executeWithoutResult(status -> {
                diaryEventMapper.deleteEventsByDiaryIds(ids);
                diaryMapper.deleteDiariesByIds(ids);
            });
            total += ids.size();
            log.info("回收站本批清理 {} 条数据，共清理 {} 条数据", ids.size(), total);
            if (ids.size() < BATCH_SIZE){
                break;
            }
        }
        return total;
    }
}
