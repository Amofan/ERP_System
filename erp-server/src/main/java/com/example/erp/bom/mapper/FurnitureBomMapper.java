package com.example.erp.bom.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.erp.bom.entity.FurnitureBom;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface FurnitureBomMapper extends BaseMapper<FurnitureBom> {
    @Select("SELECT * FROM furniture_bom WHERE id = #{id} FOR UPDATE")
    FurnitureBom selectByIdForUpdate(@Param("id") Long id);
}
