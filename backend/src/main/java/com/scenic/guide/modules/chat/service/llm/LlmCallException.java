package com.scenic.guide.modules.chat.service.llm;

/**
 * 大模型调用失败（网络错误 / 超时 / 响应异常），由 LlmGateway 捕获后降级兜底。
 */
public class LlmCallException extends RuntimeException {

    public LlmCallException(String message) {
        super(message);
    }

    public LlmCallException(String message, Throwable cause) {
        super(message, cause);
    }
}
