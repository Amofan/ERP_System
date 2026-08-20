package com.example.erp.bom.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record FurnitureBomRequest(
    @NotNull Long finishedItemId,
    @NotBlank @Size(max = 30) String versionNo,
    LocalDate effectiveDate,
    @Size(max = 500) String remark,
    @Min(0) Integer rowVersion,
    @NotEmpty List<@Valid Item> items
) {
    public record Item(
        @NotNull Long materialItemId,
        @NotNull @DecimalMin("0.0001") BigDecimal quantity,
        @NotNull @DecimalMin("0.0000") @DecimalMax("100.0000") BigDecimal lossRate,
        @NotBlank @Size(max = 20) String unit,
        @NotNull @Min(0) Integer sequenceNo
    ) {}
}
