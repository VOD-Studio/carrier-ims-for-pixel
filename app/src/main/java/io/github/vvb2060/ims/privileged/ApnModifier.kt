package io.github.vvb2060.ims.privileged

import android.app.Activity
import android.app.IActivityManager
import android.app.Instrumentation
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.os.ServiceManager
import android.provider.Telephony
import android.system.Os
import android.util.Log
import rikka.shizuku.ShizukuBinderWrapper

class ApnModifier : Instrumentation() {
    companion object {
        private const val TAG = "ApnModifier"
        private val APN_URI: Uri = Telephony.Carriers.CONTENT_URI
        private const val PREFER_APN_URI_PREFIX = "content://telephony/carriers/preferapn/subId/"

        const val BUNDLE_SELECT_SIM_ID = "select_sim_id"
        const val BUNDLE_NAME = "name"
        const val BUNDLE_APN = "apn"
        const val BUNDLE_TYPE = "type"
        const val BUNDLE_MCC = "mcc"
        const val BUNDLE_MNC = "mnc"
        const val BUNDLE_RESULT = "result"
        const val BUNDLE_RESULT_MSG = "result_msg"
    }

    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        val result = Bundle()
        if (arguments == null) {
            result.putBoolean(BUNDLE_RESULT, false)
            result.putString(BUNDLE_RESULT_MSG, "missing arguments")
            finish(Activity.RESULT_OK, result)
            return
        }
        if (!waitForShizukuBinderReady()) {
            result.putBoolean(BUNDLE_RESULT, false)
            result.putString(BUNDLE_RESULT_MSG, "shizuku binder is not ready")
            finish(Activity.RESULT_OK, result)
            return
        }

        val binder = ServiceManager.getService(Context.ACTIVITY_SERVICE)
        val am = IActivityManager.Stub.asInterface(ShizukuBinderWrapper(binder))
        var delegated = false
        try {
            am.startDelegateShellPermissionIdentity(Os.getuid(), null)
            delegated = true
            applyApn(arguments)
            result.putBoolean(BUNDLE_RESULT, true)
        } catch (t: Throwable) {
            Log.e(TAG, "apply apn failed", t)
            result.putBoolean(BUNDLE_RESULT, false)
            result.putString(BUNDLE_RESULT_MSG, t.message ?: t.javaClass.simpleName)
        } finally {
            if (delegated) {
                runCatching { am.stopDelegateShellPermissionIdentityCompat() }
                    .onFailure { Log.w(TAG, "stop delegate shell identity failed", it) }
            }
        }
        finish(Activity.RESULT_OK, result)
    }

    private fun applyApn(arguments: Bundle) {
        val subId = arguments.getInt(BUNDLE_SELECT_SIM_ID, -1)
        val name = arguments.getString(BUNDLE_NAME).orEmpty().trim()
        val apn = arguments.getString(BUNDLE_APN).orEmpty().trim()
        val rawType = arguments.getString(BUNDLE_TYPE).orEmpty().trim().ifBlank { DEFAULT_DATA_APN_TYPE }
        val mcc = arguments.getString(BUNDLE_MCC).orEmpty().filter { it.isDigit() }.take(3)
        val mnc = arguments.getString(BUNDLE_MNC).orEmpty().filter { it.isDigit() }.take(3)
        require(subId >= 0) { "invalid subId" }
        require(name.isNotBlank()) { "APN name is blank" }
        require(apn.isNotBlank()) { "APN is blank" }
        require(mcc.length == 3) { "MCC must be 3 digits" }
        require(mnc.length in 2..3) { "MNC must be 2 or 3 digits" }

        val numeric = mcc + mnc
        val existingRows = queryExistingApnRows(numeric)
        val plan = planApnApply(
            subId = subId,
            requestedApn = apn,
            requestedType = rawType,
            existingRows = existingRows,
        )

        val values = buildApnValues(
            name = name,
            apn = plan.targetApn,
            type = plan.targetType,
            mcc = mcc,
            mnc = mnc,
            numeric = numeric,
            subId = subId,
        )

        val apnId = if (plan.updateExistingId != null) {
            val updated = context.contentResolver.update(
                Uri.withAppendedPath(APN_URI, plan.updateExistingId.toString()),
                values,
                null,
                null
            )
            if (updated <= 0) {
                throw IllegalStateException("update APN failed")
            }
            plan.updateExistingId
        } else {
            val inserted = context.contentResolver.insert(APN_URI, values)
                ?: throw IllegalStateException("insert APN failed")
            inserted.lastPathSegment?.toLongOrNull()
                ?: throw IllegalStateException("invalid APN id: $inserted")
        }

        plan.cleanupActions.forEach { cleanup ->
            val cleanupValues = ContentValues().apply {
                if (cleanup.newType != null) {
                    put("type", cleanup.newType)
                } else {
                    put("carrier_enabled", 0)
                }
            }
            runCatching {
                val updated = context.contentResolver.update(
                    Uri.withAppendedPath(APN_URI, cleanup.id.toString()),
                    cleanupValues,
                    null,
                    null
                )
                Log.i(
                    TAG,
                    "cleaned polluted IMS type on APN id=${cleanup.id} updated=$updated newType=${cleanup.newType}"
                )
            }.onFailure { error ->
                Log.w(TAG, "cleanup polluted APN id=${cleanup.id} failed", error)
            }
        }

        if (plan.shouldCreateDedicatedImsApn) {
            val imsValues = buildApnValues(
                name = IMS_APN_NAME,
                apn = IMS_APN_VALUE,
                type = IMS_APN_TYPE,
                mcc = mcc,
                mnc = mnc,
                numeric = numeric,
                subId = subId,
            )
            runCatching {
                val inserted = context.contentResolver.insert(APN_URI, imsValues)
                Log.i(TAG, "inserted dedicated IMS APN for subId=$subId uri=$inserted")
            }.onFailure { error ->
                Log.w(TAG, "insert dedicated IMS APN failed for subId=$subId", error)
            }
        }

        if (plan.setAsPreferred) {
            val preferValues = ContentValues().apply {
                put("apn_id", apnId)
            }
            val preferredUpdated = context.contentResolver.update(
                Uri.parse("$PREFER_APN_URI_PREFIX$subId"),
                preferValues,
                null,
                null
            )
            if (preferredUpdated <= 0) {
                throw IllegalStateException("set preferred APN failed")
            }
        }
        Log.i(
            TAG,
            "APN applied for subId=$subId id=$apnId name=$name apn=${plan.targetApn} type=${plan.targetType} preferred=${plan.setAsPreferred}"
        )
    }

    private fun buildApnValues(
        name: String,
        apn: String,
        type: String,
        mcc: String,
        mnc: String,
        numeric: String,
        subId: Int,
    ): ContentValues {
        return ContentValues().apply {
            put("name", name)
            put("apn", apn)
            put("type", type)
            put("mcc", mcc)
            put("mnc", mnc)
            put("numeric", numeric)
            put("protocol", "IPV4V6")
            put("roaming_protocol", "IPV4V6")
            put("carrier_enabled", 1)
            put("edited", 1)
            put("sub_id", subId)
        }
    }

    private fun queryExistingApnRows(numeric: String): List<ExistingApnRow> {
        val rows = mutableListOf<ExistingApnRow>()
        val projection = arrayOf("_id", "apn", "type", "edited", "carrier_enabled", "sub_id")
        val queried = runCatching {
            context.contentResolver.query(
                APN_URI,
                projection,
                "numeric=?",
                arrayOf(numeric),
                null
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    rows.add(
                        ExistingApnRow(
                            id = cursor.getLong(0),
                            apn = cursor.getString(1).orEmpty(),
                            type = cursor.getString(2).orEmpty(),
                            edited = if (cursor.isNull(3)) 0 else cursor.getInt(3),
                            carrierEnabled = if (cursor.isNull(4)) 1 else cursor.getInt(4),
                            subId = if (cursor.isNull(5)) -1 else cursor.getInt(5),
                        )
                    )
                }
            }
        }
        if (queried.isFailure) {
            Log.w(TAG, "queryExistingApnRows with sub_id failed, fallback without sub_id", queried.exceptionOrNull())
            runCatching {
                context.contentResolver.query(
                    APN_URI,
                    arrayOf("_id", "apn", "type", "edited", "carrier_enabled"),
                    "numeric=?",
                    arrayOf(numeric),
                    null
                )?.use { cursor ->
                    while (cursor.moveToNext()) {
                        rows.add(
                            ExistingApnRow(
                                id = cursor.getLong(0),
                                apn = cursor.getString(1).orEmpty(),
                                type = cursor.getString(2).orEmpty(),
                                edited = if (cursor.isNull(3)) 0 else cursor.getInt(3),
                                carrierEnabled = if (cursor.isNull(4)) 1 else cursor.getInt(4),
                                subId = -1,
                            )
                        )
                    }
                }
            }.onFailure { error ->
                Log.w(TAG, "queryExistingApnRows fallback failed", error)
            }
        }
        return rows
    }
}
