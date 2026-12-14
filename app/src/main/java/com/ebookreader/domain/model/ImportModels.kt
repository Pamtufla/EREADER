package com.ebookreader.domain.model

sealed interface ImportResult {
    data class Added(val title: String, val permissionPersisted: Boolean) : ImportResult
    data class Duplicate(val title: String) : ImportResult
    data class Unsupported(val fileName: String) : ImportResult
    data class Failed(val fileName: String) : ImportResult
}

sealed interface RelinkResult {
    data object Success : RelinkResult
    data object NotFound : RelinkResult
    data object Incompatible : RelinkResult
    data object Failed : RelinkResult
}

data class ImportSummary(
    val added: Int = 0,
    val duplicates: Int = 0,
    val unsupported: Int = 0,
    val failed: Int = 0,
    val withoutPersistentAccess: Int = 0,
)
