package com.dongd.crm.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.dongd.common.util.MinioUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.content.Media;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class AiUtil {

    private final ChatClient textAuthChatClient;
    private final ChatClient imageAuthChatClient;
    private final ChatClient imagesAuthChatClient;
    private final MinioUtil minioUtil;
    private final ChatClient transPhoto2TextChatClient;

    public Boolean textAuth(String text) {
        if (StrUtil.isBlank(text)) {
            log.info("文本审核跳过: 文本为空");
            return true;
        }

        String result = textAuthChatClient
                .prompt()
                .user(text)
                .call()
                .content();

        return parseAuthResult(result, "文本", StrUtil.maxLength(text, 50));
    }

    public Boolean imageAuth(String fileUrl) {
        if (StrUtil.isEmpty(fileUrl)) {
            log.info("文件地址为空");
            return true;
        }

        String fileName = fileUrl.substring(fileUrl.lastIndexOf("/") + 1);
        if (!fileName.matches(".*\\.(jpg|jpeg|png|gif|bmp|webp|svg|ico)$")) {
            log.info("文件类型错误:\n{}", fileUrl);
            return false;
        }

        Media media = minioUtil.get(fileName);
        String result = imageAuthChatClient
                .prompt()
                .user(p -> p.text("请审查").media(media))
                .call()
                .content();

        return parseAuthResult(result, "图片", fileUrl);
    }

    public Boolean imagesAuth(List<String> fileUrls) {
        if (CollUtil.isEmpty(fileUrls)) {
            log.info("文件集合为空");
            return true;
        }

        List<Media> medias = new ArrayList<>();
        for (String fileUrl : fileUrls) {
            String fileName = fileUrl.substring(fileUrl.lastIndexOf("/") + 1);
            if (!fileName.matches(".*\\.(jpg|jpeg|png|gif|bmp|webp|svg|ico)$")) {
                log.info("文件类型错误:\n{}", fileUrl);
                return false;
            }
            Media media = minioUtil.get(fileName);
            medias.add(media);
        }

        String result = imagesAuthChatClient
                .prompt()
                .user(p -> p.text("请审查照片").media(medias.toArray(Media[]::new)))
                .call()
                .content();

        return parseAuthResult(result, "图片集合", String.join("\n", fileUrls));
    }

    public String transPhoto2Text(String fileUrl) {
        if (StrUtil.isEmpty(fileUrl)) {
            return null;
        }

        String fileName = fileUrl.substring(fileUrl.lastIndexOf("/") + 1);
        if (!fileName.matches(".*\\.(jpg|jpeg|png|gif|bmp|webp|svg|ico)$")) {
            log.info("文件类型错误:\n{}", fileUrl);
            return null;
        }

        Media media = minioUtil.get(fileName);
        String result = transPhoto2TextChatClient
                .prompt()
                .user(p -> p.text("请执行").media(media))
                .call()
                .content();

        if (StrUtil.isBlank(result)) {
            return null;
        }

        return result;
    }

    /**
     * 解析审核模型返回：0 为通过，1 为违规；返回为空或无法识别时抛出异常，
     * 由调用方按“审核异常”处理，避免误判为违规或静默通过。
     */
    private Boolean parseAuthResult(String raw, String scene, String target) {
        if (StrUtil.isBlank(raw)) {
            log.warn("{}审核异常: 模型返回为空, target={}", scene, target);
            throw new IllegalStateException(scene + "审核异常: 模型返回为空");
        }

        // 兼容模型输出中的首尾空白、引号、Markdown 标记及句号
        String normalized = raw.trim()
                .replaceAll("^[\\s\"'`*_]+", "")
                .replaceAll("[\\s\"'`*_。.！!]+$", "");

        if ("0".equals(normalized)) {
            log.info("{}审核通过: {}", scene, target);
            return true;
        }
        if ("1".equals(normalized)) {
            log.info("{}审核违规: {}", scene, target);
            return false;
        }

        log.warn("{}审核异常: 模型返回无法识别, target={}, result={}", scene, target, raw);
        throw new IllegalStateException(scene + "审核异常: 模型返回无法识别");
    }
}
