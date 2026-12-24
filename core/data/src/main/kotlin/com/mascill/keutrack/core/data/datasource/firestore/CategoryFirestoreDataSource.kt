package com.mascill.keutrack.core.data.datasource.firestore

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.mascill.keutrack.core.domain.model.Category
import com.mascill.keutrack.core.domain.model.CategoryType
import com.mascill.keutrack.core.domain.model.SyncStatus
import kotlinx.coroutines.tasks.await
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Push/pull for wallet categories. Only user changes are pushed; untouched defaults
 * are seeded locally on every device with the same ids.
 */
@Singleton
class CategoryFirestoreDataSource @Inject constructor(
    private val firestore: FirebaseFirestore,
) {

    suspend fun upsertCategory(category: Category) {
        val fields =
            mutableMapOf<String, Any?>(
                FIELD_ID to category.id,
                FIELD_WALLET_ID to category.walletId,
                FIELD_USER_ID to category.userId,
                FIELD_FAMILY_ID to category.familyId,
                FIELD_NAME to category.name,
                FIELD_ICON to category.icon,
                FIELD_COLOR to category.color,
                FIELD_TYPE to category.type.value,
                FIELD_IS_DEFAULT to category.isDefault,
                FIELD_DEFAULT_KEY to category.defaultKey,
            )
        // Only ever set: a stale device renaming must not un-archive the category.
        category.archivedAt?.let { fields[FIELD_ARCHIVED_AT] = Timestamp(Date.from(it)) }
        firestore.collection(COLLECTION_CATEGORIES)
            .document(documentId(category))
            .set(fields, SetOptions.merge())
            .await()
    }

    suspend fun getByFamilyId(familyId: String): List<Category> =
        queryEquals(FIELD_FAMILY_ID, familyId)

    /** Includes family categories of wallets the user created; filter on the caller. */
    suspend fun getByUserId(userId: String): List<Category> =
        queryEquals(FIELD_USER_ID, userId)

    private suspend fun queryEquals(field: String, value: String): List<Category> =
        firestore.collection(COLLECTION_CATEGORIES)
            .whereEqualTo(field, value)
            .get()
            .await()
            .documents
            .mapNotNull { doc -> doc.data?.let { fromSnapshot(doc.id, it) } }

    /**
     * Personal defaults keep the local id `cat_*`, which every user shares, so the
     * document id is prefixed with the wallet to stay unique in the collection.
     */
    private fun documentId(category: Category): String =
        if (category.id == category.defaultKey) {
            "${category.walletId}_${category.id}"
        } else {
            category.id
        }

    private fun fromSnapshot(documentId: String, data: Map<String, Any?>): Category? {
        val walletId = (data[FIELD_WALLET_ID] as? String).orEmpty()
        if (walletId.isBlank()) return null
        return Category(
            id = (data[FIELD_ID] as? String) ?: documentId,
            walletId = walletId,
            userId = data[FIELD_USER_ID] as? String,
            familyId = data[FIELD_FAMILY_ID] as? String,
            name = (data[FIELD_NAME] as? String).orEmpty(),
            icon = (data[FIELD_ICON] as? String).orEmpty(),
            color = (data[FIELD_COLOR] as? String).orEmpty(),
            type = CategoryType.fromValue((data[FIELD_TYPE] as? String).orEmpty()),
            isDefault = data[FIELD_IS_DEFAULT] as? Boolean ?: false,
            defaultKey = data[FIELD_DEFAULT_KEY] as? String,
            archivedAt = (data[FIELD_ARCHIVED_AT] as? Timestamp)?.toDate()?.toInstant(),
            syncStatus = SyncStatus.SYNCED,
        )
    }

    private companion object {
        const val COLLECTION_CATEGORIES = "categories"
        const val FIELD_ID = "id"
        const val FIELD_WALLET_ID = "walletId"
        const val FIELD_USER_ID = "userId"
        const val FIELD_FAMILY_ID = "familyId"
        const val FIELD_NAME = "name"
        const val FIELD_ICON = "icon"
        const val FIELD_COLOR = "color"
        const val FIELD_TYPE = "type"
        const val FIELD_IS_DEFAULT = "isDefault"
        const val FIELD_DEFAULT_KEY = "defaultKey"
        const val FIELD_ARCHIVED_AT = "archivedAt"
    }
}
