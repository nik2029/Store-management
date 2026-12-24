package com.storesphere.common.api;

import com.storesphere.common.exception.BadRequestException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApiResponseAndSortValidatorTest {

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    @Test
    void apiResponsePropagatesCorrelationIdFromMdc() {
        MDC.put("correlationId", "corr-12345");
        ApiResponse<String> response = ApiResponse.ok("payload", "done");

        assertThat(response.success()).isTrue();
        assertThat(response.data()).isEqualTo("payload");
        assertThat(response.message()).isEqualTo("done");
        assertThat(response.correlationId()).isEqualTo("corr-12345");
        assertThat(response.timestamp()).isNotNull();
    }

    @Test
    void pagedResponseMapsSpringPageMetadata() {
        MDC.put("correlationId", "corr-page");
        var page = new PageImpl<>(List.of("A", "B"), Pageable.ofSize(2), 5);
        PagedResponse<String> response = PagedResponse.from(page);

        assertThat(response.data()).containsExactly("A", "B");
        assertThat(response.page().totalElements()).isEqualTo(5);
        assertThat(response.page().totalPages()).isEqualTo(3);
        assertThat(response.page().hasNext()).isTrue();
        assertThat(response.page().hasPrevious()).isFalse();
    }

    @Test
    void sortValidatorClampsNegativePageAndOversizedPage() {
        Pageable pageable = SortValidator.toSafePageable(
                -2,
                500,
                "createdAt,desc;name,asc",
                Set.of("createdAt", "name"),
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        assertThat(pageable.getPageNumber()).isZero();
        assertThat(pageable.getPageSize()).isEqualTo(SortValidator.MAX_PAGE_SIZE);
        assertThat(pageable.getSort().getOrderFor("createdAt").getDirection()).isEqualTo(Sort.Direction.DESC);
        assertThat(pageable.getSort().getOrderFor("name").getDirection()).isEqualTo(Sort.Direction.ASC);
    }

    @Test
    void sortValidatorRejectsDisallowedSortField() {
        assertThatThrownBy(() -> SortValidator.toSafePageable(
                0,
                20,
                "passwordHash,asc",
                Set.of("createdAt", "name"),
                Sort.by("createdAt")
        ))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("not permitted");
    }

    @Test
    void sortValidatorRejectsInvalidDirection() {
        assertThatThrownBy(() -> SortValidator.toSafePageable(
                0,
                20,
                "name,sideways",
                Set.of("name"),
                Sort.by("name")
        ))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("asc");
    }
}
