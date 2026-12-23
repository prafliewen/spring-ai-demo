package com.example.agentlab.llm;

import jakarta.validation.constraints.NotBlank;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController("/raw-llm")
public class RawLlmController {

    @Autowired
    private RawLlmClient client;

    @GetMapping("/test")
    public ChatResponse rawLlmTest(@RequestParam(defaultValue = "用一句话解释什么是token") String question) {
        ChatResponse resp = client.chat(
                List.of(ChatMessage.system("你是一个简洁的中文助手"),
                        ChatMessage.user(question)), 0.3, 256);
        log.info("content:" + resp.content());
        log.info("本轮消耗：" + resp.usage());
        return resp;
    }

}
