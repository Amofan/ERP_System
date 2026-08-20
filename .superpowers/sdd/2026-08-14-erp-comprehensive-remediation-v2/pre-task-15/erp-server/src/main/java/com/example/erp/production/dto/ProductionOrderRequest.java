package com.example.erp.production.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record ProductionOrderRequest(@NotBlank String productName, @NotNull @Min(1) Integer plannedQuantity, @NotNull LocalDate plannedStartDate, @NotNull LocalDate plannedEndDate, String remark) {}
