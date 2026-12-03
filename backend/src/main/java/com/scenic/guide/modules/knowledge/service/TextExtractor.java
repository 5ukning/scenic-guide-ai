package com.scenic.guide.modules.knowledge.service;

import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * 文档正文抽取：txt / md 直接按 UTF-8 文本读取，pdf 走 Tika 解析。
 * 解析失败抛 IllegalStateException，由 DocumentService 落 FAILED 状态。
 */
@Component
public class TextExtractor {

    /**
     * 按文件类型抽取纯文本正文。
     *
     * @param fileType 文件类型（txt / md / pdf）
     * @param fileName 原始文件名，用于错误信息
     * @param in       文件输入流
     * @return 抽取出的正文文本
     */
    public String extract(String fileType, String fileName, InputStream in) {
        try {
            if ("pdf".equalsIgnoreCase(fileType)) {
                return extractPdf(in);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("读取文件失败: " + fileName, e);
        }
    }

    private String extractPdf(InputStream in) {
        try {
            BodyContentHandler handler = new BodyContentHandler(-1);
            AutoDetectParser parser = new AutoDetectParser();
            Metadata metadata = new Metadata();
            parser.parse(in, handler, metadata);
            return handler.toString();
        } catch (Exception e) {
            throw new IllegalStateException("解析 PDF 失败", e);
        }
    }
}
