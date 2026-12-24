package com.dongd.ai.agent.service.impl;

import com.alibaba.cloud.ai.dashscope.audio.transcription.DashScopeAudioTranscriptionModel;
import com.alibaba.cloud.ai.dashscope.audio.tts.DashScopeAudioSpeechModel;
import com.alibaba.cloud.ai.dashscope.image.DashScopeImageModel;
import com.dongd.ai.agent.service.AiMediaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.audio.transcription.AudioTranscriptionPrompt;
import org.springframework.ai.audio.transcription.AudioTranscriptionResponse;
import org.springframework.ai.image.ImagePrompt;
import org.springframework.ai.image.ImageResponse;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

/**
 * <p>
 * AI 多模态能力实现(基于 DashScope 通义万相 / 语音合成 / 语音识别)
 * </p>
 *
 * @author Ascence
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiMediaServiceImpl implements AiMediaService {

    private final DashScopeImageModel imageModel;
    private final DashScopeAudioSpeechModel speechModel;
    private final DashScopeAudioTranscriptionModel transcriptionModel;

    @Override
    public String generateImage(String prompt) {
        if (prompt == null || prompt.isBlank()) {
            throw new IllegalArgumentException("提示词不能为空");
        }
        ImageResponse response = imageModel.call(new ImagePrompt(prompt));
        if (response == null || response.getResult() == null || response.getResult().getOutput() == null) {
            log.warn("文生图返回为空");
            return null;
        }
        String url = response.getResult().getOutput().getUrl();
        log.info("文生图完成,图片URL: {}", url);
        return url;
    }

    @Override
    public byte[] synthesizeSpeech(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("文本不能为空");
        }
        byte[] audio = speechModel.call(text);
        log.info("语音合成完成,音频大小: {} bytes", audio == null ? 0 : audio.length);
        return audio;
    }

    @Override
    public String transcribe(byte[] audioBytes, String filename) {
        if (audioBytes == null || audioBytes.length == 0) {
            return null;
        }
        String safeName = filename == null || filename.isBlank() ? "audio.wav" : filename;
        Resource resource = new ByteArrayResource(audioBytes) {
            @Override
            public String getFilename() {
                return safeName;
            }
        };
        AudioTranscriptionResponse response = transcriptionModel.call(new AudioTranscriptionPrompt(resource));
        String text = response == null || response.getResult() == null ? null : response.getResult().getOutput();
        log.info("语音识别完成: {}", text);
        return text;
    }
}
