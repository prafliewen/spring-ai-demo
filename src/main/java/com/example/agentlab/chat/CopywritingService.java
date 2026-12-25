package com.example.agentlab.chat;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class CopywritingService {

    private final ChatClient client;
    /**
     * 用 Boot 自动配置的那个 ObjectMapper：它默认忽略未知字段，和手 new 的行为不同
     */
    private final ObjectMapper objectMapper;

    public CopywritingService(@Qualifier("copywriterClient") ChatClient client
            , ObjectMapper objectMapper) {
        this.client = client;
        this.objectMapper = objectMapper;
    }


    public void text() {
        String content = client.prompt().user("给我三个咖啡文案标题").call().content();
        System.out.println(content);
    }

    /**
     * 提示词里给出结构 + entity() 自动转 record；解析失败抛异常，交给调用方或下面的兜底方法
     */
    public Post generate(String product, String audience) {
        return client.prompt()
                .user(u -> u.text("""
                                产品：{product}
                                目标人群：{audience}
                                请按以下 JSON 结构输出：{"title":"", "content":"", "tags":["",""]}
                                """)
                        .param("product", product)
                        .param("audience", audience))
                .call()
                .entity(Post.class);
    }


    /**
     * 追加到 CopywritingService：请求侧让厂商按 schema 约束解码，响应侧再校验一次。
     * 支持原生结构化输出的厂商：OpenAI、Anthropic、Gemini、Mistral、部分 Ollama 模型；
     * 不支持的厂商会静默退回「提示词里塞 schema」的老路，行为仍正确，只是约束更弱。
     * 两个开关可以单用：只要请求侧约束就 useProviderStructuredOutput()，
     * 只要响应侧兜底就 validateSchema()（不合规会自动带上错误信息重试）。
     */
    public Post generateStrict(String product, String audience) {
        return client.prompt()
                .user("产品：" + product + "，人群：" + audience)
                .call()
                .entity(Post.class, spec -> spec
                        .useProviderStructuredOutput()   // 请求侧：schema 作为 API 字段下发
                        .validateSchema());              // 响应侧：返回后按 schema 校验
    }

    /**
     * 追加到 CopywritingService：完全自己控的重试。
     * 适用场景：厂商不支持结构化输出，或网关把 JSON 包在 Markdown 围栏里。
     * 依赖类里的 client、objectMapper、log 三个成员，直接贴进同一个类即可编译。
     */
    public Post generateWithFallback(String product, String audience) {
        String prompt = "产品：" + product + "，人群：" + audience
                + "。只输出 JSON：{\"title\":\"\",\"content\":\"\",\"tags\":[]}";

        String raw = null;
        for (int attempt = 1; attempt <= 2; attempt++) {
            String ask = (raw == null)
                    ? prompt
                    : prompt + "\n\n你上一次的输出无法被解析：\n" + raw
                    + "\n请只输出合法 JSON，不要任何其他字符。";
            raw = client.prompt().user(ask).call().content();
            try {
                return objectMapper.readValue(stripFence(raw), Post.class);
            } catch (JsonProcessingException e) {      // 只接解析失败，别把网络异常也一起吞了
                log.warn("第 {} 次解析失败，原文={}", attempt, raw);
            }
        }
        throw new IllegalStateException("模型两次未返回合法 JSON，最后一次原文：" + raw);
    }

    /** 去掉模型可能加的 ```json 围栏和首尾空白；null 视为空串，避免 NPE */
    private String stripFence(String s) {
        if (s == null) return "";
        return s.replaceAll("(?s)^\\s*```(?:json)?\\s*", "")
                .replaceAll("\\s*```\\s*$", "")
                .trim();
    }


}
