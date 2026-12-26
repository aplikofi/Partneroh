package com.personalvault.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Base metadata entity for app preferences, schema versioning, or offline configuration.
 * Satisfies Room's compiler requirement for at least one entity before Phase 2 feature entities are added.
 */
@Entity(tableName = "app_metadata")
data class AppMetadataEntity(
    @PrimaryKey
    val key: String,
    val value: String
)

