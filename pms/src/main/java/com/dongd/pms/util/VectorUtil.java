package com.dongd.pms.util;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.Base64;
import java.util.List;
import java.util.Map;

/**
 * 向量工具类 - 用于图片向量化
 * <p>
 * 使用阿里云百炼多模态向量模型（multimodal-embedding-v1）直接对图片生成向量，
 * 与图片识图搜索查询端保持同一向量空间。
 * </p>
 *
 * @author Ascence
 */
@Slf4j
@Component
public class VectorUtil {

    private static final String DEFAULT_EMBEDDING_URL =
            "https://dashscope.aliyuncs.com/api/v1/services/embeddings/multimodal-embedding/multimodal-embedding";

    private final String apiKey;
    private final String embeddingUrl;
    private final String model;
    private final int dimension;

    public VectorUtil(
            @Value("${spring.ai.openai.api-key:}") String apiKey,
            @Value("${pms.vector.embedding-url:" + DEFAULT_EMBEDDING_URL + "}") String embeddingUrl,
            @Value("${pms.vector.model:multimodal-embedding-v1}") String model,
            @Value("${pms.vector.dimension:1024}") int dimension) {
        this.apiKey = apiKey;
        this.embeddingUrl = embeddingUrl;
        this.model = model;
        this.dimension = dimension;
    }

    /**
     * 将图片文件转换为向量
     *
     * @param file 图片文件
     * @return 向量字符串（pgvector格式）
     */
    public String imageToVector(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        try {
            return imageToVector(file.getBytes(), file.getContentType(), file.getOriginalFilename());
        } catch (Exception e) {
            log.error("图片向量化失败: {}", file.getOriginalFilename(), e);
            return null;
        }
    }

    /**
     * 将图片字节转换为向量
     *
     * @param bytes       图片字节
     * @param contentType 图片 MIME 类型
     * @param name        图片来源名称（仅用于日志）
     * @return 向量字符串（pgvector格式）
     */
    public String imageToVector(byte[] bytes, String contentType, String name) {
        if (bytes == null || bytes.length == 0) {
            return null;
        }
        try {
            log.info("开始处理图片向量化: {}", name);
            String type = StrUtil.blankToDefault(contentType, "image/jpeg");
            if (!type.startsWith("image/")) {
                type = "image/jpeg";
            }
            String dataUri = "data:" + type + ";base64,"
                    + Base64.getEncoder().encodeToString(bytes);
            return embedImage(dataUri);
        } catch (Exception e) {
            log.error("图片向量化失败: {}", name, e);
            return null;
        }
    }

    /**
     * 从图片 URL 将图片转换为向量
     *
     * @param imageUrl 图片 URL（http(s) 或 data:image/...）
     * @return 向量字符串（pgvector格式）
     */
    public String urlToVector(String imageUrl) {
        if (StrUtil.isBlank(imageUrl)) {
            return null;
        }
        try {
            log.debug("开始处理图片向量化: {}", StrUtil.maxLength(imageUrl, 120));
            return embedImage(imageUrl);
        } catch (Exception e) {
            // 模型服务无法直接拉取图片时，下载后转 Base64 重试
            if (imageUrl.startsWith("http")) {
                try {
                    String dataUri = downloadToDataUri(imageUrl);
                    return embedImage(dataUri);
                } catch (Exception fallbackError) {
                    log.error("图片向量化失败: {}", StrUtil.maxLength(imageUrl, 160), fallbackError);
                    return null;
                }
            }
            log.error("图片向量化失败: {}", StrUtil.maxLength(imageUrl, 160), e);
            return null;
        }
    }

    /**
     * 调用多模态向量模型生成图片向量
     */
    private String embedImage(String imageInput) {
        if (StrUtil.isBlank(apiKey)) {
            throw new IllegalStateException("未配置模型 API Key（spring.ai.openai.api-key）");
        }
        Map<String, Object> payload = Map.of(
                "model", model,
                "input", Map.of("contents", List.of(Map.of("image", imageInput))),
                "parameters", Map.of("dimension", dimension)
        );
        try (HttpResponse response = HttpRequest.post(embeddingUrl)
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .body(JSONUtil.toJsonStr(payload))
                .timeout(60000)
                .execute()) {
            String body = response.body();
            if (!response.isOk()) {
                throw new IllegalStateException("向量接口返回状态 " + response.getStatus() + ": " + StrUtil.maxLength(body, 300));
            }
            JSONObject result = JSONUtil.parseObj(body);
            JSONObject output = result.getJSONObject("output");
            if (output == null) {
                throw new IllegalStateException("向量接口返回缺少 output: " + StrUtil.maxLength(body, 300));
            }
            JSONArray embeddings = output.getJSONArray("embeddings");
            if (embeddings == null || embeddings.isEmpty()) {
                throw new IllegalStateException("向量接口返回空 embeddings: " + StrUtil.maxLength(body, 300));
            }
            JSONArray embedding = embeddings.getJSONObject(0).getJSONArray("embedding");
            if (embedding == null || embedding.size() != dimension) {
                throw new IllegalStateException("向量维度不符合预期，期望 " + dimension
                        + "，实际 " + (embedding == null ? 0 : embedding.size()));
            }
            float[] vector = new float[dimension];
            for (int i = 0; i < dimension; i++) {
                vector[i] = embedding.getDouble(i).floatValue();
            }
            return arrayToPgVector(vector);
        }
    }

    /**
     * 下载图片并转为 data URI，作为模型无法直接访问 URL 时的回退方案
     */
    private String downloadToDataUri(String imageUrl) {
        try (HttpResponse response = HttpRequest.get(imageUrl)
                .header("User-Agent", "Mozilla/5.0")
                .timeout(30000)
                .execute()) {
            if (!response.isOk()) {
                throw new IllegalStateException("下载图片失败，状态 " + response.getStatus());
            }
            byte[] bytes = response.bodyBytes();
            if (bytes == null || bytes.length == 0) {
                throw new IllegalStateException("下载图片为空");
            }
            String contentType = response.header("Content-Type");
            if (StrUtil.isBlank(contentType) || !contentType.startsWith("image/")) {
                contentType = detectImageContentType(bytes);
            }
            return "data:" + contentType.split(";")[0] + ";base64,"
                    + Base64.getEncoder().encodeToString(bytes);
        }
    }

    private String detectImageContentType(byte[] bytes) {
        if (bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G') {
            return "image/png";
        }
        if (bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (bytes.length >= 6
                && bytes[0] == 'G' && bytes[1] == 'I' && bytes[2] == 'F') {
            return "image/gif";
        }
        if (bytes.length >= 12
                && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return "image/webp";
        }
        return "image/jpeg";
    }

    /**
     * 将向量转换为 pgvector 格式
     *
     * @param vector 向量数组
     * @return pgvector格式的字符串 "[1.1,2.2,3.3]"
     */
    public String arrayToPgVector(float[] vector) {
        if (vector == null || vector.length == 0) {
            return null;
        }
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < vector.length; i++) {
            sb.append(vector[i]);
            if (i < vector.length - 1) {
                sb.append(",");
            }
        }
        sb.append("]");
        return sb.toString();
    }

    /**
     * 计算两个向量之间的余弦相似度
     *
     * @param vec1 向量1
     * @param vec2 向量2
     * @return 相似度（0-1之间）
     */
    public float cosineSimilarity(float[] vec1, float[] vec2) {
        if (vec1.length != vec2.length) {
            throw new IllegalArgumentException("向量维度不一致");
        }

        float dotProduct = 0;
        float norm1 = 0;
        float norm2 = 0;

        for (int i = 0; i < vec1.length; i++) {
            dotProduct += vec1[i] * vec2[i];
            norm1 += vec1[i] * vec1[i];
            norm2 += vec2[i] * vec2[i];
        }

        return (float) (dotProduct / (Math.sqrt(norm1) * Math.sqrt(norm2)));
    }
}
