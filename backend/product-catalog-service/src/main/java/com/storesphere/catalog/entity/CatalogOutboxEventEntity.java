package com.storesphere.catalog.entity;

import com.storesphere.common.persistence.OutboxEventEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "outbox_events")
public class CatalogOutboxEventEntity extends OutboxEventEntity {
}
