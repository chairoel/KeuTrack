package com.mascill.keutrack.core.domain.model

/**
 * The default categories every wallet starts with.
 *
 * Ids are deterministic so two devices seeding the same wallet produce the same rows:
 * - personal wallet: `id = defaultKey` (keeps pre-wallet-scoped transactions valid)
 * - family wallet: `id = {walletId}_{defaultKey}`
 */
object DefaultCategories {

    const val OTHER_KEY = "cat_lainnya"

    data class Template(
        val key: String,
        val name: String,
        val icon: String,
        val color: String,
        val type: CategoryType,
    )

    val templates: List<Template> =
        listOf(
            Template("cat_makanan", "Makanan", "Restaurant", "#FF7043", CategoryType.EXPENSE),
            Template("cat_transport", "Transport", "DirectionsCar", "#42A5F5", CategoryType.EXPENSE),
            Template("cat_tagihan", "Tagihan", "Receipt", "#AB47BC", CategoryType.EXPENSE),
            Template("cat_pendidikan", "Pendidikan", "School", "#26A69A", CategoryType.EXPENSE),
            Template("cat_hiburan", "Hiburan", "Movie", "#EC407A", CategoryType.EXPENSE),
            Template("cat_kesehatan", "Kesehatan", "LocalHospital", "#EF5350", CategoryType.EXPENSE),
            Template("cat_belanja", "Belanja", "ShoppingCart", "#FFA726", CategoryType.EXPENSE),
            Template("cat_gaji", "Gaji", "Payments", "#66BB6A", CategoryType.INCOME),
            Template("cat_investasi", "Investasi", "TrendingUp", "#29B6F6", CategoryType.INCOME),
            Template(OTHER_KEY, "Lainnya", "MoreHoriz", "#78909C", CategoryType.BOTH),
        )

    private val templatesByKey: Map<String, Template> = templates.associateBy { it.key }

    val keys: Set<String> = templatesByKey.keys

    fun template(key: String): Template? = templatesByKey[key]

    /** Default key behind [categoryId] (scoped or not), or null for custom categories. */
    fun keyOf(categoryId: String): String? =
        keys.firstOrNull { categoryId == it || categoryId.endsWith("_$it") }

    /**
     * Key a family budget matches on: the default key for default categories of any
     * wallet, the id itself otherwise.
     */
    fun budgetKey(categoryId: String): String = keyOf(categoryId) ?: categoryId

    /**
     * Rewrites a pre-wallet-scoped default id on a family transaction to the id owned
     * by its wallet. Every other id is returned unchanged.
     */
    fun scopedId(categoryId: String, walletId: String, familyId: String?): String =
        if (!familyId.isNullOrBlank() && categoryId in keys) {
            "${walletId}_$categoryId"
        } else {
            categoryId
        }

    fun forWallet(wallet: Wallet): List<Category> {
        val isFamily = wallet.type == WalletType.FAMILY
        return templates.map { template ->
            Category(
                id = if (isFamily) "${wallet.id}_${template.key}" else template.key,
                walletId = wallet.id,
                userId = wallet.ownerId,
                familyId = if (isFamily) wallet.familyId else null,
                name = template.name,
                icon = template.icon,
                color = template.color,
                type = template.type,
                isDefault = true,
                defaultKey = template.key,
            )
        }
    }
}
