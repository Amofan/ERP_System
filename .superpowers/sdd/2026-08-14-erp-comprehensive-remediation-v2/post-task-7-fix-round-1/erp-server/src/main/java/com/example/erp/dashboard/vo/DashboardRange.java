package com.example.erp.dashboard.vo;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Arrays;

public enum DashboardRange {
    SIX_MONTHS("6m", 6),
    NINE_MONTHS("9m", 9),
    TWELVE_MONTHS("12m", 12);

    private final String value;
    private final int months;

    DashboardRange(String value, int months) {
        this.value = value;
        this.months = months;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    public int getMonths() {
        return months;
    }

    @JsonCreator
    public static DashboardRange fromValue(String value) {
        return Arrays.stream(values())
            .filter(range -> range.value.equals(value))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("range 只允许 6m、9m 或 12m"));
    }
}
