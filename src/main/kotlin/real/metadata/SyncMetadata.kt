package com.ruitzei.real.metadata

import java.time.Instant

data class SyncMetadata(
    val id: Int = 1,
    val eTag: String? = null,
    val updatedAt: Instant? = null,              // Last attempt (success or failure)
    val lastSuccessfulSync: Instant? = null,     // NEW: Last successful sync
    val consecutiveFailures: Int = 0,            // NEW: Failure counter
    val status: MetadataStatus = MetadataStatus.NEVER_RUN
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