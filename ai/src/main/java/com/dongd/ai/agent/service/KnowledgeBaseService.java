package com.dongd.ai.agent.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * AI 客服知识库服务:内置客服 FAQ 向量化入库,并提供检索
 * </p>
 *
 * @author Ascence
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KnowledgeBaseService {

    /**
     * 知识库文档类型标识(用于与话题等其他向量数据隔离)
     */
    private static final String TYPE_KEY = "type";
    private static final String TYPE_VALUE = "ai_customer_service";

    private final VectorStore vectorStore;

    /**
     * 内置客服 FAQ(每段作为一个知识条目)
     */
    private static final List<String> FAQ_ITEMS = List.of(
            "退货政策:支持7天无理由退换货,商品需保持完好、不影响二次销售。非质量问题退货运费由买家承担,质量问题运费由商家承担。",
            "发货时效:现货商品下单后48小时内发货,预售商品按商品页标注时间发货。发货后会通过短信通知物流单号。",
            "发票:支持开具增值税电子普通发票,下单时可在订单页面申请,发票抬头可选择个人或企业。",
            "支付方式:支持支付宝、微信支付。支付成功后订单状态变为待发货,未支付订单超时会自动关闭。",
            "售后流程:在订单详情页点击申请售后,选择退货或换货,填写原因并提交,客服会在24小时内审核处理。",
            "运费说明:运费按商品绑定的运费模板计算,支持按重量或按件数计费,并可按地区设置首重/续重费用;运费模板可配置满额包邮或满件包邮,偏远地区运费可能不同。具体运费以订单确认页和订单详情中的运费金额为准。",
            "物流查询:订单发货后,可在“我的订单”列表的订单卡片查看物流公司和物流单号,也可在订单详情页的“物流信息”查看物流公司、物流单号、物流轨迹以及发货和签收时间;未发货订单暂不显示物流信息。",
            "优惠券使用:优惠券在下单结算时自动抵扣,满减券需满足门槛金额,优惠券不可叠加使用,过期自动失效。"
    );

    /**
     * 同步知识库:清空旧知识后重新灌入内置 FAQ
     */
    public void sync() {
        // 先删除旧的客服知识,避免重复
        try {
            vectorStore.delete(TYPE_KEY + " == '" + TYPE_VALUE + "'");
        } catch (Exception e) {
            log.warn("清空旧知识库失败,继续同步: {}", e.getMessage());
        }

        List<Document> documents = new java.util.ArrayList<>();
        for (int i = 0; i < FAQ_ITEMS.size(); i++) {
            String id = java.util.UUID.nameUUIDFromBytes(("ai-cs-faq-" + i).getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
            documents.add(new Document(id, FAQ_ITEMS.get(i), Map.of(TYPE_KEY, TYPE_VALUE)));
        }
        vectorStore.add(documents);
        log.info("AI客服知识库同步完成,共 {} 条", documents.size());
    }

    /**
     * 确保客服知识库已初始化:知识库为空时自动同步内置 FAQ,已有数据则跳过
     * <p>启动时调用,避免 RAG 检索不到任何知识导致客服只能给出通用回复</p>
     */
    public void ensureInitialized() {
        try {
            if (search("退货政策", 1).isEmpty()) {
                log.info("AI客服知识库为空,开始自动同步内置FAQ");
                sync();
            } else {
                log.info("AI客服知识库已存在,跳过自动同步");
            }
        } catch (Exception e) {
            log.warn("AI客服知识库初始化失败,可稍后通过 /ai-customer-service/knowledge/sync 手动同步: {}", e.getMessage());
        }
    }

    /**
     * 检索客服知识
     */
    public List<Document> search(String query, int topK) {
        SearchRequest request = SearchRequest.builder()
                .query(query)
                .topK(topK)
                .filterExpression(TYPE_KEY + " == '" + TYPE_VALUE + "'")
                .build();
        return vectorStore.similaritySearch(request);
    }
}
