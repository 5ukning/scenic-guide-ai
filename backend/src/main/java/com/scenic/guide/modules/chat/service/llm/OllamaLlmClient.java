package com.scenic.guide.modules.chat.service.llm;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;

/**
 * 本地大模型实现：调用 Ollama /api/chat（Ollama 已内置 OpenAI 兼容端点，此处用原生端点）。
 *
 * <p>前置条件：本机安装并启动 Ollama，执行 ollama pull qwen2.5:3b-instruct。</p>
 */
@Component
public class OllamaLlmClient implements LlmClient {

    private final RestClient restClient;
    private final LlmProperties properties;

    public OllamaLlmClient(RestClient llmRestClient, LlmProperties properties) {
        this.restClient = llmRestClient;
        this.properties = properties;
    }

    @Override
    public String provider() {
        return "local";
    }

    @Override
    public String chat(String systemPrompt, String userPrompt) throws LlmCallException {
        List<Message> messages = new ArrayList<>();
        if (StringUtils.hasText(systemPrompt)) {
            messages.add(new Message("system", systemPrompt));
        }
        messages.add(new Message("user", userPrompt));

        LlmProperties.Ollama ollama = properties.getOllama();
        OllamaRequest request = new OllamaRequest(ollama.getModel(), messages, false);
        try {
            OllamaResponse response = restClient.post()
                    .uri(ollama.getBaseUrl() + "/api/chat")
                    .body(request)
                    .retrieve()
                    .body(OllamaResponse.class);
            if (response == null || response.message() == null
                    || !StringUtils.hasText(response.message().content())) {
                throw new LlmCallException("Ollama 返回空回答");
            }
            return response.message().content();
        } catch (LlmCallException e) {
            throw e;
        } catch (Exception e) {
            throw new LlmCallException("调用 Ollama 失败（服务未启动或模型未拉取）", e);
        }
    }

    private record OllamaRequest(String model, List<Message> messages, boolean stream) {
    }

    private record OllamaResponse(Message message) {
    }

    record Message(String role, String content) {
    }
}
