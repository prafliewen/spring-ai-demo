package com.example.agentlab.config;


import org.springframework.ai.chat.client.AdvisorParams;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ChatClientConfig {


    /**
     * 文案助手：低温、强格式约束。Bean 名即注入名，后面用 @Qualifier("copywriterClient")
     */
    @Bean
    ChatClient copywriterClient(ChatClient.Builder builder) {
        return builder.defaultSystem("""
                        你是一名小红书美妆领域的内容运营。
                        只输出 JSON，不要解释，不要 Markdown 代码块。
                        信息不足时把 title 置为「信息不足」，禁止编造功效。
                        """)
                .defaultOptions(ChatOptions.builder()
                        .temperature(0.3)
                        .maxTokens(1200))
                // AdvisorParams.ENABLE_NATIVE_STRUCTURED_OUTPUT 本身就是一个 Consumer<AdvisorSpec>，
                // 直接传给 defaultAdvisors，不要再包 a -> a.param(key, value)——它不是一个 key
                .defaultAdvisors(AdvisorParams.ENABLE_NATIVE_STRUCTURED_OUTPUT)
                .build();
    }

}
