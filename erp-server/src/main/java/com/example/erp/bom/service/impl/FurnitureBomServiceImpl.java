package com.example.erp.bom.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.erp.bom.dto.FurnitureBomRequest;
import com.example.erp.bom.entity.FurnitureBom;
import com.example.erp.bom.entity.FurnitureBomItem;
import com.example.erp.bom.mapper.FurnitureBomItemMapper;
import com.example.erp.bom.mapper.FurnitureBomMapper;
import com.example.erp.bom.service.FurnitureBomService;
import com.example.erp.bom.vo.FurnitureBomVO;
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
public class FurnitureBomServiceImpl implements FurnitureBomService {
    private final FurnitureBomMapper bomMapper;
    private final FurnitureBomItemMapper itemMapper;
    private final InventoryItemMapper inventoryItemMapper;

    @Override
    public PageResult<FurnitureBomVO> list(PageQuery query) {
        var wrapper = Wrappers.<FurnitureBom>lambdaQuery()
            .eq(query.getFinishedItemId() != null, FurnitureBom::getFinishedItemId, query.getFinishedItemId())
            .eq(has(query.getStatus()), FurnitureBom::getStatus, query.getStatus())
            .ge(query.getStartDate() != null, FurnitureBom::getEffectiveDate, query.getStartDate())
            .le(query.getEndDate() != null, FurnitureBom::getEffectiveDate, query.getEndDate())
            .orderByAsc(FurnitureBom::getFinishedItemId)
            .orderByDesc(FurnitureBom::getVersionNo);
        Page<FurnitureBom> page = bomMapper.selectPage(new Page<>(query.getPage(), query.getPageSize()), wrapper);
        return PageResult.of(page.getTotal(), assemble(page.getRecords()), page.getCurrent(), page.getSize());
    }

    @Override
    public FurnitureBomVO get(Long id) {
        return assemble(List.of(required(id))).get(0);
    }

    @Override
    @Transactional
    public FurnitureBomVO create(FurnitureBomRequest request) {
        validate(request, null, false);
        FurnitureBom bom = new FurnitureBom();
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
    public FurnitureBomVO update(Long id, FurnitureBomRequest request) {
        FurnitureBom existing = required(id);
        if (!"DRAFT".equals(existing.getStatus())) throw new BusinessException("仅草稿 BOM 可编辑");
        validate(request, id, true);
        int changed = bomMapper.update(null, Wrappers.<FurnitureBom>lambdaUpdate()
            .eq(FurnitureBom::getId, id)
            .eq(FurnitureBom::getStatus, "DRAFT")
            .eq(FurnitureBom::getRowVersion, request.rowVersion())
            .set(FurnitureBom::getFinishedItemId, request.finishedItemId())
            .set(FurnitureBom::getVersionNo, request.versionNo().trim())
            .set(FurnitureBom::getEffectiveDate, request.effectiveDate())
            .set(FurnitureBom::getRemark, clean(request.remark()))
            .set(FurnitureBom::getRowVersion, request.rowVersion() + 1)
            .set(FurnitureBom::getUpdatedAt, LocalDateTime.now()));
        if (changed != 1) throw new BusinessException(409, "BOM 已被其他用户修改，请刷新后重试");
        itemMapper.delete(Wrappers.<FurnitureBomItem>lambdaQuery().eq(FurnitureBomItem::getBomId, id));
        saveItems(id, request.items());
        return get(id);
    }

    @Override
    @Transactional
    public FurnitureBomVO activate(Long id) {
        FurnitureBom target = bomMapper.selectByIdForUpdate(id);
        if (target == null) throw new BusinessException("BOM 不存在");
        if (!"DRAFT".equals(target.getStatus())) throw new BusinessException("仅草稿 BOM 可启用");
        if (inventoryItemMapper.selectByIdForUpdate(target.getFinishedItemId()) == null) {
            throw new BusinessException("BOM 成品不存在");
        }
        long itemCount = itemMapper.selectCount(Wrappers.<FurnitureBomItem>lambdaQuery().eq(FurnitureBomItem::getBomId, id));
        if (itemCount == 0) throw new BusinessException("BOM 至少需要一条物料明细");
        bomMapper.update(null, Wrappers.<FurnitureBom>lambdaUpdate()
            .eq(FurnitureBom::getFinishedItemId, target.getFinishedItemId())
            .eq(FurnitureBom::getStatus, "ACTIVE")
            .ne(FurnitureBom::getId, id)
            .set(FurnitureBom::getStatus, "ARCHIVED")
            .setSql("row_version = row_version + 1")
            .set(FurnitureBom::getUpdatedAt, LocalDateTime.now()));
        int changed = bomMapper.update(null, Wrappers.<FurnitureBom>lambdaUpdate()
            .eq(FurnitureBom::getId, id)
            .eq(FurnitureBom::getStatus, "DRAFT")
            .eq(FurnitureBom::getRowVersion, target.getRowVersion())
            .set(FurnitureBom::getStatus, "ACTIVE")
            .set(FurnitureBom::getRowVersion, target.getRowVersion() + 1)
            .set(FurnitureBom::getUpdatedAt, LocalDateTime.now()));
        if (changed != 1) throw new BusinessException(409, "BOM 已被其他用户修改，请刷新后重试");
        return get(id);
    }

    @Override
    @Transactional
    public FurnitureBomVO archive(Long id) {
        FurnitureBom target = required(id);
        if (!"ACTIVE".equals(target.getStatus())) throw new BusinessException("仅启用中的 BOM 可归档");
        int changed = bomMapper.update(null, Wrappers.<FurnitureBom>lambdaUpdate()
            .eq(FurnitureBom::getId, id)
            .eq(FurnitureBom::getStatus, "ACTIVE")
            .eq(FurnitureBom::getRowVersion, target.getRowVersion())
            .set(FurnitureBom::getStatus, "ARCHIVED")
            .set(FurnitureBom::getRowVersion, target.getRowVersion() + 1)
            .set(FurnitureBom::getUpdatedAt, LocalDateTime.now()));
        if (changed != 1) throw new BusinessException(409, "BOM 已被其他用户修改，请刷新后重试");
        return get(id);
    }

    @Override
    public FurnitureBomVO activeForProduct(Long finishedItemId) {
        FurnitureBom bom = bomMapper.selectOne(Wrappers.<FurnitureBom>lambdaQuery()
            .eq(FurnitureBom::getFinishedItemId, finishedItemId)
            .eq(FurnitureBom::getStatus, "ACTIVE"));
        if (bom == null) throw new BusinessException("有效 BOM 不存在");
        return assemble(List.of(bom)).get(0);
    }

    private void validate(FurnitureBomRequest request, Long id, boolean updating) {
        if (updating && request.rowVersion() == null) throw new BusinessException("rowVersion 不能为空");
        InventoryItem finished = inventoryItemMapper.selectById(request.finishedItemId());
        if (finished == null || !"FINISHED_GOOD".equals(finished.getItemType())) {
            throw new BusinessException("BOM 成品必须是成品家具");
        }
        long duplicateVersion = bomMapper.selectCount(Wrappers.<FurnitureBom>lambdaQuery()
            .eq(FurnitureBom::getFinishedItemId, request.finishedItemId())
            .eq(FurnitureBom::getVersionNo, request.versionNo().trim())
            .ne(id != null, FurnitureBom::getId, id));
        if (duplicateVersion > 0) throw new BusinessException("该成品的 BOM 版本号已存在");

        Set<Long> materialIds = new LinkedHashSet<>();
        for (FurnitureBomRequest.Item line : request.items()) {
            if (!materialIds.add(line.materialItemId())) throw new BusinessException("BOM 物料不能重复");
            if (line.materialItemId().equals(request.finishedItemId())) throw new BusinessException("BOM 不能引用成品自身");
            if (line.quantity().compareTo(BigDecimal.ZERO) <= 0) throw new BusinessException("BOM 用量必须大于 0");
            if (line.lossRate().compareTo(BigDecimal.ZERO) < 0 || line.lossRate().compareTo(new BigDecimal("100")) > 0) {
                throw new BusinessException("损耗率必须在 0 到 100 之间");
            }
        }
        List<InventoryItem> materials = inventoryItemMapper.selectByIds(materialIds);
        if (materials.size() != materialIds.size()) throw new BusinessException("BOM 物料不存在");
        if (materials.stream().anyMatch(item -> "FINISHED_GOOD".equals(item.getItemType()) || "DISABLED".equals(item.getStatus()))) {
            throw new BusinessException("BOM 明细只能选择启用的生产物料");
        }
    }

    private void apply(FurnitureBom bom, FurnitureBomRequest request) {
        bom.setFinishedItemId(request.finishedItemId());
        bom.setVersionNo(request.versionNo().trim());
        bom.setEffectiveDate(request.effectiveDate());
        bom.setRemark(clean(request.remark()));
    }

    private void saveItems(Long bomId, List<FurnitureBomRequest.Item> inputs) {
        for (FurnitureBomRequest.Item input : inputs) {
            FurnitureBomItem item = new FurnitureBomItem();
            item.setBomId(bomId);
            item.setMaterialItemId(input.materialItemId());
            item.setQuantity(input.quantity());
            item.setLossRate(input.lossRate());
            item.setUnit(input.unit().trim());
            item.setSequenceNo(input.sequenceNo());
            itemMapper.insert(item);
        }
    }

    private List<FurnitureBomVO> assemble(List<FurnitureBom> boms) {
        if (boms.isEmpty()) return List.of();
        Set<Long> bomIds = boms.stream().map(FurnitureBom::getId).collect(Collectors.toSet());
        List<FurnitureBomItem> lines = itemMapper.selectList(Wrappers.<FurnitureBomItem>lambdaQuery()
            .in(FurnitureBomItem::getBomId, bomIds)
            .orderByAsc(FurnitureBomItem::getSequenceNo)
            .orderByAsc(FurnitureBomItem::getId));
        Set<Long> catalogIds = new LinkedHashSet<>();
        boms.forEach(bom -> catalogIds.add(bom.getFinishedItemId()));
        lines.forEach(line -> catalogIds.add(line.getMaterialItemId()));
        Map<Long, InventoryItem> catalog = inventoryItemMapper.selectByIds(catalogIds).stream()
            .collect(Collectors.toMap(InventoryItem::getId, Function.identity()));
        Map<Long, List<FurnitureBomItem>> linesByBom = lines.stream()
            .collect(Collectors.groupingBy(FurnitureBomItem::getBomId));
        List<FurnitureBomVO> result = new ArrayList<>(boms.size());
        for (FurnitureBom bom : boms) {
            InventoryItem finished = catalog.get(bom.getFinishedItemId());
            List<FurnitureBomVO.Item> items = linesByBom.getOrDefault(bom.getId(), Collections.emptyList()).stream()
                .map(line -> {
                    InventoryItem material = catalog.get(line.getMaterialItemId());
                    return new FurnitureBomVO.Item(line.getId(), line.getMaterialItemId(),
                        material == null ? null : material.getProductName(), material == null ? null : material.getSku(),
                        line.getQuantity(), line.getLossRate(), line.getUnit(), line.getSequenceNo());
                }).toList();
            result.add(new FurnitureBomVO(bom.getId(), bom.getFinishedItemId(),
                finished == null ? null : finished.getProductName(), finished == null ? null : finished.getSku(),
                bom.getVersionNo(), bom.getStatus(), bom.getEffectiveDate(), bom.getRemark(), bom.getRowVersion(),
                items.size(), bom.getCreatedAt(), bom.getUpdatedAt(), items));
        }
        return result;
    }

    private FurnitureBom required(Long id) {
        FurnitureBom bom = bomMapper.selectById(id);
        if (bom == null) throw new BusinessException("BOM 不存在");
        return bom;
    }

    private boolean has(String value) { return value != null && !value.isBlank(); }
    private String clean(String value) { return has(value) ? value.trim() : null; }
}
