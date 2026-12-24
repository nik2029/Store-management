package com.storesphere.inventory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.storesphere.common.web.StoreSphereHeaders;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.config.import=",
        "spring.datasource.url=jdbc:h2:mem:invdb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.kafka.listener.auto-startup=false",
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration,org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration"
})
class InventoryConcurrencyIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void preventsOversellingUnderParallelCheckoutLoadAndSupportsWacAndTransfers() throws Exception {
        UUID storeA = UUID.randomUUID();
        UUID storeB = UUID.randomUUID();
        UUID mgr = UUID.randomUUID();

        // Stock in 5 units at 100.00
        mockMvc.perform(post("/api/v1/inventory/stock-in")
                        .header(StoreSphereHeaders.USER_ID, mgr.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "INVENTORY_MANAGER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "locationId": "%s",
                                  "locationType": "STORE",
                                  "sku": "HOT-ITEM-01",
                                  "productName": "Flagship Widget",
                                  "quantity": 5,
                                  "unitCost": 100.00,
                                  "reorderPoint": 3
                                }
                                """.formatted(storeA)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.availableQty").value(5.0));

        // 10 parallel threads each try to reserve 1 unit -> strictly 5 succeed, 5 get 409 Conflict
        int threads = 10;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger succeeded = new AtomicInteger();
        AtomicInteger conflicted = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            futures.add(pool.submit((Callable<Void>) () -> {
                ready.countDown();
                start.await();
                UUID orderId = UUID.randomUUID();
                MvcResult res = mockMvc.perform(post("/internal/v1/inventory/reserve")
                                .header(StoreSphereHeaders.IDEMPOTENCY_KEY, orderId.toString())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "locationId": "%s",
                                          "orderId": "%s",
                                          "items": [{"sku": "HOT-ITEM-01", "quantity": 1}]
                                        }
                                        """.formatted(storeA, orderId)))
                        .andReturn();
                int sc = res.getResponse().getStatus();
                if (sc == 200) succeeded.incrementAndGet();
                else if (sc == 409) conflicted.incrementAndGet();
                return null;
            }));
        }

        ready.await();
        start.countDown();
        for (Future<?> f : futures) {
            f.get();
        }
        pool.shutdown();

        assertThat(succeeded.get()).isEqualTo(5);
        assertThat(conflicted.get()).isEqualTo(5);

        // Verify zero available and 5 reserved
        mockMvc.perform(get("/api/v1/inventory?locationId=" + storeA)
                        .header(StoreSphereHeaders.USER_ID, mgr.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "INVENTORY_MANAGER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].onHandQty").value(5.0))
                .andExpect(jsonPath("$.data[0].reservedQty").value(5.0))
                .andExpect(jsonPath("$.data[0].availableQty").value(0.0));

        // Low-stock alert triggered since available <= reorderPoint
        mockMvc.perform(get("/api/v1/inventory/alerts")
                        .header(StoreSphereHeaders.USER_ID, mgr.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "INVENTORY_MANAGER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].severity").value("OUT_OF_STOCK"));

        // Stock-in at Store A (5 units at 200) -> WAC becomes (5*100 + 5*200)/10 = 150, available becomes 5
        mockMvc.perform(post("/api/v1/inventory/stock-in")
                        .header(StoreSphereHeaders.USER_ID, mgr.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "INVENTORY_MANAGER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "locationId": "%s",
                                  "sku": "HOT-ITEM-01",
                                  "quantity": 5,
                                  "unitCost": 200.00
                                }
                                """.formatted(storeA)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.avgUnitCost").value(150.0));

        // Transfer 2 units from Store A to Store B and receive
        MvcResult trfRes = mockMvc.perform(post("/api/v1/inventory/transfers")
                        .header(StoreSphereHeaders.USER_ID, mgr.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "INVENTORY_MANAGER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fromLocationId": "%s",
                                  "toLocationId": "%s",
                                  "sku": "HOT-ITEM-01",
                                  "quantity": 2
                                }
                                """.formatted(storeA, storeB)))
                .andExpect(status().isCreated())
                .andReturn();
        String trfId = objectMapper.readTree(trfRes.getResponse().getContentAsString()).path("data").path("id").asText();

        mockMvc.perform(post("/api/v1/inventory/transfers/" + trfId + "/receive")
                        .header(StoreSphereHeaders.USER_ID, mgr.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "INVENTORY_MANAGER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RECEIVED"));
    }
}
