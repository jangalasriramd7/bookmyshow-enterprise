package com.bms.catalog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
interface CatalogOutboxRepository extends JpaRepository<CatalogOutboxEvent, UUID> {}
