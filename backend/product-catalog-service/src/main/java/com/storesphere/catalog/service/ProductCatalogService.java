package com.storesphere.catalog.service;

import tools.jackson.databind.ObjectMapper;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.storesphere.catalog.dto.ProductDtos.*;
import com.storesphere.catalog.entity.CatalogOutboxEventEntity;
import com.storesphere.catalog.entity.ProductEntity;
import com.storesphere.catalog.entity.ProductImageEntity;
import com.storesphere.catalog.entity.ProductVariantEntity;
import com.storesphere.catalog.entity.StoreProductPriceEntity;
import com.storesphere.catalog.repository.CatalogOutboxEventRepository;
import com.storesphere.catalog.repository.ProductImageRepository;
import com.storesphere.catalog.repository.ProductRepository;
import com.storesphere.catalog.repository.ProductVariantRepository;
import com.storesphere.catalog.repository.StoreProductPriceRepository;
import com.storesphere.common.api.SortValidator;
import com.storesphere.common.event.DomainEvent;
import com.storesphere.common.exception.BadRequestException;
import com.storesphere.common.exception.ConflictException;
import com.storesphere.common.exception.ResourceNotFoundException;
import com.storesphere.common.persistence.OutboxStatus;
import com.storesphere.common.security.UserContext;
import com.storesphere.common.security.UserContextHolder;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class ProductCatalogService {

    private static final Logger log = LoggerFactory.getLogger(ProductCatalogService.class);
    private static final Set<String> ALLOWED_SORTS = Set.of("createdAt", "name", "brandName", "gstRate");
    private static final long MAX_IMAGE_BYTES = 10L * 1024L * 1024L;
    private static final String CATALOG_TOPIC = "storesphere.catalog.events.v1";

    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;
    private final StoreProductPriceRepository storePriceRepository;
    private final ProductImageRepository imageRepository;
    private final CatalogOutboxEventRepository outboxRepository;
    private final StringRedisTemplate redisTemplate;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final S3Client s3Client;
    private final ObjectMapper objectMapper;

    @Value("${storesphere.s3.bucket-products:storesphere-products}")
    private String productsBucket;

    @Value("${storesphere.s3.public-base-url:http://localhost:9000/storesphere-products}")
    private String s3PublicBaseUrl;

    public ProductCatalogService(
            ProductRepository productRepository,
            ProductVariantRepository variantRepository,
            StoreProductPriceRepository storePriceRepository,
            ProductImageRepository imageRepository,
            CatalogOutboxEventRepository outboxRepository,
            ObjectProvider<StringRedisTemplate> redisProvider,
            ObjectProvider<KafkaTemplate<String, Object>> kafkaProvider,
            ObjectProvider<S3Client> s3Provider,
            ObjectMapper objectMapper
    ) {
        this.productRepository = productRepository;
        this.variantRepository = variantRepository;
        this.storePriceRepository = storePriceRepository;
        this.imageRepository = imageRepository;
        this.outboxRepository = outboxRepository;
        this.redisTemplate = redisProvider.getIfAvailable();
        this.kafkaTemplate = kafkaProvider.getIfAvailable();
        this.s3Client = s3Provider.getIfAvailable();
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> searchProducts(UUID categoryId, String status, String q, int page, int size, String sort) {
        Pageable pageable = SortValidator.toSafePageable(page, size, sort, ALLOWED_SORTS, Sort.by("createdAt").descending());
        return productRepository.search(categoryId, status, q, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public ProductResponse getProduct(UUID id) {
        return toResponse(findActive(id));
    }

    @Transactional(readOnly = true)
    public VariantResponse findByBarcode(String barcode) {
        ProductVariantEntity v = variantRepository.findByBarcode(barcode)
                .orElseThrow(() -> ResourceNotFoundException.of("Barcode", barcode));
        return toVariantResponse(v);
    }

    @Transactional(readOnly = true)
    public VariantResponse findByVariantId(UUID variantId) {
        ProductVariantEntity v = variantRepository.findById(variantId)
                .orElseThrow(() -> ResourceNotFoundException.of("ProductVariant", variantId));
        return toVariantResponse(v);
    }

    @Transactional(readOnly = true)
    public VariantResponse findBySku(String sku) {
        ProductVariantEntity v = variantRepository.findBySkuIgnoreCase(sku.trim())
                .orElseThrow(() -> ResourceNotFoundException.of("SKU", sku));
        return toVariantResponse(v);
    }

    @Transactional
    public ProductResponse createProduct(CreateProductRequest req) {
        String baseSlug = req.name().trim().toLowerCase().replaceAll("[^a-z0-9]+", "-");
        String slug = productRepository.existsBySlugIgnoreCaseAndDeletedAtIsNull(baseSlug)
                ? baseSlug + "-" + UUID.randomUUID().toString().substring(0, 6)
                : baseSlug;

        ProductEntity prod = new ProductEntity();
        prod.setCategoryId(req.categoryId());
        prod.setBrandName(req.brandName());
        prod.setName(req.name().trim());
        prod.setSlug(slug);
        prod.setDescription(req.description());
        prod.setHsnCode(req.hsnCode());
        prod.setGstRate(req.gstRate() != null ? req.gstRate() : new BigDecimal("18.00"));
        prod.setTaxInclusive(Boolean.TRUE.equals(req.taxInclusive()));
        prod.setBatchTracked(Boolean.TRUE.equals(req.batchTracked()));
        prod.setSerialTracked(Boolean.TRUE.equals(req.serialTracked()));
        prod.setExpiryTracked(Boolean.TRUE.equals(req.expiryTracked()));
        prod = productRepository.save(prod);

        for (VariantRequest vr : req.variants()) {
            String sku = (vr.sku() != null && !vr.sku().isBlank())
                    ? vr.sku().trim().toUpperCase()
                    : generateSku(req.name());
            if (variantRepository.existsBySkuIgnoreCase(sku)) {
                throw new ConflictException("SKU_EXISTS", "SKU already exists: " + sku);
            }
            ProductVariantEntity variant = new ProductVariantEntity();
            variant.setProductId(prod.getId());
            variant.setSku(sku);
            variant.setBarcode(vr.barcode() != null && !vr.barcode().isBlank()
                    ? vr.barcode().trim()
                    : "890" + Math.abs(sku.hashCode() % 1_000_000_000L));
            variant.setSize(vr.size());
            variant.setColor(vr.color());
            variant.setUnitCode(vr.unitCode() != null ? vr.unitCode() : "PCS");
            variant.setCostPrice(vr.costPrice());
            variant.setRetailPrice(vr.retailPrice());
            variant.setWholesalePrice(vr.wholesalePrice());
            variant.setLowStockThreshold(vr.lowStockThreshold() != null && vr.lowStockThreshold() > 0 ? vr.lowStockThreshold() : 10);
            variantRepository.save(variant);
        }

        evictProductCache(prod.getId());
        publishCatalogEvent("ProductCreatedEvent", prod.getId(), Map.of("productId", prod.getId(), "name", prod.getName()));
        return toResponse(prod);
    }

    @Transactional
    public ProductResponse updateProduct(UUID id, UpdateProductRequest req) {
        ProductEntity prod = findActive(id);
        if (req.categoryId() != null) prod.setCategoryId(req.categoryId());
        if (req.brandName() != null) prod.setBrandName(req.brandName());
        if (req.name() != null && !req.name().isBlank()) prod.setName(req.name().trim());
        if (req.description() != null) prod.setDescription(req.description());
        if (req.hsnCode() != null) prod.setHsnCode(req.hsnCode());
        if (req.gstRate() != null) prod.setGstRate(req.gstRate());
        if (req.taxInclusive() != null) prod.setTaxInclusive(req.taxInclusive());
        if (req.batchTracked() != null) prod.setBatchTracked(req.batchTracked());
        if (req.serialTracked() != null) prod.setSerialTracked(req.serialTracked());
        if (req.expiryTracked() != null) prod.setExpiryTracked(req.expiryTracked());
        if (req.status() != null && !req.status().isBlank()) prod.setStatus(req.status().trim().toUpperCase());

        prod = productRepository.save(prod);
        evictProductCache(id);
        publishCatalogEvent("ProductUpdatedEvent", id, Map.of("productId", id, "status", prod.getStatus()));
        return toResponse(prod);
    }

    @Transactional
    public ProductResponse archiveProduct(UUID id) {
        ProductEntity prod = findActive(id);
        prod.setStatus("ARCHIVED");
        prod = productRepository.save(prod);
        evictProductCache(id);
        publishCatalogEvent("ProductArchivedEvent", id, Map.of("productId", id));
        return toResponse(prod);
    }

    @Transactional
    public void softDeleteProduct(UUID id) {
        ProductEntity prod = findActive(id);
        prod.markDeleted(UserContextHolder.get().map(UserContext::userId).orElse(null));
        prod.setStatus("ARCHIVED");
        productRepository.save(prod);
        evictProductCache(id);
        publishCatalogEvent("ProductDeletedEvent", id, Map.of("productId", id));
    }

    @Transactional
    public ProductImageResponse uploadImage(UUID productId, UUID variantId, boolean primary, MultipartFile file) {
        findActive(productId);
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("EMPTY_FILE", "Uploaded image file must not be empty.");
        }
        if (file.getSize() > MAX_IMAGE_BYTES) {
            throw new BadRequestException("FILE_TOO_LARGE", "Image file exceeds maximum 10 MB limit.");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (Exception ex) {
            throw new BadRequestException("FILE_READ_ERROR", "Could not read uploaded file bytes.");
        }

        String detectedMime = detectImageMimeType(bytes);
        String ext = switch (detectedMime) {
            case "image/png" -> ".png";
            case "image/jpeg" -> ".jpg";
            case "image/webp" -> ".webp";
            default -> throw new BadRequestException("INVALID_IMAGE_TYPE", "Only PNG, JPEG, and WebP images are permitted.");
        };

        String key = "products/" + productId + "/" + UUID.randomUUID() + ext;
        if (s3Client != null) {
            try {
                s3Client.putObject(
                        PutObjectRequest.builder()
                                .bucket(productsBucket)
                                .key(key)
                                .contentType(detectedMime)
                                .build(),
                        RequestBody.fromBytes(bytes)
                );
            } catch (Exception ex) {
                log.warn("S3 upload skipped/failed for key={}: {}", key, ex.getMessage());
            }
        }

        ProductImageEntity img = new ProductImageEntity();
        img.setProductId(productId);
        img.setVariantId(variantId);
        img.setS3Key(key);
        img.setUrl(s3PublicBaseUrl + "/" + key);
        img.setContentType(detectedMime);
        img.setFileSizeBytes(bytes.length);
        img.setPrimaryImage(primary);
        img = imageRepository.save(img);
        evictProductCache(productId);
        return toImageResponse(img);
    }

    @Transactional(readOnly = true)
    public List<ProductImageResponse> listImages(UUID productId) {
        findActive(productId);
        return imageRepository.findAllByProductIdOrderBySortOrderAscCreatedAtAsc(productId)
                .stream()
                .map(this::toImageResponse)
                .toList();
    }

    @Transactional
    public StoreProductPriceEntity setStorePrice(UUID variantOrProductId, StorePriceOverrideRequest req) {
        ProductVariantEntity variant = variantRepository.findById(variantOrProductId)
                .orElseGet(() -> variantRepository.findAllByProductId(variantOrProductId).stream().findFirst()
                        .orElseThrow(() -> ResourceNotFoundException.of("ProductVariant", variantOrProductId)));

        StoreProductPriceEntity price = storePriceRepository.findByVariantIdAndStoreId(variant.getId(), req.storeId())
                .orElseGet(StoreProductPriceEntity::new);
        price.setVariantId(variant.getId());
        price.setStoreId(req.storeId());
        price.setStoreRetailPrice(req.retailPrice());
        price.setStoreWholesalePrice(req.wholesalePrice());
        StoreProductPriceEntity saved = storePriceRepository.save(price);
        evictProductCache(variant.getProductId());
        return saved;
    }

    @Transactional(readOnly = true)
    public byte[] generateQrCodePng(UUID variantId) {
        ProductVariantEntity variant = variantRepository.findById(variantId)
                .orElseThrow(() -> ResourceNotFoundException.of("ProductVariant", variantId));
        try {
            QRCodeWriter writer = new QRCodeWriter();
            String payload = "STORESPHERE|SKU=" + variant.getSku() + "|BARCODE=" + variant.getBarcode();
            BitMatrix matrix = writer.encode(payload, BarcodeFormat.QR_CODE, 240, 240);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
            return out.toByteArray();
        } catch (Exception ex) {
            throw new BadRequestException("QR_GENERATION_FAILED", "Could not generate QR code PNG.");
        }
    }

    @Transactional
    public BulkImportSummary importCsv(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("EMPTY_FILE", "Import file is required.");
        }
        int imported = 0;
        int skipped = 0;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            boolean header = true;
            while ((line = reader.readLine()) != null) {
                if (header) {
                    header = false;
                    continue;
                }
                if (line.isBlank()) continue;
                String[] cols = line.split(",");
                if (cols.length < 4) {
                    skipped++;
                    continue;
                }
                String sku = cols[0].trim().toUpperCase();
                String name = cols[1].trim();
                BigDecimal cost = new BigDecimal(cols[2].trim());
                BigDecimal retail = new BigDecimal(cols[3].trim());
                if (variantRepository.existsBySkuIgnoreCase(sku)) {
                    skipped++;
                    continue;
                }
                createProduct(new CreateProductRequest(
                        null, "Generic", name, null, "7318", new BigDecimal("18.00"),
                        true, false, false, false,
                        List.of(new VariantRequest(sku, null, "Standard", "Default", "PCS", cost, retail, retail, 10))
                ));
                imported++;
            }
        } catch (Exception ex) {
            throw new BadRequestException("CSV_IMPORT_FAILED", "Invalid CSV format: " + ex.getMessage());
        }
        return new BulkImportSummary(imported, skipped);
    }

    @Transactional(readOnly = true)
    public byte[] exportXlsx() {
        List<ProductVariantEntity> variants = variantRepository.findAll();
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Products");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("SKU");
            header.createCell(1).setCellValue("Barcode");
            header.createCell(2).setCellValue("Unit");
            header.createCell(3).setCellValue("Cost Price");
            header.createCell(4).setCellValue("Retail Price");
            header.createCell(5).setCellValue("Wholesale Price");

            int rowIdx = 1;
            for (ProductVariantEntity v : variants) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(v.getSku());
                row.createCell(1).setCellValue(v.getBarcode() != null ? v.getBarcode() : "");
                row.createCell(2).setCellValue(v.getUnitCode());
                row.createCell(3).setCellValue(v.getCostPrice().doubleValue());
                row.createCell(4).setCellValue(v.getRetailPrice().doubleValue());
                row.createCell(5).setCellValue(v.getWholesalePrice().doubleValue());
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (Exception ex) {
            throw new BadRequestException("XLSX_EXPORT_FAILED", "Could not generate Excel workbook.");
        }
    }

    private String detectImageMimeType(byte[] bytes) {
        if (bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47
                && bytes[4] == 0x0D && bytes[5] == 0x0A && bytes[6] == 0x1A && bytes[7] == 0x0A) {
            return "image/png";
        }
        if (bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (bytes.length >= 12
                && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return "image/webp";
        }
        return "application/octet-stream";
    }

    private void publishCatalogEvent(String eventType, UUID aggregateId, Map<String, Object> payload) {
        try {
            UUID actorId = UserContextHolder.get().map(UserContext::userId).orElse(null);
            DomainEvent<Map<String, Object>> event = DomainEvent.of(eventType, "product-catalog-service", null, actorId, payload);
            String json = objectMapper.writeValueAsString(event);

            CatalogOutboxEventEntity outbox = new CatalogOutboxEventEntity();
            outbox.setAggregateType("Product");
            outbox.setAggregateId(aggregateId);
            outbox.setEventType(eventType);
            outbox.setTopic(CATALOG_TOPIC);
            outbox.setPartitionKey(aggregateId.toString());
            outbox.setPayload(json);
            if (kafkaTemplate != null) {
                try {
                    kafkaTemplate.send(CATALOG_TOPIC, aggregateId.toString(), json);
                    outbox.setStatus(OutboxStatus.PUBLISHED);
                    outbox.setPublishedAt(Instant.now());
                } catch (Exception ex) {
                    log.debug("Kafka unavailable, leaving outbox PENDING: {}", ex.getMessage());
                }
            }
            outboxRepository.save(outbox);
        } catch (Exception ex) {
            log.warn("Failed to record catalog outbox event {}: {}", eventType, ex.getMessage());
        }
    }

    private void evictProductCache(UUID productId) {
        if (redisTemplate != null) {
            try {
                redisTemplate.delete("cat:prod:" + productId);
            } catch (Exception ignored) {
            }
        }
    }

    private ProductEntity findActive(UUID id) {
        return productRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Product", id));
    }

    private String generateSku(String name) {
        String prefix = name.replaceAll("[^A-Za-z0-9]", "").toUpperCase();
        prefix = prefix.length() >= 4 ? prefix.substring(0, 4) : (prefix + "XXXX").substring(0, 4);
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    private ProductResponse toResponse(ProductEntity p) {
        List<VariantResponse> vars = variantRepository.findAllByProductId(p.getId())
                .stream()
                .map(this::toVariantResponse)
                .toList();
        List<ProductImageResponse> imgs = imageRepository.findAllByProductIdOrderBySortOrderAscCreatedAtAsc(p.getId())
                .stream()
                .map(this::toImageResponse)
                .toList();
        return new ProductResponse(
                p.getId(), p.getCategoryId(), p.getBrandName(), p.getName(), p.getSlug(),
                p.getDescription(), p.getHsnCode(), p.getGstRate(), p.isTaxInclusive(),
                p.isBatchTracked(), p.isSerialTracked(), p.isExpiryTracked(), p.getStatus(), vars, imgs
        );
    }

    private VariantResponse toVariantResponse(ProductVariantEntity v) {
        return new VariantResponse(
                v.getId(), v.getSku(), v.getBarcode(), v.getSize(), v.getColor(),
                v.getUnitCode(), v.getCostPrice(), v.getRetailPrice(), v.getWholesalePrice(),
                v.getLowStockThreshold()
        );
    }

    private ProductImageResponse toImageResponse(ProductImageEntity i) {
        return new ProductImageResponse(
                i.getId(), i.getProductId(), i.getVariantId(), i.getS3Key(),
                i.getUrl(), i.getContentType(), i.getFileSizeBytes(), i.isPrimaryImage()
        );
    }
}
