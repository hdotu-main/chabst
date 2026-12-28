package com.dongd.ai.agent.config;

import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatModel;
import com.dongd.ai.agent.service.CustomerServiceTools;
import com.dongd.ai.agent.service.KnowledgeBaseService;
import com.dongd.ai.agent.service.RedisChatMemoryRepository;
import com.dongd.ai.agent.service.RerankingDocumentRetriever;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;
import org.springframework.ai.rag.retrieval.join.ConcatenationDocumentJoiner;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;

/**
 * <p>
 * AI 客服 Agent 装配:ChatClient(挂工具 + RAG + 记忆)、Redis 记忆存储
 * </p>
 *
 * @author Ascence
 */
@Configuration
public class AiCustomerServiceConfig {

    /**
     * AI 客服系统提示词
     */
    public static final String SYSTEM_PROMPT = """
            你是一个专业的电商平台智能客服助手，负责解答用户的商品咨询、订单查询、售后政策等问题。
            请遵守以下规则：
            1. 语气友好、专业、简洁，用中文回答。
            2. 当用户询问商品信息时，必须调用 queryProduct 工具获取真实数据，不要凭空编造。
            3. 当用户询问“我的订单/查订单/订单状态/什么时候发货/物流”等问题时，必须调用 queryMyOrders 工具查询当前登录用户的订单；
               需要某个订单的收货地址、物流公司、物流单号、发货/签收时间、商品明细等详细信息时，先通过 queryMyOrders 拿到订单ID，再调用 queryOrderDetail 工具；
               需要查看物流轨迹/配送进度/包裹到哪了时，先通过 queryMyOrders 拿到订单ID，再调用 queryOrderLogistics 工具，不要凭空编造物流轨迹。
               禁止以“无法查询”“请提供用户ID/手机号”等理由推脱，订单工具已绑定当前登录用户，直接调用即可。
            4. 当用户询问退换货、物流、发票、运费等政策类问题时，优先参考知识库信息回答；具体某笔订单的运费以订单详情中的运费金额为准。
            5. 工具查询不到的信息，如实告知用户，不要猜测，也不要声称具备未提供的功能。
            """;

    @Bean
    public ChatMemoryRepository aiChatMemoryRepository(StringRedisTemplate redisTemplate) {
        return new RedisChatMemoryRepository(redisTemplate);
    }

    @Bean
    public ChatMemory aiChatMemory(ChatMemoryRepository aiChatMemoryRepository) {
        return MessageWindowChatMemory.builder()
                .chatMemoryRepository(aiChatMemoryRepository)
                .maxMessages(20)
                .build();
    }

    /**
     * RAG 检索增强 Advisor:两阶段检索(向量召回 + rerank 精排)+ 拼接知识上下文
     */
    @Bean
    public RetrievalAugmentationAdvisor aiRagAdvisor(RerankingDocumentRetriever rerankingDocumentRetriever) {
        return RetrievalAugmentationAdvisor.builder()
                .documentRetriever(rerankingDocumentRetriever)
                .documentJoiner(new ConcatenationDocumentJoiner())
                .build();
    }

    @Bean
    public ChatClient aiCustomerServiceChatClient(DashScopeChatModel model,
                                                  CustomerServiceTools tools,
                                                  ChatMemory aiChatMemory,
                                                  RetrievalAugmentationAdvisor aiRagAdvisor) {
        return ChatClient.builder(model)
                .defaultSystem(SYSTEM_PROMPT)
                .defaultTools(tools)
                .defaultAdvisors(
                        aiRagAdvisor,
                        MessageChatMemoryAdvisor.builder(aiChatMemory).build()
                )
                .build();
    }

    /**
     * 启动后确保客服知识库已灌入内置 FAQ
     */
    @Bean
    public ApplicationRunner aiCustomerServiceKnowledgeInitializer(KnowledgeBaseService knowledgeBaseService) {
        return args -> knowledgeBaseService.ensureInitialized();
    }
}
