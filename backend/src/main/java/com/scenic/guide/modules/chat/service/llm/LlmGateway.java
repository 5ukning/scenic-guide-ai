package com.scenic.guide.modules.chat.service.llm;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 大模型统一网关：按 llm.provider 委派到本地 / 云端实现；
 * 调用失败或超时统一降级兜底，保证问答链路不因模型不可用而中断。
 */
@Service
public class LlmGateway {

    private static final Logger log = LoggerFactory.getLogger(LlmGateway.class);

    private final Map<String, LlmClient> clients;
    private final LlmProperties properties;

    public LlmGateway(List<LlmClient> clientList, LlmProperties properties) {
        this.clients = clientList.stream()
                .collect(Collectors.toMap(LlmClient::provider, Function.identity()));
        this.properties = properties;
    }

    /**
     * 生成一次回答。
     *
     * @param systemPrompt 系统提示词（人设/约束），可为 null
     * @param userPrompt   用户侧完整提问（含检索拼装的知识上下文）
     * @return LlmResult：真实模型回答或降级兜底文案
     */
    public LlmResult generate(String systemPrompt, String userPrompt) {
        String provider = properties.getProvider();
        LlmClient client = clients.get(provider);
        if (client == null) {
            log.warn("未知的 llm.provider 配置: {}，走降级兜底", provider);
            return fallback();
        }
        try {
            String content = client.chat(systemPrompt, userPrompt);
            if (!StringUtils.hasText(content)) {
                return fallback();
            }
            return new LlmResult(content, provider, true);
        } catch (LlmCallException e) {
            log.warn("大模型调用失败（provider={}）：{}", provider, e.getMessage());
            return fallback();
        }
    }

    private LlmResult fallback() {
        return new LlmResult(properties.getFallbackAnswer(), "fallback", false);
    }
}
