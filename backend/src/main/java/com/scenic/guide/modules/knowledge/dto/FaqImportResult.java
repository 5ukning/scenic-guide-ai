package com.scenic.guide.modules.knowledge.dto;

import java.util.List;

/**
 * FAQ 批量导入结果，对应 api.yaml FaqImportResponse.data。
 */
public class FaqImportResult {

    private int successCount;

    private int failCount;

    /** 失败明细，格式「第N行: 原因」。 */
    private List<String> errors;

    public FaqImportResult() {
    }

    public FaqImportResult(int successCount, int failCount, List<String> errors) {
        this.successCount = successCount;
        this.failCount = failCount;
        this.errors = errors;
    }

    public int getSuccessCount() {
        return successCount;
    }

    public void setSuccessCount(int successCount) {
        this.successCount = successCount;
    }

    public int getFailCount() {
        return failCount;
    }

    public void setFailCount(int failCount) {
        this.failCount = failCount;
    }

    public List<String> getErrors() {
        return errors;
    }

    public void setErrors(List<String> errors) {
        this.errors = errors;
    }
}
