package com.example.erp.bom.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.erp.bom.entity.ProductBom;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ProductBomMapper extends BaseMapper<ProductBom> {
    @Select("SELECT * FROM product_bom WHERE id = #{id} FOR UPDATE")
    ProductBom selectByIdForUpdate(@Param("id") Long id);
}
