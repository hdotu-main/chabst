package com.dongd.crm.task;

import com.dongd.crm.service.InteractionSyncService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 将 Redis 中累计的点赞计数增量、收藏操作批量同步到数据库
 */
@Component
@RequiredArgsConstructor
public class InteractionSyncTask {

    private final InteractionSyncService interactionSyncService;

    @Scheduled(fixedDelay = 1000, initialDelay = 1000)
    public void sync() {
        interactionSyncService.flush();
    }
}
