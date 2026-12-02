package com.scenic.guide.modules.knowledge.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.common.PageResult;
import com.scenic.guide.modules.knowledge.dto.FaqImportResult;
import com.scenic.guide.modules.knowledge.dto.FaqItem;
import com.scenic.guide.modules.knowledge.dto.FaqSaveRequest;
import com.scenic.guide.modules.knowledge.entity.Faq;
import com.scenic.guide.modules.knowledge.mapper.FaqMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * FAQ 业务逻辑：分页查询与增删改。作为 T-S03 样板链路的 Service 层示例。
 */
@Service
public class FaqService {

    private final FaqMapper faqMapper;

    public FaqService(FaqMapper faqMapper) {
        this.faqMapper = faqMapper;
    }

    /** 分页查询，按 id 倒序（最新在前），对齐 api.yaml listFaqs。 */
    public PageResult<FaqItem> list(int current, int size) {
        Page<Faq> page = faqMapper.selectPage(new Page<>(current, size),
                new LambdaQueryWrapper<Faq>().orderByDesc(Faq::getId));
        List<FaqItem> records = page.getRecords().stream().map(this::toItem).toList();
        return PageResult.of(records, page.getTotal(), current, size);
    }

    public FaqItem get(Long id) {
        Faq faq = requireFaq(id);
        return toItem(faq);
    }

    public FaqItem create(FaqSaveRequest request) {
        LocalDateTime now = LocalDateTime.now();
        Faq faq = new Faq();
        faq.setQuestion(request.getQuestion());
        faq.setAnswer(request.getAnswer());
        faq.setEnabled(toEnabled(request.getEnabled()));
        faq.setCreatedAt(now);
        faq.setUpdatedAt(now);
        faqMapper.insert(faq);
        return toItem(faq);
    }

    public FaqItem update(Long id, FaqSaveRequest request) {
        Faq faq = requireFaq(id);
        faq.setQuestion(request.getQuestion());
        faq.setAnswer(request.getAnswer());
        faq.setEnabled(toEnabled(request.getEnabled()));
        faq.setUpdatedAt(LocalDateTime.now());
        faqMapper.updateById(faq);
        return toItem(faq);
    }

    public void delete(Long id) {
        int rows = faqMapper.deleteById(id);
        if (rows == 0) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "FAQ 不存在");
        }
    }

    /**
     * FAQ 批量导入：txt 每行一条「问题<TAB>答案」，跳过空行与 # 注释行；
     * 失败明细格式「第N行: 原因」，对应 api.yaml importFaqs。
     */
    public FaqImportResult importFaqs(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "导入文件不能为空");
        }
        String content;
        try {
            content = new String(file.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "读取导入文件失败");
        }

        int successCount = 0;
        List<String> errors = new ArrayList<>();
        String[] lines = content.replace("\r\n", "\n").split("\n");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].strip();
            int lineNumber = i + 1;
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            int tabIndex = line.indexOf('\t');
            if (tabIndex <= 0 || tabIndex >= line.length() - 1) {
                errors.add("第" + lineNumber + "行: 格式错误，须为「问题<TAB>答案」");
                continue;
            }
            String question = line.substring(0, tabIndex).strip();
            String answer = line.substring(tabIndex + 1).strip();
            if (!StringUtils.hasText(question) || !StringUtils.hasText(answer)) {
                errors.add("第" + lineNumber + "行: 问题或答案为空");
                continue;
            }
            LocalDateTime now = LocalDateTime.now();
            Faq faq = new Faq();
            faq.setQuestion(question);
            faq.setAnswer(answer);
            faq.setEnabled(1);
            faq.setCreatedAt(now);
            faq.setUpdatedAt(now);
            faqMapper.insert(faq);
            successCount++;
        }
        return new FaqImportResult(successCount, errors.size(), errors);
    }

    private Faq requireFaq(Long id) {
        Faq faq = faqMapper.selectById(id);
        if (faq == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "FAQ 不存在");
        }
        return faq;
    }

    /** enabled 缺省视为启用（true），仅显式 false 时停用。 */
    private int toEnabled(Boolean enabled) {
        return Boolean.FALSE.equals(enabled) ? 0 : 1;
    }

    private FaqItem toItem(Faq faq) {
        FaqItem item = new FaqItem();
        item.setId(faq.getId());
        item.setQuestion(faq.getQuestion());
        item.setAnswer(faq.getAnswer());
        item.setEnabled(Integer.valueOf(1).equals(faq.getEnabled()));
        item.setCreatedAt(faq.getCreatedAt());
        item.setUpdatedAt(faq.getUpdatedAt());
        return item;
    }
}
