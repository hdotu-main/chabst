package com.dongd.ai.agent.controller;

import com.dongd.common.util.Result;
import com.dongd.ai.agent.service.AiMediaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * <p>
 * AI 多模态能力接口:文生图 / 语音合成(TTS)/ 语音识别(ASR)
 * </p>
 *
 * @author Ascence
 */
@Slf4j
@RestController
@RequestMapping("/ai-media")
@Tag(name = "AI 多模态")
@RequiredArgsConstructor
public class AiMediaController {

    private final AiMediaService aiMediaService;

    /**
     * 文生图
     */
    @PreAuthorize("hasRole('USER')")
    @PostMapping("/image")
    @Operation(summary = "文生图")
    public Result<String> generateImage(@RequestParam String prompt) {
        if (prompt == null || prompt.isBlank()) {
            return Result.error("提示词不能为空");
        }
        return Result.success(aiMediaService.generateImage(prompt));
    }

    /**
     * 语音合成(TTS)
     */
    @PreAuthorize("hasRole('USER')")
    @PostMapping("/tts")
    @Operation(summary = "文本转语音")
    public ResponseEntity<byte[]> synthesizeSpeech(@RequestParam String text) {
        if (text == null || text.isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        byte[] audio = aiMediaService.synthesizeSpeech(text);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(audio);
    }

    /**
     * 语音识别(ASR)
     */
    @PreAuthorize("hasRole('USER')")
    @PostMapping("/asr")
    @Operation(summary = "语音转文字")
    public Result<String> transcribe(@RequestParam("file") MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            return Result.error("音频文件不能为空");
        }
        if (file.getSize() > 10 * 1024 * 1024) {
            return Result.error("音频文件不能超过10MB");
        }
        return Result.success(aiMediaService.transcribe(file.getBytes(), file.getOriginalFilename()));
    }
}
