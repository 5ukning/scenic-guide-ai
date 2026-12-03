package com.scenic.guide.modules.stats.dto;

/**
 * 热门问题条目，对应 api.yaml popularQuestions 数组元素。
 */
public class PopularQuestion {

    private String question;

    private long count;

    public PopularQuestion() {
    }

    public PopularQuestion(String question, long count) {
        this.question = question;
        this.count = count;
    }

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public long getCount() {
        return count;
    }

    public void setCount(long count) {
        this.count = count;
    }
}
