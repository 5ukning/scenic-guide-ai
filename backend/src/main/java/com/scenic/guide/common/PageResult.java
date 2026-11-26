package com.scenic.guide.common;

import java.io.Serializable;
import java.util.List;

/**
 * Unified page body defined by api.yaml: records / total / current / size.
 * current starts from 1.
 */
public class PageResult<T> implements Serializable {

    private List<T> records;
    private long total;
    private int current;
    private int size;

    public PageResult() {
    }

    public PageResult(List<T> records, long total, int current, int size) {
        this.records = records;
        this.total = total;
        this.current = current;
        this.size = size;
    }

    public static <T> PageResult<T> of(List<T> records, long total, int current, int size) {
        return new PageResult<>(records, total, current, size);
    }

    public List<T> getRecords() {
        return records;
    }

    public void setRecords(List<T> records) {
        this.records = records;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public int getCurrent() {
        return current;
    }

    public void setCurrent(int current) {
        this.current = current;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }
}
