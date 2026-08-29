package com.example.erp.bom.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.erp.bom.dto.ProductBomRequest;
import com.example.erp.bom.entity.ProductBom;
import com.example.erp.bom.entity.ProductBomItem;
import com.example.erp.bom.mapper.ProductBomItemMapper;
import com.example.erp.bom.mapper.ProductBomMapper;
import com.example.erp.bom.service.ProductBomService;
import com.example.erp.bom.vo.ProductBomVO;
import com.example.erp.common.BusinessException;
import com.example.erp.common.CurrentUser;
import com.example.erp.common.PageQuery;
import com.example.erp.common.PageResult;
import com.example.erp.inventory.entity.InventoryItem;
import com.example.erp.inventory.mapper.InventoryItemMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductBomServiceImpl implements ProductBomService {
    private final ProductBomMapper bomMapper;
    private final ProductBomItemMapper itemMapper;
    private final InventoryItemMapper inventoryItemMapper;

    @Override
    public PageResult<ProductBomVO> list(PageQuery query) {
        var wrapper = Wrappers.<ProductBom>lambdaQuery()
            .eq(query.getFinishedItemId() != null, ProductBom::getFinishedItemId, query.getFinishedItemId())
            .eq(has(query.getStatus()), ProductBom::getStatus, query.getStatus())
            .ge(query.getStartDate() != null, ProductBom::getEffectiveDate, query.getStartDate())
            .le(query.getEndDate() != null, ProductBom::getEffectiveDate, query.getEndDate())
            .orderByDesc(ProductBom::getFinishedItemId)
            .orderByDesc(ProductBom::getVersionNo);
        Page<ProductBom> page = bomMapper.selectPage(new Page<>(query.getPage(), query.getPageSize()), wrapper);
        return PageResult.of(page.getTotal(), assemble(page.getRecords()), page.getCurrent(), page.getSize());
    }

    @Override
    public ProductBomVO get(Long id) {
        return assemble(List.of(required(id))).get(0);
    }

    @Override
    @Transactional
    public ProductBomVO create(ProductBomRequest request) {
        validate(request, null, false);
        ProductBom bom = new ProductBom();
        apply(bom, request);
        bom.setStatus("DRAFT");
        bom.setRowVersion(0);
        bom.setCreatedBy(CurrentUser.id());
        bomMapper.insert(bom);
        saveItems(bom.getId(), request.items());
        return get(bom.getId());
    }

    @Override
    @Transactional
    public ProductBomVO update(Long id, ProductBomRequest request) {
        ProductBom existing = required(id);
        if (!"DRAFT".equals(existing.getStatus())) throw new BusinessException("仅草稿 BOM 可编辑");
        validate(request, id, true);
        int changed = bomMapper.update(null, Wrappers.<ProductBom>lambdaUpdate()
            .eq(ProductBom::getId, id)
            .eq(ProductBom::getStatus, "DRAFT")
            .eq(ProductBom::getRowVersion, request.rowVersion())
            .set(ProductBom::getFinishedItemId, request.finishedItemId())
            .set(ProductBom::getVersionNo, request.versionNo().trim())
            .set(ProductBom::getEffectiveDate, request.effectiveDate())
            .set(ProductBom::getRemark, clean(request.remark()))
            .set(ProductBom::getRowVersion, request.rowVersion() + 1)
            .set(ProductBom::getUpdatedAt, LocalDateTime.now()));
        if (changed != 1) throw new BusinessException(409, "BOM 已被其他用户修改，请刷新后重试");
        itemMapper.delete(Wrappers.<ProductBomItem>lambdaQuery().eq(ProductBomItem::getBomId, id));
        saveItems(id, request.items());
        return get(id);
    }

    @Override
    @Transactional
    public ProductBomVO activate(Long id) {
        ProductBom target = bomMapper.selectByIdForUpdate(id);
        if (target == null) throw new BusinessException("BOM 不存在");
        if (!"DRAFT".equals(target.getStatus())) throw new BusinessException("仅草稿 BOM 可启用");
        if (inventoryItemMapper.selectByIdForUpdate(target.getFinishedItemId()) == null) {
            throw new BusinessException("BOM 成品不存在");
        }
        long itemCount = itemMapper.selectCount(Wrappers.<ProductBomItem>lambdaQuery().eq(ProductBomItem::getBomId, id));
        if (itemCount == 0) throw new BusinessException("BOM 至少需要一条物料明细");
        bomMapper.update(null, Wrappers.<ProductBom>lambdaUpdate()
            .eq(ProductBom::getFinishedItemId, target.getFinishedItemId())
            .eq(ProductBom::getStatus, "ACTIVE")
            .ne(ProductBom::getId, id)
            .set(ProductBom::getStatus, "ARCHIVED")
            .setSql("row_version = row_version + 1")
            .set(ProductBom::getUpdatedAt, LocalDateTime.now()));
        int changed = bomMapper.update(null, Wrappers.<ProductBom>lambdaUpdate()
            .eq(ProductBom::getId, id)
            .eq(ProductBom::getStatus, "DRAFT")
            .eq(ProductBom::getRowVersion, target.getRowVersion())
            .set(ProductBom::getStatus, "ACTIVE")
            .set(ProductBom::getRowVersion, target.getRowVersion() + 1)
            .set(ProductBom::getUpdatedAt, LocalDateTime.now()));
        if (changed != 1) throw new BusinessException(409, "BOM 已被其他用户修改，请刷新后重试");
        return get(id);
    }

    @Override
    @Transactional
    public ProductBomVO archive(Long id) {
        ProductBom target = required(id);
        if (!"ACTIVE".equals(target.getStatus())) throw new BusinessException("仅启用中的 BOM 可归档");
        int changed = bomMapper.update(null, Wrappers.<ProductBom>lambdaUpdate()
            .eq(ProductBom::getId, id)
            .eq(ProductBom::getStatus, "ACTIVE")
            .eq(ProductBom::getRowVersion, target.getRowVersion())
            .set(ProductBom::getStatus, "ARCHIVED")
            .set(ProductBom::getRowVersion, target.getRowVersion() + 1)
            .set(ProductBom::getUpdatedAt, LocalDateTime.now()));
        if (changed != 1) throw new BusinessException(409, "BOM 已被其他用户修改，请刷新后重试");
        return get(id);
    }

    @Override
    public ProductBomVO activeForProduct(Long finishedItemId) {
        ProductBom bom = bomMapper.selectOne(Wrappers.<ProductBom>lambdaQuery()
            .eq(ProductBom::getFinishedItemId, finishedItemId)
            .eq(ProductBom::getStatus, "ACTIVE"));
        if (bom == null) throw new BusinessException("有效 BOM 不存在");
        return assemble(List.of(bom)).get(0);
    }

    private void validate(ProductBomRequest request, Long id, boolean updating) {
        if (updating && request.rowVersion() == null) throw new BusinessException("rowVersion 不能为空");
        InventoryItem finished = inventoryItemMapper.selectById(request.finishedItemId());
        if (finished == null || !"FINISHED_GOOD".equals(finished.getItemType()) || "DISABLED".equals(finished.getStatus())) {
            throw new BusinessException("BOM 成品必须是启用的成品");
        }
        long duplicateVersion = bomMapper.selectCount(Wrappers.<ProductBom>lambdaQuery()
            .eq(ProductBom::getFinishedItemId, request.finishedItemId())
            .eq(ProductBom::getVersionNo, request.versionNo().trim())
            .ne(id != null, ProductBom::getId, id));
        if (duplicateVersion > 0) throw new BusinessException("该成品的 BOM 版本号已存在");

        Set<Long> materialIds = new LinkedHashSet<>();
        for (ProductBomRequest.Item line : request.items()) {
            validateLineNumbers(line);
            if (!materialIds.add(line.materialItemId())) throw new BusinessException("BOM 物料不能重复");
            if (line.materialItemId().equals(request.finishedItemId())) throw new BusinessException("BOM 不能引用成品自身");
        }
        List<InventoryItem> materials = inventoryItemMapper.selectByIds(materialIds);
        if (materials.size() != materialIds.size()) throw new BusinessException("BOM 物料不存在");
        if (materials.stream().anyMatch(item -> "FINISHED_GOOD".equals(item.getItemType()) || "DISABLED".equals(item.getStatus()))) {
            throw new BusinessException("BOM 明细只能选择启用的生产物料");
        }
    }

    private void validateLineNumbers(ProductBomRequest.Item line) {
        if (line.quantity() == null || line.quantity().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("BOM 用量必须大于 0");
        }
        if (line.quantity().scale() > 4) throw new BusinessException("BOM 用量最多保留 4 位小数");
        if (line.lossRate() == null || line.lossRate().compareTo(BigDecimal.ZERO) < 0
            || line.lossRate().compareTo(new BigDecimal("100")) > 0) {
            throw new BusinessException("损耗率必须在 0 到 100 之间");
        }
        if (line.lossRate().scale() > 4) throw new BusinessException("损耗率最多保留 4 位小数");
        if (line.sequenceNo() == null || line.sequenceNo() < 0) {
            throw new BusinessException("BOM 明细排序号必须为非负整数");
        }
    }

    private void apply(ProductBom bom, ProductBomRequest request) {
        bom.setFinishedItemId(request.finishedItemId());
        bom.setVersionNo(request.versionNo().trim());
        bom.setEffectiveDate(request.effectiveDate());
        bom.setRemark(clean(request.remark()));
    }

    private void saveItems(Long bomId, List<ProductBomRequest.Item> inputs) {
        for (ProductBomRequest.Item input : inputs) {
            ProductBomItem item = new ProductBomItem();
            item.setBomId(bomId);
            item.setMaterialItemId(input.materialItemId());
            item.setQuantity(input.quantity());
            item.setLossRate(input.lossRate());
            item.setUnit(input.unit().trim());
            item.setSequenceNo(input.sequenceNo());
            itemMapper.insert(item);
        }
    }

    private List<ProductBomVO> assemble(List<ProductBom> boms) {
        if (boms.isEmpty()) return List.of();
        Set<Long> bomIds = boms.stream().map(ProductBom::getId).collect(Collectors.toSet());
        List<ProductBomItem> lines = itemMapper.selectList(Wrappers.<ProductBomItem>lambdaQuery()
            .in(ProductBomItem::getBomId, bomIds)
            .orderByAsc(ProductBomItem::getSequenceNo)
            .orderByAsc(ProductBomItem::getId));
        Set<Long> catalogIds = new LinkedHashSet<>();
        boms.forEach(bom -> catalogIds.add(bom.getFinishedItemId()));
        lines.forEach(line -> catalogIds.add(line.getMaterialItemId()));
        Map<Long, InventoryItem> catalog = inventoryItemMapper.selectByIds(catalogIds).stream()
            .collect(Collectors.toMap(InventoryItem::getId, Function.identity()));
        Map<Long, List<ProductBomItem>> linesByBom = lines.stream()
            .collect(Collectors.groupingBy(ProductBomItem::getBomId));
        List<ProductBomVO> result = new ArrayList<>(boms.size());
        for (ProductBom bom : boms) {
            InventoryItem finished = catalog.get(bom.getFinishedItemId());
            List<ProductBomVO.Item> items = linesByBom.getOrDefault(bom.getId(), Collections.emptyList()).stream()
                .map(line -> {
                    InventoryItem material = catalog.get(line.getMaterialItemId());
                    return new ProductBomVO.Item(line.getId(), line.getMaterialItemId(),
                        material == null ? null : material.getProductName(), material == null ? null : material.getSku(),
                        line.getQuantity(), line.getLossRate(), line.getUnit(), line.getSequenceNo());
                }).toList();
            result.add(new ProductBomVO(bom.getId(), bom.getFinishedItemId(),
                finished == null ? null : finished.getProductName(), finished == null ? null : finished.getSku(),
                bom.getVersionNo(), bom.getStatus(), bom.getEffectiveDate(), bom.getRemark(), bom.getRowVersion(),
                items.size(), bom.getCreatedAt(), bom.getUpdatedAt(), items));
        }
        return result;
    }

    private ProductBom required(Long id) {
        ProductBom bom = bomMapper.selectById(id);
        if (bom == null) throw new BusinessException("BOM 不存在");
        return bom;
    }

    private boolean has(String value) { return value != null && !value.isBlank(); }
    private String clean(String value) { return has(value) ? value.trim() : null; }
}
