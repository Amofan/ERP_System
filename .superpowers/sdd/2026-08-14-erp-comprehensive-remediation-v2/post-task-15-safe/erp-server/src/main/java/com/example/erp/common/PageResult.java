package com.example.erp.common;

import com.baomidou.mybatisplus.core.metadata.IPage;
import java.util.List;

public record PageResult<T>(long total, List<T> records, long page, long pageSize) {
    public static <T> PageResult<T> of(IPage<T> page) {
        return new PageResult<>(page.getTotal(), page.getRecords(), page.getCurrent(), page.getSize());
    }
    public static <T> PageResult<T> of(long total, List<T> records, long page, long pageSize) {
        return new PageResult<>(total, records, page, pageSize);
    }
}
