package com.example.erp.bom.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.example.erp.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("product_bom")
public class ProductBom extends BaseEntity {
    private Long finishedItemId;
    private String versionNo;
    private String status;
    private LocalDate effectiveDate;
    private String remark;
    private Integer rowVersion;
    private Long createdBy;
}
