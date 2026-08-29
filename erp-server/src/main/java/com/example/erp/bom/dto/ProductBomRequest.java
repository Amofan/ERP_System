package com.example.erp.bom.dto;

import com.example.erp.common.json.NonNegativeIntegerDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ProductBomRequest(
    @NotNull Long finishedItemId,
    @NotBlank @Size(max = 30) String versionNo,
    LocalDate effectiveDate,
    @Size(max = 500) String remark,
    @Min(0) Integer rowVersion,
    @NotEmpty List<@Valid Item> items
) {
    public record Item(
        @NotNull Long materialItemId,
        @NotNull @DecimalMin(value = "0.0001", message = "BOM 用量必须大于 0") @Digits(integer = 14, fraction = 4, message = "BOM 用量最多保留 4 位小数") BigDecimal quantity,
        @NotNull @DecimalMin(value = "0.0000", message = "损耗率必须在 0 到 100 之间") @DecimalMax(value = "100.0000", message = "损耗率必须在 0 到 100 之间") @Digits(integer = 4, fraction = 4, message = "损耗率最多保留 4 位小数") BigDecimal lossRate,
        @NotBlank @Size(max = 20) String unit,
        @NotNull(message = "BOM 明细排序号必须为非负整数") @Min(value = 0, message = "BOM 明细排序号必须为非负整数")
        @JsonDeserialize(using = NonNegativeIntegerDeserializer.class) Integer sequenceNo
    ) {}
}
