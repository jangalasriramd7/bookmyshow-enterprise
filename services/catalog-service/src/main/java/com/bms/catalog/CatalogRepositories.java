package com.bms.catalog;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

interface MovieWriteRepository extends JpaRepository<MovieEntity, UUID> {}
interface ShowWriteRepository extends JpaRepository<ShowEntity, UUID> {}
