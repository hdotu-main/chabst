package com.dongd.crm.config;

import com.dongd.common.constant.PromptConstant;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ChatClientConfig {

    @Bean
    public ChatClient textAuthChatClient(OpenAiChatModel model) {
        return ChatClient
                .builder(model)
                .defaultSystem(PromptConstant.TEXT_PROMPT)
                .build();
    }

    @Bean
    public ChatClient imageAuthChatClient(OpenAiChatModel model) {
        return ChatClient
                .builder(model)
                .defaultSystem(PromptConstant.IMAGE_PROMPT)
                .build();
    }

    @Bean
    public ChatClient imagesAuthChatClient(OpenAiChatModel model) {
        return ChatClient
                .builder(model)
                .defaultSystem(PromptConstant.IMAGES_PROMPT)
                .build();
    }

    @Bean
    public ChatClient transPhoto2TextChatClient(OpenAiChatModel model) {
        return ChatClient
                .builder(model)
                .defaultSystem(PromptConstant.TRANS_PROMPT)
                .build();
    }
}
