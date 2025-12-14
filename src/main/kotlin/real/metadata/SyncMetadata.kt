package com.ruitzei.real.metadata

import java.time.Instant

data class SyncMetadata(
    val id: Int,
    val eTag: String?,
    val updatedAt: Instant?,
    val status: MetadataStatus
)

enum class MetadataStatus {
    NEVER_RUN,
    IN_PROGRESS,
    SUCCESS,
    ERROR,
    EXPIRED;

    companion object {
        fun fromString(value: String?): MetadataStatus? {
            return when (value) {
                "IN_PROGRESS" -> IN_PROGRESS
                "SUCCESS" -> SUCCESS
                "ERROR" -> ERROR
                "EXPIRED" -> EXPIRED
                "NEVER_RUN" -> NEVER_RUN
                else -> null
            }
        }
    }
}