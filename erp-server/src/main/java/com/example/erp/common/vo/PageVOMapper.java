package com.example.erp.common.vo;

import com.example.erp.common.PageResult;

import java.util.function.Function;

public final class PageVOMapper {
    private PageVOMapper() {}

    public static <S, T> PageResult<T> map(PageResult<S> source, Function<S, T> mapper) {
        return PageResult.of(
            source.total(),
            source.records().stream().map(mapper).toList(),
            source.page(),
            source.pageSize()
        );
    }
}
