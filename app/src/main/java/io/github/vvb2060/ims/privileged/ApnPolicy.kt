package io.github.vvb2060.ims.privileged

import java.util.Locale

internal const val DEFAULT_DATA_APN_TYPE = "default,supl"
internal const val IMS_APN_NAME = "IMS"
internal const val IMS_APN_VALUE = "ims"
internal const val IMS_APN_TYPE = "ims"

private const val APN_EDITED_USER = 1
private const val APN_EDITED_USER_DELETED = 2
private const val APN_EDITED_CARRIER_DELETED = 5

internal data class ExistingApnRow(
    val id: Long,
    val apn: String,
    val type: String,
    val edited: Int,
    val carrierEnabled: Int,
    val subId: Int,
)

internal data class ApnCleanupAction(
    val id: Long,
    val newType: String?,
)

internal data class ApnApplyPlan(
    val targetApn: String,
    val targetType: String,
    val isPureImsApn: Boolean,
    val updateExistingId: Long?,
    val setAsPreferred: Boolean,
    val cleanupActions: List<ApnCleanupAction>,
    val shouldCreateDedicatedImsApn: Boolean,
)

internal fun parseApnTypeTokens(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    val result = linkedSetOf<String>()
    raw.split(',').forEach { part ->
        val token = part.trim().lowercase(Locale.US)
        if (token.isNotBlank()) {
            result.add(token)
        }
    }
    return result.toList()
}

internal fun sanitizeDataApnType(raw: String?): String {
    val cleaned = parseApnTypeTokens(raw).filter { it != IMS_APN_TYPE }
    return if (cleaned.isEmpty()) DEFAULT_DATA_APN_TYPE else cleaned.joinToString(",")
}

internal fun planApnApply(
    subId: Int,
    requestedApn: String,
    requestedType: String,
    existingRows: List<ExistingApnRow>,
): ApnApplyPlan {
    val normalizedApn = requestedApn.trim()
    val requestedTokens = parseApnTypeTokens(requestedType)
    val activeRows = existingRows.filter { row ->
        row.carrierEnabled == 1 &&
            row.edited != APN_EDITED_USER_DELETED &&
            row.edited != APN_EDITED_CARRIER_DELETED
    }

    val isPureImsApn = normalizedApn.equals(IMS_APN_VALUE, ignoreCase = true) &&
        (requestedTokens.isEmpty() || requestedTokens == listOf(IMS_APN_TYPE))

    if (isPureImsApn) {
        val existingImsId = activeRows
            .filter { row ->
                row.edited == APN_EDITED_USER &&
                    row.apn.equals(IMS_APN_VALUE, ignoreCase = true) &&
                    parseApnTypeTokens(row.type).contains(IMS_APN_TYPE)
            }
            .sortedWith(
                compareByDescending<ExistingApnRow> { it.subId == subId }
                    .thenBy { it.id }
            )
            .firstOrNull()
            ?.id

        return ApnApplyPlan(
            targetApn = IMS_APN_VALUE,
            targetType = IMS_APN_TYPE,
            isPureImsApn = true,
            updateExistingId = existingImsId,
            setAsPreferred = false,
            cleanupActions = emptyList(),
            shouldCreateDedicatedImsApn = false,
        )
    }

    val targetType = sanitizeDataApnType(requestedType)
    val targetTypeTokens = parseApnTypeTokens(targetType)
    val matchingUserRows = activeRows.filter { row ->
        row.edited == APN_EDITED_USER &&
            row.apn.equals(normalizedApn, ignoreCase = true)
    }
    val updateExistingId = matchingUserRows
        .sortedWith(
            compareByDescending<ExistingApnRow> { it.subId == subId && parseApnTypeTokens(it.type) == targetTypeTokens }
                .thenByDescending { it.subId == subId }
                .thenByDescending { parseApnTypeTokens(it.type) == targetTypeTokens }
                .thenByDescending { it.subId < 0 }
                .thenBy { it.id }
        )
        .firstOrNull()
        ?.id

    val cleanupActions = activeRows
        .filter { row ->
            row.edited == APN_EDITED_USER &&
                row.id != updateExistingId &&
                !row.apn.equals(IMS_APN_VALUE, ignoreCase = true) &&
                parseApnTypeTokens(row.type).contains(IMS_APN_TYPE)
        }
        .map { row ->
            val remaining = parseApnTypeTokens(row.type).filter { it != IMS_APN_TYPE }
            ApnCleanupAction(
                id = row.id,
                newType = remaining.takeIf { it.isNotEmpty() }?.joinToString(","),
            )
        }

    val hasDedicatedImsApn = activeRows.any { row ->
        row.apn.equals(IMS_APN_VALUE, ignoreCase = true) &&
            parseApnTypeTokens(row.type).contains(IMS_APN_TYPE)
    }

    return ApnApplyPlan(
        targetApn = normalizedApn,
        targetType = targetType,
        isPureImsApn = false,
        updateExistingId = updateExistingId,
        setAsPreferred = true,
        cleanupActions = cleanupActions,
        shouldCreateDedicatedImsApn = !hasDedicatedImsApn,
    )
}
