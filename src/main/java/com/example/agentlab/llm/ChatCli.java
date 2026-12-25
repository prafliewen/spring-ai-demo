package com.example.agentlab.llm;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * 这是本阶段的验收项目。要点只有三个：历史存在内存里、每轮都全量发、历史太长要裁剪。
 */
@Slf4j
@Component
public class ChatCli implements ApplicationRunner {

    private final RawLlmClient client;
    private final List<ChatMessage> history = new ArrayList<>();
    private static final int MAX_HISTORY_MESSAGES = 20;   // 约 10 轮问答

    public ChatCli(RawLlmClient client) {
        this.client = client;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        // chat();
    }


    private void chat() {
        history.add(ChatMessage.system("你是一个中文助手，回答简洁，不确定就说不确定。"));
        try (Scanner in = new Scanner(System.in, StandardCharsets.UTF_8)) {
            while (true) {
                log.info("\n你 > ");
                if (!in.hasNextLine()) break;
                String input = in.nextLine().trim();
                if (input.isEmpty()) continue;
                if (input.equals("/exit")) break;

                history.add(ChatMessage.user(input));
                trimHistory();

                ChatResponse resp = client.chatWithRetry(history, 0.5, 800);
                String answer = resp.content().isEmpty() ? "（模型没有返回内容）" : resp.content();

                log.info("AI > " + answer);
                // 有些厂商/网关不回 usage，别在这里 NPE
                if (resp.hasUsage()) {
                    log.info("[tokens: in={} out={} total={}]%n",
                            resp.usage().promptTokens(), resp.usage().completionTokens(), resp.usage().totalTokens());
                }

                history.add(ChatMessage.assistant(answer));
            }
        }
    }

    /**
     * 只保留 system + 最近 N 条，防止上下文无限膨胀
     */
    private void trimHistory() {
        if (history.size() <= MAX_HISTORY_MESSAGES + 1) return;
        ChatMessage system = history.get(0);     // 类型是本项目的 ChatMessage，不是 Spring AI 的 Message
        List<ChatMessage> tail = new ArrayList<>(history.subList(history.size() - MAX_HISTORY_MESSAGES, history.size()));
        history.clear();
        history.add(system);
        history.addAll(tail);
    }

}
