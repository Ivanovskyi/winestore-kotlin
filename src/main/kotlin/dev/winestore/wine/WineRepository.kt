package dev.winestore.wine

import dev.winestore.common.NotFoundException
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.repository.findByIdOrNull

interface WineRepository : JpaRepository<Wine, Long>, JpaSpecificationExecutor<Wine>

fun WineRepository.requireById(id: Long): Wine =
    findByIdOrNull(id) ?: throw NotFoundException("Wine $id not found")
