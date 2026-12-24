package com.dongd.ai.agent.service;

/**
 * <p>
 * AI 多模态能力服务(文生图 / 语音合成 / 语音识别)
 * </p>
 *
 * @author Ascence
 */
public interface AiMediaService {

    /**
     * 文生图:根据文本描述生成图片
     *
     * @param prompt 图片描述
     * @return 图片 URL
     */
    String generateImage(String prompt);

    /**
     * 语音合成(TTS):文本转语音
     *
     * @param text 待合成的文本
     * @return 音频字节
     */
    byte[] synthesizeSpeech(String text);

    /**
     * 语音识别(ASR):语音转文字
     *
     * @param audioBytes 音频字节
     * @return 识别出的文本
     */
    String transcribe(byte[] audioBytes, String filename);
}
