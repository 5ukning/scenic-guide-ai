package com.scenic.guide.modules.chat.service.llm;

import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;

/**
 * 云端大模型实现：OpenAI 兼容 /chat/completions 协议，
 * 通过 base-url + model 可适配 DeepSeek / 通义 / Kimi 等主流云端 API。
 *
 * <p>约定：base-url 填到版本路径为止（DeepSeek：https://api.deepseek.com，
 * 智谱：https://open.bigmodel.cn/api/paas/v4），实际请求地址为 {base-url}/chat/completions。
 * api-key 只从环境变量 LLM_CLOUD_API_KEY 注入，禁止写入仓库。</p>
 */
@Component
public class CloudLlmClient implements LlmClient {

    private final RestClient restClient;
    private final LlmProperties properties;

    public CloudLlmClient(RestClient llmRestClient, LlmProperties properties) {
        this.restClient = llmRestClient;
        this.properties = properties;
    }

    @Override
    public String provider() {
        return "cloud";
    }

    @Override
    public String chat(String systemPrompt, String userPrompt) throws LlmCallException {
        List<ChatMessage> messages = new ArrayList<>();
        if (StringUtils.hasText(systemPrompt)) {
            messages.add(new ChatMessage("system", systemPrompt));
        }
        messages.add(new ChatMessage("user", userPrompt));

        LlmProperties.Cloud cloud = properties.getCloud();
        if (!StringUtils.hasText(cloud.getApiKey())) {
            throw new LlmCallException("云端模式未配置 LLM_CLOUD_API_KEY");
        }
        ChatRequest request = new ChatRequest(cloud.getModel(), messages);
        try {
            ChatResponse response = restClient.post()
                    .uri(cloud.getBaseUrl() + "/chat/completions")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + cloud.getApiKey())
                    .body(request)
                    .retrieve()
                    .body(ChatResponse.class);
            if (response == null || response.choices() == null || response.choices().isEmpty()
                    || response.choices().get(0).message() == null
                    || !StringUtils.hasText(response.choices().get(0).message().content())) {
                throw new LlmCallException("云端 API 返回空回答");
            }
            return response.choices().get(0).message().content();
        } catch (LlmCallException e) {
            throw e;
        } catch (Exception e) {
            throw new LlmCallException("调用云端大模型 API 失败", e);
        }
    }

    private record ChatRequest(String model, List<ChatMessage> messages) {
    }

    private record ChatResponse(List<Choice> choices) {
    }

    private record Choice(ChatMessage message) {
    }

    record ChatMessage(String role, String content) {
    }
}
