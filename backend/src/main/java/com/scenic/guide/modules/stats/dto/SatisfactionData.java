package com.scenic.guide.modules.stats.dto;

/**
 * 满意度统计 data，对应 api.yaml SatisfactionResponse.data。
 */
public class SatisfactionData {

    /** 平均满意度，无评价时为 null。 */
    private Double satisfactionAvg;

    private long count;

    public SatisfactionData() {
    }

    public SatisfactionData(Double satisfactionAvg, long count) {
        this.satisfactionAvg = satisfactionAvg;
        this.count = count;
    }

    public Double getSatisfactionAvg() {
        return satisfactionAvg;
    }

    public void setSatisfactionAvg(Double satisfactionAvg) {
        this.satisfactionAvg = satisfactionAvg;
    }

    public long getCount() {
        return count;
    }

    public void setCount(long count) {
        this.count = count;
    }
}
