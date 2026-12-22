package com.example.agentlab.llm;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 一个文件里放多个「包级私有」DTO（没有 public 修饰符）。
 * Java 的规则是「一个 .java 文件最多一个 public 类型」，包级私有类型不限数量，
 * 所以这样既省文件，也不会和 Spring AI 的 org.springframework.ai.chat.messages.Message 撞名。
 *
 * 三个容易踩的点：
 * ① snake_case：max_tokens / finish_reason / prompt_tokens 必须用 @JsonProperty 显式映射，
 *    否则字段名对不上，反序列化后全是默认值 0 / null；
 * ② 未知字段：厂商常多塞 reasoning_content、system_fingerprint 之类的字段。
 *    Boot 自动配置的 ObjectMapper 已关闭「未知字段报错」，但自己 new ObjectMapper() 时是开启的，
 *    所以逐个类标 @JsonIgnoreProperties(ignoreUnknown = true) 最稳；
 * ③ 可空：choices / usage 在网关异常、流式分片里都可能缺失，读取时必须判空。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
record ChatMessage(String role, String content) {

    static ChatMessage system(String c)    { return new ChatMessage("system", c); }
    static ChatMessage user(String c)      { return new ChatMessage("user", c); }
    static ChatMessage assistant(String c) { return new ChatMessage("assistant", c); }
}

@JsonIgnoreProperties(ignoreUnknown = true)
record ChatRequest(String model,
                   List<ChatMessage> messages,
                   Double temperature,
                   @JsonProperty("max_tokens") Integer maxTokens,
                   Boolean stream) {

    /** 常用组合的快捷构造：非流式、温度与上限显式给 */
    static ChatRequest of(String model, List<ChatMessage> messages,
                          double temperature, int maxTokens) {
        return new ChatRequest(model, messages, temperature, maxTokens, false);
    }
}

@JsonIgnoreProperties(ignoreUnknown = true)
record Choice(ChatMessage message,
              @JsonProperty("finish_reason") String finishReason) {}

@JsonIgnoreProperties(ignoreUnknown = true)
record Usage(@JsonProperty("prompt_tokens") int promptTokens,
             @JsonProperty("completion_tokens") int completionTokens,
             @JsonProperty("total_tokens") int totalTokens) {}

@JsonIgnoreProperties(ignoreUnknown = true)
record ChatResponse(List<Choice> choices, Usage usage) {

    /** 取第一条回复的文本；choices、message、content 任何一层缺失都返回空串，绝不抛 NPE */
    String content() {
        if (choices == null || choices.isEmpty() || choices.get(0).message() == null) {
            return "";
        }
        String c = choices.get(0).message().content();
        return c == null ? "" : c;
    }

    /** 有些网关不回 usage：调用方要能区分「用了 0 token」和「没告诉我」 */
    boolean hasUsage() { return usage != null; }
}
