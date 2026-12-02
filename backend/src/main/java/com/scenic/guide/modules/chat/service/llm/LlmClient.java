package com.scenic.guide.modules.chat.service.llm;

/**
 * 大模型调用统一入口：屏蔽本地 / 云端差异，供问答服务使用。
 *
 * <p>实现约定：实现类只负责发起调用；网络错误、超时、非 2xx 响应、空回答
 * 一律抛 {@link LlmCallException}，由 {@link LlmGateway} 统一降级兜底。</p>
 */
public interface LlmClient {

    /** 接入模式标识，与 llm.provider 取值一致（local / cloud）。 */
    String provider();

    /**
     * 发起一次对话补全调用。
     *
     * @param systemPrompt 系统提示词（人设/约束），可为 null
     * @param userPrompt   用户侧完整提问（含检索拼装的知识上下文）
     * @return 模型回答正文
     * @throws LlmCallException 调用失败（网络 / 超时 / 响应异常）
     */
    String chat(String systemPrompt, String userPrompt) throws LlmCallException;
}
