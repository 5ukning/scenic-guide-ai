package com.scenic.guide.modules.knowledge.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.common.PageResult;
import com.scenic.guide.modules.knowledge.dto.FaqItem;
import com.scenic.guide.modules.knowledge.dto.FaqSaveRequest;
import com.scenic.guide.modules.knowledge.entity.Faq;
import com.scenic.guide.modules.knowledge.mapper.FaqMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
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
