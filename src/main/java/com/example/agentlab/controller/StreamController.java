package com.example.agentlab.controller;


import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.time.Duration;

@RestController
@RequestMapping("/api/chat")
public class StreamController {

    private final ChatClient client;

    public StreamController(@Qualifier("copywriterClient") ChatClient client) {
        this.client = client;
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> stream(@RequestParam String q) {
        return client.prompt()
                .user(q)
                .stream()
                .content()
                .timeout(Duration.ofSeconds(120))
                .onErrorResume(e -> Flux.just("\n[生成中断：" + e.getMessage() + "]"));
    }

}
