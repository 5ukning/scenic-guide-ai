package com.scenic.guide.modules.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.scenic.guide.modules.knowledge.entity.KbChunk;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 知识库切片检索 Mapper：走 kb_chunk 的 FULLTEXT ngram 索引（M2 问答检索）。
 * 只读查询，不复用 knowledge 模块文件，避免跨模块改动。
 */
@Mapper
public interface KnowledgeSearchMapper extends BaseMapper<KbChunk> {

    /**
     * 按问题全文检索知识切片，只取 READY 文档的切片，按相关度返回 top5。
     * 文档删除时其切片已被物理删除，天然不参与检索。
     */
    @Select("""
            SELECT c.id AS chunkId, d.title AS documentTitle, c.content, c.source
            FROM kb_chunk c
            JOIN kb_document d ON c.document_id = d.id
            WHERE d.status = 'READY'
              AND MATCH(c.content) AGAINST(#{question} IN NATURAL LANGUAGE MODE)
            ORDER BY c.id
            LIMIT 5
            """)
    List<ChunkHit> searchTop5(String question);

    /**
     * 检索命中片段。
     *
     * @param chunkId       切片 ID，对应 kb_chunk.id
     * @param documentTitle 所属文档标题，对应 kb_document.title
     * @param content       切片正文
     * @param source        来源标注
     */
    record ChunkHit(Long chunkId, String documentTitle, String content, String source) {
    }
}
