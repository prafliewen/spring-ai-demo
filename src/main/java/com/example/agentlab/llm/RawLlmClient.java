package com.example.agentlab.llm;

import java.time.Duration;
import java.util.List;

import jakarta.annotation.PostConstruct;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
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


    // 写在 RawLlmClient 里：把 chat() 包一层，429 时指数退避
    // import org.springframework.web.client.HttpClientErrorException;
    public ChatResponse chatWithRetry(List<ChatMessage> msgs, double temp, int maxTokens) {
        long backoffMs = 1000;
        for (int attempt = 1; ; attempt++) {
            try {
                return chat(msgs, temp, maxTokens);
            } catch (HttpClientErrorException.TooManyRequests e) {
                if (attempt >= 3) throw e;        // 第三次还 429，交给上层降级
                sleepQuietly(backoffMs);
                backoffMs *= 2;                   // 1s → 2s → 放弃
            }
        }
    }

    /**
     * 不吞中断信号：先恢复标记，再让当前循环退出
     */
    private void sleepQuietly(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }

}
