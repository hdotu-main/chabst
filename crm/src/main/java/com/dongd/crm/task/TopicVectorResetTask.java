package com.dongd.crm.task;

import com.dongd.crm.service.TopicVectorService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TopicVectorResetTask {

    private final TopicVectorService topicVectorService;

    @Scheduled(cron = "0 0 9 * * Mon")
    @PostConstruct
    public void resetTopicVector() {
        topicVectorService.syncToVector();
    }
}
