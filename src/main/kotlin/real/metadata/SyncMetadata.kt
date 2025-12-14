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
                "IN_PROGRESS" -> MetadataStatus.IN_PROGRESS
                "SUCCESS" -> MetadataStatus.SUCCESS
                "ERROR" -> MetadataStatus.ERROR
                "EXPIRED" -> MetadataStatus.EXPIRED
                "NEVER_RUN" -> MetadataStatus.NEVER_RUN
                else -> null
            }
        }
    }
}