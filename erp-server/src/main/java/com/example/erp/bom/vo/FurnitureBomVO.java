package com.example.erp.bom.vo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record FurnitureBomVO(
    Long id,
    Long finishedItemId,
    String finishedItemName,
    String finishedItemSku,
    String versionNo,
    String status,
    LocalDate effectiveDate,
    String remark,
    Integer rowVersion,
    Integer itemCount,
    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    List<Item> items
) {
    public record Item(
        Long id,
        Long materialItemId,
        String materialName,
        String materialSku,
        BigDecimal quantity,
        BigDecimal lossRate,
        String unit,
        Integer sequenceNo
    ) {}
}
