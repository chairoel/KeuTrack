package com.mascill.keutrack.feature.transaction.presentation.model

data class HistoryCategoryOption(
    val key: String?,
    val label: String,
    val categoryIds: List<String> = emptyList(),
)
