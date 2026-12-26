package com.personalvault.data.local.model

enum class SortingMethod {
    GLOBAL,
    GROUPED,
    MANUAL
}

enum class SortBy {
    NAME,
    TIME,
    CATEGORY,
    PROGRESS,
    PRIORITY
}

enum class OrderBy {
    ASCENDING,
    DESCENDING
}

data class SortPreferences(
    val sortingMethod: SortingMethod = SortingMethod.GLOBAL,
    val sortBy: SortBy = SortBy.TIME,
    val orderBy: OrderBy = OrderBy.ASCENDING
)

