package com.ruitzei.blocklist.data.model

import java.time.Instant

data class SyncMetadata(
    val id: Int = 1,
    val eTag: String? = null,
    val updatedAt: Instant? = null,
    val lastSuccessfulSync: Instant? = null,
    val consecutiveFailures: Int = 0,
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