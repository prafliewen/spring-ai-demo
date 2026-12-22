package com.example.agentlab.llm;

import java.time.Duration;
import java.util.List;

import jakarta.annotation.PostConstruct;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class RawLlmClient {

    private final RestClient rest;
    private final LlmProperties props;

    public RawLlmClient(RestClient.Builder builder, LlmProperties props) {
        this.props = props;
        // 关键：大模型响应慢，默认超时会让长回答直接失败
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10));   // 连不上，10 秒够了
        factory.setReadTimeout(Duration.ofSeconds(120));     // 等模型吐字，给足 2 分钟
        this.rest = builder
                .baseUrl(props.baseUrl())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + props.apiKey())
                .requestFactory(factory)
                .build();
    }

    public ChatResponse chat(List<ChatMessage> messages, double temperature, int maxTokens) {
        ChatRequest body = ChatRequest.of(props.model(), messages, temperature, maxTokens);
        ChatResponse resp = rest.post()
                .uri("/chat/completions")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(ChatResponse.class);
        if (resp == null) throw new IllegalStateException("模型返回了空响应体");
        return resp;
    }

}
