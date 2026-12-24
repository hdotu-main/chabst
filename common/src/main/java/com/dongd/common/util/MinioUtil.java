package com.dongd.common.util;

import cn.hutool.core.util.StrUtil;
import com.dongd.common.properties.MinioProperties;
import io.minio.*;
import io.minio.messages.DeleteObject;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.content.Media;
import org.springframework.core.io.InputStreamResource;
import org.springframework.stereotype.Component;
import org.springframework.util.MimeType;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Component
@RequiredArgsConstructor
public class MinioUtil {

    private final MinioProperties minioProperties;
    private final MinioClient minioClient;

    // 最大文件大小：10MB（与 Nacos file-size-limit.yml 保持一致）
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;

    // 上传失败重试次数与基础退避时间
    private static final int UPLOAD_MAX_ATTEMPTS = 3;
    private static final long UPLOAD_RETRY_BACKOFF_MS = 200L;

    // 存储桶只初始化/校验一次，避免每次上传都多一次网络往返
    private final AtomicBoolean bucketReady = new AtomicBoolean(false);
    private final Object bucketLock = new Object();

    public String upload(MultipartFile file) {
        if (file == null || file.isEmpty())
            throw new RuntimeException("文件为空");

        String originalFilename = file.getOriginalFilename();
        if (StrUtil.isEmpty(originalFilename))
            throw new RuntimeException("文件名为空");

        // 验证文件大小
        if (file.getSize() > MAX_FILE_SIZE) {
            log.warn("文件大小超过限制: size={}, maxSize={}", file.getSize(), MAX_FILE_SIZE);
            throw new RuntimeException("文件大小不能超过10MB");
        }

        String contentType = StrUtil.blankToDefault(file.getContentType(), "application/octet-stream");
        String headName = UUID.randomUUID().toString().replace("-", "");
        int dotIndex = originalFilename.lastIndexOf('.');
        String tailName = dotIndex >= 0 ? originalFilename.substring(dotIndex).toLowerCase() : ".jpg";
        String fileName = String.format("%s%s", headName, tailName);

        ensureBucket();

        Exception lastException = null;
        for (int attempt = 1; attempt <= UPLOAD_MAX_ATTEMPTS; attempt++) {
            try (InputStream inputStream = file.getInputStream()) {
                minioClient.putObject(
                        PutObjectArgs
                                .builder()
                                .bucket(minioProperties.getBucketName())
                                .stream(inputStream, file.getSize(), -1)
                                .contentType(contentType)
                                .object(fileName)
                                .build()
                );
                return String.format("%s/%s/%s", minioProperties.getExternalUrl(), minioProperties.getBucketName(), fileName);
            } catch (Exception e) {
                lastException = e;
                log.warn("上传文件到 MinIO 失败(第 {}/{} 次): fileName={}, size={}, reason={}",
                        attempt, UPLOAD_MAX_ATTEMPTS, fileName, file.getSize(), e.getMessage());
                if (attempt < UPLOAD_MAX_ATTEMPTS) {
                    try {
                        Thread.sleep(UPLOAD_RETRY_BACKOFF_MS * attempt);
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        }
        log.error("上传文件到 MinIO 失败: fileName={}, size={}", fileName, file.getSize(), lastException);
        throw new RuntimeException("文件上传失败，请稍后重试", lastException);
    }

    /**
     * 确保存储桶存在且可公开读取，结果缓存，后续上传不再重复校验
     */
    private void ensureBucket() {
        if (bucketReady.get()) {
            return;
        }
        synchronized (bucketLock) {
            if (bucketReady.get()) {
                return;
            }
            try {
                if (!minioClient.bucketExists(BucketExistsArgs.builder().bucket(minioProperties.getBucketName()).build())) {
                    minioClient.makeBucket(MakeBucketArgs.builder().bucket(minioProperties.getBucketName()).build());
                    minioClient.setBucketPolicy(
                            SetBucketPolicyArgs
                                    .builder()
                                    .bucket(minioProperties.getBucketName())
                                    .config(minioProperties.getBucketPolicy())
                                    .build()
                    );
                }
                bucketReady.set(true);
            } catch (Exception e) {
                throw new RuntimeException("对象存储初始化失败，请稍后重试", e);
            }
        }
    }

    @SneakyThrows
    public org.springframework.ai.content.Media get(String fileName) {
        String extensionName = "image/" + fileName.substring(fileName.lastIndexOf(".") + 1);
        InputStreamResource resource = new InputStreamResource(minioClient.getObject(
                GetObjectArgs
                        .builder()
                        .bucket(minioProperties.getBucketName())
                        .object(fileName)
                        .build()
        ));

        return new Media(MimeType.valueOf(extensionName), resource) {
        };
    }

    @SneakyThrows
    public List<Media> get(List<String> urls) {
        return urls.stream().map(this::get).toList();
    }

    @SneakyThrows
    public void remove(String fileName) {
        if (!bucketReady.get()
                && !minioClient.bucketExists(BucketExistsArgs.builder().bucket(minioProperties.getBucketName()).build())) {
            return;
        }
        minioClient.removeObject(
                RemoveObjectArgs
                        .builder()
                        .bucket(minioProperties.getBucketName())
                        .object(fileName)
                        .build()
        );
    }

    @SneakyThrows
    public void remove(List<String> fileNames) {
        if (!bucketReady.get()
                && !minioClient.bucketExists(BucketExistsArgs.builder().bucket(minioProperties.getBucketName()).build())) {
            return;
        }
        minioClient.removeObjects(
                RemoveObjectsArgs
                        .builder()
                        .bucket(minioProperties.getBucketName())
                        .objects(fileNames.stream().map(DeleteObject::new).toList())
                        .build()
        );
    }

    public void removeUrl(String url) {
        url = url.substring(url.lastIndexOf("/") + 1);
        remove(url);
    }


    public void removeUrlList(List<String> urlList) {
        urlList = urlList.stream().map(url -> url.substring(url.lastIndexOf("/") + 1)).toList();
        remove(urlList);
    }
}
