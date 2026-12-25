package com.example.agentlab.chat;

import java.util.List;

/**
 * 模型要产出的结构。字段名就是 JSON 的 key，不需要额外注解。
 * 独立一个文件：它是 public 类型，一个 .java 只能有一个 public 类型。
 * （若加上 jakarta.validation 的 @NotBlank / @Size，还能在 service 层用 @Valid 校验业务约束）
 */
public record Post(String title, String content, List<String> tags) {
}
