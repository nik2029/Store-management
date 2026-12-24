package com.storesphere.customers.repository;

import com.storesphere.customers.entity.CustomerAddressEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CustomerAddressRepository extends JpaRepository<CustomerAddressEntity, UUID> {
    List<CustomerAddressEntity> findAllByCustomerIdOrderByDefaultAddressDescCreatedAtDesc(UUID customerId);
}
