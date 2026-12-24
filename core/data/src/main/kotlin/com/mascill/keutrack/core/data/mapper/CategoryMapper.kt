package com.mascill.keutrack.core.data.mapper

import com.mascill.keutrack.core.data.db.entity.CategoryEntity
import com.mascill.keutrack.core.domain.model.Category
import com.mascill.keutrack.core.domain.model.CategoryType
import com.mascill.keutrack.core.domain.model.SyncStatus
import java.time.Instant
import javax.inject.Inject

class CategoryMapper @Inject constructor() {

    fun toDomain(entity: CategoryEntity): Category =
        Category(
            id = entity.id,
            walletId = entity.walletId,
            userId = entity.userId,
            familyId = entity.familyId,
            name = entity.name,
            icon = entity.icon,
            color = entity.color,
            type = CategoryType.fromValue(entity.type),
            isDefault = entity.isDefault,
            defaultKey = entity.defaultKey,
            archivedAt = entity.archivedAtEpochMs?.let(Instant::ofEpochMilli),
            syncStatus = runCatching { SyncStatus.valueOf(entity.syncStatus) }
                .getOrDefault(SyncStatus.PENDING),
        )

    fun toEntity(domain: Category): CategoryEntity =
        CategoryEntity(
            id = domain.id,
            userId = domain.userId,
            familyId = domain.familyId,
            name = domain.name,
            icon = domain.icon,
            color = domain.color,
            type = domain.type.value,
            isDefault = domain.isDefault,
            walletId = domain.walletId,
            defaultKey = domain.defaultKey,
            archivedAtEpochMs = domain.archivedAt?.toEpochMilli(),
            syncStatus = domain.syncStatus.name,
        )
}
