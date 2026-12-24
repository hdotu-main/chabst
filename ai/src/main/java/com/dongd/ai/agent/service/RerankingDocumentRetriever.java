package com.dongd.ai.agent.service;

import com.alibaba.cloud.ai.dashscope.rerank.DashScopeRerankModel;
import com.alibaba.cloud.ai.dashscope.rerank.DashScopeRerankOptions;
import com.alibaba.cloud.ai.document.DocumentWithScore;
import com.alibaba.cloud.ai.model.RerankRequest;
import com.alibaba.cloud.ai.model.RerankResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.rag.Query;
import org.springframework.ai.rag.retrieval.search.DocumentRetriever;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * <p>
 * 两阶段检索器(粗排召回 + 精排重排):
 * 1. 先用 pgvector 向量相似度召回 topK 候选
 * 2. 再用 DashScope rerank 模型(gte-rerank)按语义相关性精排,保留 topN
 * </p>
 *
 * <p>实现 {@link DocumentRetriever},可挂到 Spring AI RAG 管线
 * {@link org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor} 中。</p>
 *
 * @author Ascence
 */
@Slf4j
@Component
public class RerankingDocumentRetriever implements DocumentRetriever {

    /**
     * 只检索 AI 客服知识库的数据,与话题等其他向量数据隔离
     */
    private static final String FILTER_EXPRESSION = "type == 'ai_customer_service'";

    private final VectorStore vectorStore;
    private final DashScopeRerankModel rerankModel;

    /**
     * 粗排召回条数
     */
    @Value("${spring.ai.dashscope.rerank.recall-top-k:8}")
    private int recallTopK;

    /**
     * 精排后保留条数
     */
    @Value("${spring.ai.dashscope.rerank.top-n:3}")
    private int rerankTopN;

    public RerankingDocumentRetriever(VectorStore vectorStore, DashScopeRerankModel rerankModel) {
        this.vectorStore = vectorStore;
        this.rerankModel = rerankModel;
    }

    @Override
    public List<Document> retrieve(Query query) {
        // 1. 粗排:向量召回
        SearchRequest searchRequest = SearchRequest.builder()
                .query(query.text())
                .topK(recallTopK)
                .filterExpression(FILTER_EXPRESSION)
                .build();
        List<Document> candidates = vectorStore.similaritySearch(searchRequest);

        if (candidates == null) {
            return java.util.Collections.emptyList();
        }
        if (candidates.size() <= rerankTopN) {
            log.debug("知识库召回 {} 条,无需精排", candidates.size());
            return candidates;
        }

        // 2. 精排:rerank 模型按语义相关性重排
        try {
            DashScopeRerankOptions options = DashScopeRerankOptions.builder()
                    .topN(rerankTopN)
                    .build();
            RerankResponse response = rerankModel.call(new RerankRequest(query.text(), candidates, options));

            List<Document> reranked = response.getResults().stream()
                    .map(DocumentWithScore::getOutput)
                    .limit(rerankTopN)
                    .toList();
            log.debug("知识库召回 {} 条,rerank 精排保留 {} 条", candidates.size(), reranked.size());
            return reranked;
        } catch (Exception e) {
            // rerank 失败时降级为直接返回召回结果
            log.warn("rerank 精排失败,降级为向量召回结果: {}", e.getMessage());
            return candidates.stream().limit(rerankTopN).toList();
        }
    }
}
