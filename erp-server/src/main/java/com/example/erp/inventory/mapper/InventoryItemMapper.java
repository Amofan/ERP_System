package com.example.erp.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.erp.inventory.entity.InventoryItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface InventoryItemMapper extends BaseMapper<InventoryItem> {
    @Select("SELECT * FROM inventory_item WHERE id = #{id} FOR UPDATE")
    InventoryItem selectByIdForUpdate(@Param("id") Long id);

    @Update("""
        UPDATE inventory_item
        SET status = CASE
                WHEN available_quantity + #{quantity} <= 0 THEN 'OUT_OF_STOCK'
                WHEN available_quantity + #{quantity} <= warning_threshold THEN 'WARNING'
                ELSE 'NORMAL'
            END,
            quantity = quantity + #{quantity},
            available_quantity = available_quantity + #{quantity},
            updated_at = CURRENT_TIMESTAMP
        WHERE id = #{id}
        """)
    int increaseStock(@Param("id") Long id, @Param("quantity") int quantity);

    @Update("""
        UPDATE inventory_item
        SET status = CASE
                WHEN available_quantity - #{quantity} <= 0 THEN 'OUT_OF_STOCK'
                WHEN available_quantity - #{quantity} <= warning_threshold THEN 'WARNING'
                ELSE 'NORMAL'
            END,
            quantity = quantity - #{quantity},
            available_quantity = available_quantity - #{quantity},
            updated_at = CURRENT_TIMESTAMP
        WHERE id = #{id} AND available_quantity >= #{quantity} AND quantity >= #{quantity}
        """)
    int decreaseStockIfAvailable(@Param("id") Long id, @Param("quantity") int quantity);
}
