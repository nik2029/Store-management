package com.storesphere.warehouse.service;

import com.storesphere.common.api.SortValidator;
import com.storesphere.common.exception.BusinessRuleException;
import com.storesphere.common.exception.ConflictException;
import com.storesphere.common.exception.ResourceNotFoundException;
import com.storesphere.warehouse.dto.WarehouseDtos.*;
import com.storesphere.warehouse.entity.WarehouseAllocationEntity;
import com.storesphere.warehouse.entity.WarehouseBinEntity;
import com.storesphere.warehouse.entity.WarehouseEntity;
import com.storesphere.warehouse.repository.WarehouseAllocationRepository;
import com.storesphere.warehouse.repository.WarehouseBinRepository;
import com.storesphere.warehouse.repository.WarehouseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class WarehouseService {

    private static final Set<String> ALLOWED_SORTS = Set.of("createdAt", "name", "code", "capacityUnits");

    private final WarehouseRepository warehouseRepository;
    private final WarehouseBinRepository binRepository;
    private final WarehouseAllocationRepository allocationRepository;

    public WarehouseService(
            WarehouseRepository warehouseRepository,
            WarehouseBinRepository binRepository,
            WarehouseAllocationRepository allocationRepository
    ) {
        this.warehouseRepository = warehouseRepository;
        this.binRepository = binRepository;
        this.allocationRepository = allocationRepository;
    }

    @Transactional(readOnly = true)
    public Page<WarehouseResponse> listWarehouses(int page, int size, String sort) {
        Pageable pageable = SortValidator.toSafePageable(page, size, sort, ALLOWED_SORTS, Sort.by("createdAt").descending());
        return warehouseRepository.findAllByDeletedAtIsNull(pageable).map(this::toResponse);
    }

    @Transactional
    public WarehouseResponse createWarehouse(CreateWarehouseRequest req) {
        if (warehouseRepository.existsByCodeIgnoreCaseAndDeletedAtIsNull(req.code())) {
            throw new ConflictException("WAREHOUSE_CODE_EXISTS", "Warehouse code already exists.");
        }
        WarehouseEntity wh = new WarehouseEntity();
        wh.setCode(req.code().trim().toUpperCase());
        wh.setName(req.name().trim());
        wh.setCity(req.city().trim());
        wh.setStateCode(req.stateCode().trim());
        wh.setCapacityUnits(req.capacityUnits());
        return toResponse(warehouseRepository.save(wh));
    }

    @Transactional
    public BinResponse addBin(UUID warehouseId, CreateBinRequest req) {
        WarehouseEntity wh = findActive(warehouseId);
        if (req.currentQty() > req.maxCapacity()) {
            throw new BusinessRuleException("BIN_CAPACITY_EXCEEDED", "Bin current quantity exceeds bin max capacity.");
        }
        if (wh.getOccupiedUnits() + req.currentQty() > wh.getCapacityUnits()) {
            throw new BusinessRuleException("WAREHOUSE_CAPACITY_EXCEEDED", "Warehouse capacity would be exceeded.");
        }
        WarehouseBinEntity bin = new WarehouseBinEntity();
        bin.setWarehouseId(warehouseId);
        bin.setZone(req.zone().trim());
        bin.setAisle(req.aisle().trim());
        bin.setBinCode(req.binCode().trim().toUpperCase());
        bin.setMaxCapacity(req.maxCapacity());
        bin.setCurrentQty(req.currentQty());
        bin.setSku(req.sku());
        bin = binRepository.save(bin);

        wh.setOccupiedUnits(wh.getOccupiedUnits() + req.currentQty());
        warehouseRepository.save(wh);

        return new BinResponse(bin.getId(), bin.getZone(), bin.getAisle(), bin.getBinCode(), bin.getMaxCapacity(), bin.getCurrentQty(), bin.getSku());
    }

    @Transactional
    public AllocationResponse allocateToStore(UUID warehouseId, CreateAllocationRequest req) {
        WarehouseEntity wh = findActive(warehouseId);
        if (wh.getOccupiedUnits() < req.quantity()) {
            throw new BusinessRuleException("INSUFFICIENT_WAREHOUSE_STOCK", "Warehouse occupied stock is lower than requested allocation.");
        }
        WarehouseAllocationEntity alloc = new WarehouseAllocationEntity();
        alloc.setWarehouseId(warehouseId);
        alloc.setTargetStoreId(req.targetStoreId());
        alloc.setSku(req.sku().trim().toUpperCase());
        alloc.setQuantity(req.quantity());
        alloc = allocationRepository.save(alloc);

        wh.setOccupiedUnits(wh.getOccupiedUnits() - req.quantity());
        warehouseRepository.save(wh);
        return new AllocationResponse(alloc.getId(), alloc.getWarehouseId(), alloc.getTargetStoreId(), alloc.getSku(), alloc.getQuantity(), alloc.getStatus());
    }

    @Transactional(readOnly = true)
    public List<BinResponse> listBins(UUID warehouseId) {
        findActive(warehouseId);
        return binRepository.findAllByWarehouseIdOrderByZoneAscBinCodeAsc(warehouseId)
                .stream()
                .map(b -> new BinResponse(b.getId(), b.getZone(), b.getAisle(), b.getBinCode(), b.getMaxCapacity(), b.getCurrentQty(), b.getSku()))
                .toList();
    }

    private WarehouseEntity findActive(UUID id) {
        return warehouseRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Warehouse", id));
    }

    private WarehouseResponse toResponse(WarehouseEntity wh) {
        List<BinResponse> bins = binRepository.findAllByWarehouseIdOrderByZoneAscBinCodeAsc(wh.getId())
                .stream()
                .map(b -> new BinResponse(b.getId(), b.getZone(), b.getAisle(), b.getBinCode(), b.getMaxCapacity(), b.getCurrentQty(), b.getSku()))
                .toList();
        return new WarehouseResponse(wh.getId(), wh.getCode(), wh.getName(), wh.getCity(), wh.getStateCode(), wh.getCapacityUnits(), wh.getOccupiedUnits(), wh.isActive(), bins);
    }
}
