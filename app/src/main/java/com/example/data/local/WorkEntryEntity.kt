package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Stores local user edits and imported sync overrides keyed by referenceCode.
 * Blank/null fields never overwrite existing stored values during save or import.
 */
@Entity(tableName = "work_entries")
data class WorkEntryEntity(
    @PrimaryKey val referenceCode: String,
    val title: String? = null,
    val year: Int? = null,
    val medium: String? = null,
    val dimensions: String? = null,
    val price: Double? = null,
    val catalogNumber: Int? = null,
    val description: String? = null,
    val updatedAtMillis: Long = System.currentTimeMillis(),
) {
    fun hasAnyField(): Boolean =
        !title.isNullOrBlank() ||
            year != null ||
            !medium.isNullOrBlank() ||
            !dimensions.isNullOrBlank() ||
            price != null ||
            catalogNumber != null ||
            !description.isNullOrBlank()
}
