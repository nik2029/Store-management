package com.storesphere.stores.service;

import com.storesphere.common.api.SortValidator;
import com.storesphere.common.exception.ConflictException;
import com.storesphere.common.exception.ResourceNotFoundException;
import com.storesphere.common.security.StoreSphereRole;
import com.storesphere.common.security.UserContext;
import com.storesphere.common.security.UserContextHolder;
import com.storesphere.stores.dto.StoreDtos.*;
import com.storesphere.stores.entity.StoreActivityEntity;
import com.storesphere.stores.entity.StoreEntity;
import com.storesphere.stores.entity.StoreOperatingHourEntity;
import com.storesphere.stores.repository.StoreActivityRepository;
import com.storesphere.stores.repository.StoreOperatingHourRepository;
import com.storesphere.stores.repository.StoreRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class StoreService {

    private static final Set<String> ALLOWED_SORTS = Set.of("createdAt", "name", "storeCode", "city");

    private final StoreRepository storeRepository;
    private final StoreOperatingHourRepository hourRepository;
    private final StoreActivityRepository activityRepository;

    public StoreService(
            StoreRepository storeRepository,
            StoreOperatingHourRepository hourRepository,
            StoreActivityRepository activityRepository
    ) {
        this.storeRepository = storeRepository;
        this.hourRepository = hourRepository;
        this.activityRepository = activityRepository;
    }

    @Transactional(readOnly = true)
    public Page<StoreResponse> listStores(int page, int size, String sort) {
        Pageable pageable = SortValidator.toSafePageable(page, size, sort, ALLOWED_SORTS, Sort.by("createdAt").descending());
        UserContext ctx = UserContextHolder.requireCurrent();
        if (ctx.globalStoreAccess()
                || ctx.hasRole(StoreSphereRole.SUPER_ADMIN)
                || ctx.hasRole(StoreSphereRole.ORG_ADMIN)) {
            return storeRepository.findAllByDeletedAtIsNull(pageable).map(this::toResponse);
        }
        if (ctx.allowedStoreIds().isEmpty()) {
            return Page.empty(pageable);
        }
        return storeRepository.findAllByIdInAndDeletedAtIsNull(ctx.allowedStoreIds(), pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public StoreResponse getStore(UUID id) {
        UserContextHolder.requireStoreAccess(id);
        return toResponse(findActive(id));
    }

    @Transactional
    public StoreResponse createStore(CreateStoreRequest req) {
        if (storeRepository.existsByStoreCodeIgnoreCaseAndDeletedAtIsNull(req.storeCode())) {
            throw new ConflictException("STORE_CODE_EXISTS", "Store code already exists.");
        }
        StoreEntity store = new StoreEntity();
        store.setOrganizationId(req.organizationId());
        store.setStoreCode(req.storeCode().trim().toUpperCase());
        store.setName(req.name().trim());
        store.setCity(req.city().trim());
        store.setState(req.state().trim());
        store.setStateCode(req.stateCode().trim());
        store.setGstin(req.gstin().trim().toUpperCase());
        store.setPhone(req.phone());
        store.setAllowNegativeStock(req.allowNegativeStock());
        store.setDefaultTaxRate(req.defaultTaxRate() != null ? req.defaultTaxRate() : new BigDecimal("18.00"));
        store = storeRepository.save(store);
        recordActivity(store.getId(), "STORE_CREATED", "Store registered: " + store.getStoreCode());
        return toResponse(store);
    }

    @Transactional
    public StoreResponse updateStore(UUID id, UpdateStoreRequest req) {
        UserContextHolder.requireStoreAccess(id);
        StoreEntity store = findActive(id);
        if (req.name() != null && !req.name().isBlank()) store.setName(req.name().trim());
        if (req.phone() != null) store.setPhone(req.phone());
        if (req.allowNegativeStock() != null) store.setAllowNegativeStock(req.allowNegativeStock());
        store = storeRepository.save(store);
        recordActivity(id, "STORE_UPDATED", "Store profile updated");
        return toResponse(store);
    }

    @Transactional
    public StoreResponse setOpenStatus(UUID id, boolean open) {
        UserContextHolder.requireStoreAccess(id);
        StoreEntity store = findActive(id);
        store.setOpen(open);
        store = storeRepository.save(store);
        recordActivity(id, open ? "STORE_OPENED" : "STORE_CLOSED", open ? "Store opened for sales" : "Store closed");
        return toResponse(store);
    }

    @Transactional
    public StoreResponse updateHours(UUID id, List<OperatingHourDto> hours) {
        UserContextHolder.requireStoreAccess(id);
        StoreEntity store = findActive(id);
        hourRepository.deleteAllByStoreId(id);
        hourRepository.flush();
        for (OperatingHourDto dto : hours) {
            StoreOperatingHourEntity entity = new StoreOperatingHourEntity();
            entity.setStoreId(id);
            entity.setDayOfWeek(dto.dayOfWeek());
            entity.setOpenTime(dto.openTime());
            entity.setCloseTime(dto.closeTime());
            entity.setClosed(dto.closed());
            hourRepository.save(entity);
        }
        recordActivity(id, "OPERATING_HOURS_UPDATED", "Operating hours updated");
        return toResponse(store);
    }

    @Transactional
    public StoreResponse updateTaxConfig(UUID id, TaxConfigRequest req) {
        UserContextHolder.requireStoreAccess(id);
        StoreEntity store = findActive(id);
        store.setDefaultTaxRate(req.defaultTaxRate());
        store.setGstin(req.gstin().trim().toUpperCase());
        store.setStateCode(req.stateCode().trim());
        store = storeRepository.save(store);
        recordActivity(id, "TAX_CONFIG_UPDATED", "Tax config updated to " + req.defaultTaxRate() + "%");
        return toResponse(store);
    }

    @Transactional(readOnly = true)
    public Page<StoreActivityResponse> getActivity(UUID id, int page, int size) {
        UserContextHolder.requireStoreAccess(id);
        Pageable pageable = SortValidator.toSafePageable(page, size, null, Set.of("createdAt"), Sort.by("createdAt").descending());
        return activityRepository.findAllByStoreIdOrderByCreatedAtDesc(id, pageable)
                .map(a -> new StoreActivityResponse(a.getId(), a.getActivityType(), a.getDescription(), a.getActorId(), a.getCreatedAt()));
    }

    private StoreEntity findActive(UUID id) {
        return storeRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Store", id));
    }

    private void recordActivity(UUID storeId, String type, String description) {
        StoreActivityEntity act = new StoreActivityEntity();
        act.setStoreId(storeId);
        act.setActivityType(type);
        act.setDescription(description);
        act.setActorId(UserContextHolder.get().map(UserContext::userId).orElse(null));
        activityRepository.save(act);
    }

    private StoreResponse toResponse(StoreEntity s) {
        List<OperatingHourDto> hours = hourRepository.findAllByStoreIdOrderByDayOfWeekAsc(s.getId())
                .stream()
                .map(h -> new OperatingHourDto(h.getDayOfWeek(), h.getOpenTime(), h.getCloseTime(), h.isClosed()))
                .toList();
        return new StoreResponse(
                s.getId(), s.getOrganizationId(), s.getStoreCode(), s.getName(),
                s.getCity(), s.getState(), s.getStateCode(), s.getGstin(),
                s.getPhone(), s.isOpen(), s.isAllowNegativeStock(), s.getDefaultTaxRate(), hours
        );
    }
}
