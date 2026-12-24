package com.storesphere.categories.service;

import com.storesphere.categories.dto.CategoryDtos.*;
import com.storesphere.categories.entity.BrandEntity;
import com.storesphere.categories.entity.CategoryEntity;
import com.storesphere.categories.entity.UnitEntity;
import com.storesphere.categories.repository.BrandRepository;
import com.storesphere.categories.repository.CategoryRepository;
import com.storesphere.categories.repository.UnitRepository;
import com.storesphere.common.exception.ConflictException;
import com.storesphere.common.exception.ResourceNotFoundException;
import com.storesphere.common.security.UserContext;
import com.storesphere.common.security.UserContextHolder;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class CategoryService {

    private static final String CACHE_KEY_TREE = "cat:tree:active";

    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final UnitRepository unitRepository;
    private final StringRedisTemplate redisTemplate;

    public CategoryService(
            CategoryRepository categoryRepository,
            BrandRepository brandRepository,
            UnitRepository unitRepository,
            ObjectProvider<StringRedisTemplate> redisProvider
    ) {
        this.categoryRepository = categoryRepository;
        this.brandRepository = brandRepository;
        this.unitRepository = unitRepository;
        this.redisTemplate = redisProvider.getIfAvailable();
    }

    @Transactional(readOnly = true)
    public List<CategoryTreeNode> getCategoryTree() {
        List<CategoryEntity> all = categoryRepository.findAllByDeletedAtIsNullOrderByDisplayOrderAscNameAsc();
        Map<UUID, List<CategoryEntity>> childrenByParent = new HashMap<>();
        List<CategoryEntity> roots = new ArrayList<>();

        for (CategoryEntity cat : all) {
            if (cat.getParentId() == null) {
                roots.add(cat);
            } else {
                childrenByParent.computeIfAbsent(cat.getParentId(), k -> new ArrayList<>()).add(cat);
            }
        }
        return roots.stream().map(r -> buildNode(r, childrenByParent)).toList();
    }

    @Transactional
    public CategoryTreeNode createCategory(CreateCategoryRequest req) {
        String slug = (req.slug() != null && !req.slug().isBlank())
                ? req.slug().trim().toLowerCase()
                : req.name().trim().toLowerCase().replaceAll("[^a-z0-9]+", "-");

        if (categoryRepository.existsBySlugIgnoreCaseAndDeletedAtIsNull(slug)) {
            throw new ConflictException("CATEGORY_SLUG_EXISTS", "Category slug already exists.");
        }
        if (req.parentId() != null) {
            categoryRepository.findByIdAndDeletedAtIsNull(req.parentId())
                    .orElseThrow(() -> ResourceNotFoundException.of("ParentCategory", req.parentId()));
        }

        CategoryEntity entity = new CategoryEntity();
        entity.setParentId(req.parentId());
        entity.setName(req.name().trim());
        entity.setSlug(slug);
        entity.setHsnDefault(req.hsnDefault());
        entity.setDefaultGstRate(req.defaultGstRate() != null ? req.defaultGstRate() : new BigDecimal("18.00"));
        entity.setDisplayOrder(req.displayOrder() != null ? req.displayOrder() : 0);
        entity = categoryRepository.save(entity);
        evictTreeCache();
        return buildNode(entity, Map.of());
    }

    @Transactional
    public void softDeleteCategory(UUID id) {
        CategoryEntity entity = categoryRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Category", id));
        entity.markDeleted(UserContextHolder.get().map(UserContext::userId).orElse(null));
        categoryRepository.save(entity);
        evictTreeCache();
    }

    @Transactional(readOnly = true)
    public List<BrandEntity> listBrands() {
        return brandRepository.findAllByDeletedAtIsNullOrderByNameAsc();
    }

    @Transactional
    public BrandEntity createBrand(CreateBrandRequest req) {
        if (brandRepository.existsByNameIgnoreCaseAndDeletedAtIsNull(req.name())) {
            throw new ConflictException("BRAND_EXISTS", "Brand already exists.");
        }
        BrandEntity brand = new BrandEntity();
        brand.setName(req.name().trim());
        brand.setSlug(req.name().trim().toLowerCase().replaceAll("[^a-z0-9]+", "-"));
        brand.setOriginCountry(req.originCountry());
        return brandRepository.save(brand);
    }

    @Transactional(readOnly = true)
    public List<UnitEntity> listUnits() {
        return unitRepository.findAll();
    }

    @Transactional
    public UnitEntity createUnit(CreateUnitRequest req) {
        String code = req.code().trim().toUpperCase();
        if (unitRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("UNIT_EXISTS", "Unit code already exists.");
        }
        UnitEntity unit = new UnitEntity();
        unit.setCode(code);
        unit.setName(req.name().trim());
        unit.setAllowFractional(Boolean.TRUE.equals(req.allowFractional()));
        return unitRepository.save(unit);
    }

    private CategoryTreeNode buildNode(CategoryEntity entity, Map<UUID, List<CategoryEntity>> childrenByParent) {
        List<CategoryTreeNode> kids = childrenByParent.getOrDefault(entity.getId(), List.of())
                .stream()
                .map(c -> buildNode(c, childrenByParent))
                .toList();
        return new CategoryTreeNode(
                entity.getId(), entity.getParentId(), entity.getName(), entity.getSlug(),
                entity.getHsnDefault(), entity.getDefaultGstRate(), entity.getDisplayOrder(), entity.isActive(), kids
        );
    }

    private void evictTreeCache() {
        if (redisTemplate != null) {
            try {
                redisTemplate.delete(CACHE_KEY_TREE);
            } catch (Exception ignored) {
            }
        }
    }
}
