package com.scenic.guide.modules.chat.service.llm;

/**
 * 大模型调用结果。
 *
 * @param content   模型回答正文；降级时为兜底文案
 * @param provider  实际使用的接入模式标识（local / cloud / fallback）
 * @param success   是否由模型真实生成；false 表示走了降级兜底
 */
public record LlmResult(String content, String provider, boolean success) {
}
