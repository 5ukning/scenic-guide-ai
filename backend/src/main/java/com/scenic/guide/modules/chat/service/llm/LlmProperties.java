package com.scenic.guide.modules.chat.service.llm;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 大模型接入配置，对应 application.yml 的 llm 前缀。
 *
 * <p>双模式：provider=local 走 Ollama 本地模型；provider=cloud 走 OpenAI 兼容云端 API
 * （DeepSeek / 通义 / Kimi 等均可通过 base-url + model 适配）。
 * 云端凭据只从环境变量读取，禁止写入代码或配置文件默认值。</p>
 */
@ConfigurationProperties(prefix = "llm")
public class LlmProperties {

    /** 接入模式：local（本地 Ollama）/ cloud（OpenAI 兼容云端 API）。 */
    private String provider = "local";

    /** 调用超时（秒），超时后走降级兜底。 */
    private int timeoutSeconds = 8;

    /** 模型不可用时的兜底回答。 */
    private String fallbackAnswer = "抱歉，当前无法生成回答，请稍后再试或换个问法。";

    private Ollama ollama = new Ollama();

    private Cloud cloud = new Cloud();

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public int getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public void setTimeoutSeconds(int timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }

    public String getFallbackAnswer() {
        return fallbackAnswer;
    }

    public void setFallbackAnswer(String fallbackAnswer) {
        this.fallbackAnswer = fallbackAnswer;
    }

    public Ollama getOllama() {
        return ollama;
    }

    public void setOllama(Ollama ollama) {
        this.ollama = ollama;
    }

    public Cloud getCloud() {
        return cloud;
    }

    public void setCloud(Cloud cloud) {
        this.cloud = cloud;
    }

    /** 本地 Ollama 配置。 */
    public static class Ollama {

        private String baseUrl = "http://localhost:11434";

        private String model = "qwen2.5:3b-instruct";

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getModel() {
            return model;
        }

        public void setModel(String model) {
            this.model = model;
        }
    }

    /** OpenAI 兼容云端 API 配置；凭据只从环境变量注入。 */
    public static class Cloud {

        private String baseUrl = "${LLM_CLOUD_BASE_URL:https://api.deepseek.com}";

        private String apiKey = "${LLM_CLOUD_API_KEY:}";

        private String model = "${LLM_CLOUD_MODEL:deepseek-chat}";

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        public String getModel() {
            return model;
        }

        public void setModel(String model) {
            this.model = model;
        }
    }
}
