package com.example.erp.common;
import java.time.LocalDateTime; import java.time.format.DateTimeFormatter; import java.util.concurrent.atomic.AtomicInteger;
public final class OrderNumbers {
    private static final AtomicInteger SEQUENCE = new AtomicInteger();
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private OrderNumbers() {}
    public static String next(String prefix) { return prefix + LocalDateTime.now().format(FORMAT) + String.format("%03d", SEQUENCE.updateAndGet(v -> (v + 1) % 1000)); }
}
