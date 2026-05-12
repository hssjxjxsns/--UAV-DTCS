package com.csu.cityuavdtcs.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.SystemPromptTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * DeepSeek AI 服务
 * 使用 Spring AI 调用智谱AI大模型（通过starter自动配置）
 */
@Service
public class AiService {

    @Autowired
    private ChatModel chatModel;

    /**
     * 简单对话
     * @param message 用户消息
     * @return AI回复
     */
    public String chat(String message) {
        return chatModel.call(new Prompt(message))
                .getResult().getOutput().getText();
    }

    /**
     * 带系统提示的对话
     * @param systemPrompt 系统提示
     * @param userMessage 用户消息
     * @return AI回复
     */
    public String chatWithSystemPrompt(String systemPrompt, String userMessage) {
        SystemPromptTemplate systemPromptTemplate = new SystemPromptTemplate(systemPrompt);
        Prompt prompt = new Prompt(systemPromptTemplate.createMessage());
        return ChatClient.create(chatModel)
                .prompt()
                .system(systemPrompt)
                .user(userMessage)
                .call()
                .content();
    }
}
