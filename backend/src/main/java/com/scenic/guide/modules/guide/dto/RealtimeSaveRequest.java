package com.scenic.guide.modules.guide.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * 实时状态维护请求，对应 api.yaml RealtimeSaveRequest。
 *
 * <p>status 置 NORMAL 即解除封闭；effectiveTo 为空表示长期有效。</p>
 */
public class RealtimeSaveRequest {

    /** POI / EDGE / TRAIL / ENTRY。 */
    @NotBlank(message = "对象类型不能为空")
    private String targetType;

    @Size(max = 16, message = "对象编号最长 16 位")
    private String targetCode;

    @NotBlank(message = "状态不能为空")
    private String status;

    @NotBlank(message = "标题不能为空")
    @Size(max = 64, message = "标题最长 64 字")
    private String title;

    @Size(max = 255, message = "说明最长 255 字")
    private String detail;

    @NotNull(message = "生效开始时间不能为空")
    private LocalDateTime effectiveFrom;

    private LocalDateTime effectiveTo;

    public String getTargetType() {
        return targetType;
    }

    public void setTargetType(String targetType) {
        this.targetType = targetType;
    }

    public String getTargetCode() {
        return targetCode;
    }

    public void setTargetCode(String targetCode) {
        this.targetCode = targetCode;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public LocalDateTime getEffectiveFrom() {
        return effectiveFrom;
    }

    public void setEffectiveFrom(LocalDateTime effectiveFrom) {
        this.effectiveFrom = effectiveFrom;
    }

    public LocalDateTime getEffectiveTo() {
        return effectiveTo;
    }

    public void setEffectiveTo(LocalDateTime effectiveTo) {
        this.effectiveTo = effectiveTo;
    }
}
