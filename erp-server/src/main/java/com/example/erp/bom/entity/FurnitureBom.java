package com.example.erp.bom.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.example.erp.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("furniture_bom")
public class FurnitureBom extends BaseEntity {
    private Long finishedItemId;
    private String versionNo;
    private String status;
    private LocalDate effectiveDate;
    private String remark;
    private Integer rowVersion;
    private Long createdBy;
}
