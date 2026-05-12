package com.csu.cityuavdtcs.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 智谱AI配置
 * spring-ai-starter-model-zhipuai 自动装配 ZhiPuAiChatModel，
 * 这里只创建 ChatClient 供业务使用。
 */
@Configuration
public class ZhiPuAiConfig {

    @Autowired
    private ChatModel chatModel;

    @Bean("zhiPuChatClient")
    public ChatClient zhiPuChatClient() {
        return ChatClient.create(chatModel);
    }
}
