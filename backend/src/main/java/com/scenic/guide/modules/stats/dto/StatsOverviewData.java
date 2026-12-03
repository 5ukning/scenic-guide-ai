package com.scenic.guide.modules.stats.dto;

import java.util.List;

/**
 * 运营统计概览 data，对应 api.yaml StatsResponse.data。
 * 统计口径：serviceCount=会话数；popularQuestions=VISITOR 问题分组 Top10；satisfactionAvg=评价均值。
 */
public class StatsOverviewData {

    private long serviceCount;

    private List<PopularQuestion> popularQuestions;

    /** 平均满意度，无评价时为 null。 */
    private Double satisfactionAvg;

    public StatsOverviewData() {
    }

    public StatsOverviewData(long serviceCount, List<PopularQuestion> popularQuestions, Double satisfactionAvg) {
        this.serviceCount = serviceCount;
        this.popularQuestions = popularQuestions;
        this.satisfactionAvg = satisfactionAvg;
    }

    public long getServiceCount() {
        return serviceCount;
    }

    public void setServiceCount(long serviceCount) {
        this.serviceCount = serviceCount;
    }

    public List<PopularQuestion> getPopularQuestions() {
        return popularQuestions;
    }

    public void setPopularQuestions(List<PopularQuestion> popularQuestions) {
        this.popularQuestions = popularQuestions;
    }

    public Double getSatisfactionAvg() {
        return satisfactionAvg;
    }

    public void setSatisfactionAvg(Double satisfactionAvg) {
        this.satisfactionAvg = satisfactionAvg;
    }
}
