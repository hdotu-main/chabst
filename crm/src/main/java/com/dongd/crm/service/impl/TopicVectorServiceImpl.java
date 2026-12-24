package com.dongd.crm.service.impl;

import com.dongd.crm.pojo.entity.Topic;
import com.dongd.crm.service.ITopicService;
import com.dongd.crm.service.TopicVectorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TopicVectorServiceImpl implements TopicVectorService {

    private final VectorStore vectorStore;
    private final ITopicService topicService;
    private final JdbcTemplate jdbcTemplate;

    @Override
    @Transactional
    public void syncToVector() {
        List<Topic> topicList = topicService.lambdaQuery()
                .gt(Topic::getCreateTime, LocalDateTime.now().minusYears(1))
                .and(w -> w.ge(Topic::getPopularity, 1000))
                .or(w -> w.lt(Topic::getPopularity, 1000)
                        .gt(Topic::getCreateTime, LocalDateTime.now().minusDays(7)))
                .list();
        log.info("数据库中查找到的话题: {}", topicList);

        if (topicList.size() > 3000) {
            topicList = topicList.subList(0, 3000);
        }

        List<Document> documents = topicList.stream()
                .map(topic -> {
                    Map<String, Object> metadata = new HashMap<>();
                    metadata.put("topicId", topic.getId());
                    metadata.put("popularity", topic.getPopularity());
                    // PgVectorStore 要求 ID 必须是 UUID 格式
                    return new Document(UUID.randomUUID().toString(), topic.getName(), metadata);
                })
                .toList();

        clearVector();

        // 分批处理，每批最多 10 条（API 限制）
        int batchSize = 10;
        for (int i = 0; i < documents.size(); i += batchSize) {
            int end = Math.min(i + batchSize, documents.size());
            List<Document> batch = documents.subList(i, end);
            log.info("同步向量进度: {}/{}", end, documents.size());
            vectorStore.add(batch);
        }

        log.info("向量同步完成，共 {} 条", documents.size());
    }

    @Override
    public void clearVector() {
        jdbcTemplate.execute("DELETE FROM vector_store");
    }

    @Override
    public List<Map<String, Object>> search(String query) {
        SearchRequest hotSearchRequest = SearchRequest
                .builder()
                .query(query)
                .topK(6)
                .filterExpression("popularity > 1000")
                .build();
        SearchRequest newSearchRequest = SearchRequest
                .builder()
                .query(query)
                .topK(6)
                .filterExpression("popularity < 1000")
                .build();
        List<Map<String, Object>> hotMetadata = vectorStore.similaritySearch(hotSearchRequest)
                .stream()
                .map(Document::getMetadata)
                .toList();
        List<Map<String, Object>> newMetadata = vectorStore.similaritySearch(newSearchRequest)
                .stream()
                .map(Document::getMetadata)
                .toList();
        List<Map<String, Object>> list = new ArrayList<>();
        list.addAll(hotMetadata);
        list.addAll(newMetadata);
        List<Map<String, Object>> distinctList = list.stream().distinct().collect(Collectors.toList());
        Collections.shuffle(distinctList);

        return distinctList;
    }
}
