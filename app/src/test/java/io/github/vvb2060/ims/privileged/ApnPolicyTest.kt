package io.github.vvb2060.ims.privileged

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ApnPolicyTest {
    @Test
    fun stripsImsFromDataApnTypesAndDeduplicates() {
        assertEquals("default,supl", sanitizeDataApnType("default, supl, ims"))
        assertEquals("default,supl,hipri", sanitizeDataApnType("default, SUPL, IMS, hipri, supl"))
        assertEquals("default,supl", sanitizeDataApnType("ims"))
        assertEquals("default,supl", sanitizeDataApnType("  "))
    }

    @Test
    fun repairsExistingUserEditedDataApnInPlaceAndKeepsBuiltInImsApn() {
        val existingRows = listOf(
            ExistingApnRow(id = 6L, apn = "3gnet", type = "default,supl,ims", edited = 1, carrierEnabled = 1, subId = 3),
            ExistingApnRow(id = 7L, apn = "3gnet", type = "default,supl", edited = 0, carrierEnabled = 1, subId = -1),
            ExistingApnRow(id = 12L, apn = "ims", type = "ims", edited = 0, carrierEnabled = 1, subId = -1),
        )

        val plan = planApnApply(
            subId = 3,
            requestedApn = "3gnet",
            requestedType = "default,supl",
            existingRows = existingRows,
        )

        assertEquals("3gnet", plan.targetApn)
        assertEquals("default,supl", plan.targetType)
        assertFalse(plan.isPureImsApn)
        assertEquals(6L, plan.updateExistingId)
        assertTrue(plan.setAsPreferred)
        assertTrue(plan.cleanupActions.isEmpty())
        assertFalse(plan.shouldCreateDedicatedImsApn)
    }

    @Test
    fun cleansOtherPollutedUserDataRowsWithoutTouchingUneditedRows() {
        val existingRows = listOf(
            ExistingApnRow(id = 6L, apn = "3gnet", type = "default,supl", edited = 1, carrierEnabled = 1, subId = 3),
            ExistingApnRow(id = 8L, apn = "3gwap", type = "default,mms,ims", edited = 1, carrierEnabled = 1, subId = 3),
            ExistingApnRow(id = 9L, apn = "custom", type = "ims", edited = 1, carrierEnabled = 1, subId = 3),
            ExistingApnRow(id = 10L, apn = "carrier_data", type = "default,ims", edited = 0, carrierEnabled = 1, subId = -1),
        )

        val plan = planApnApply(
            subId = 3,
            requestedApn = "3gnet",
            requestedType = "default,supl,ims",
            existingRows = existingRows,
        )

        assertEquals(6L, plan.updateExistingId)
        assertEquals("default,supl", plan.targetType)
        assertEquals(
            listOf(
                ApnCleanupAction(id = 8L, newType = "default,mms"),
                ApnCleanupAction(id = 9L, newType = null),
            ),
            plan.cleanupActions,
        )
        assertTrue(plan.shouldCreateDedicatedImsApn)
    }

    @Test
    fun createsDedicatedImsApnWhenMissingForCarrier() {
        val existingRows = listOf(
            ExistingApnRow(id = 7L, apn = "cmnet", type = "default,supl", edited = 0, carrierEnabled = 1, subId = -1),
        )

        val plan = planApnApply(
            subId = 2,
            requestedApn = "cmnet",
            requestedType = "default,supl",
            existingRows = existingRows,
        )

        assertNull(plan.updateExistingId)
        assertTrue(plan.setAsPreferred)
        assertTrue(plan.shouldCreateDedicatedImsApn)
    }

    @Test
    fun handlesPureImsApnWithoutStrippingOrSettingPreferred() {
        val existingRows = listOf(
            ExistingApnRow(id = 15L, apn = "ims", type = "ims", edited = 1, carrierEnabled = 1, subId = 3),
        )

        val plan = planApnApply(
            subId = 3,
            requestedApn = "ims",
            requestedType = "ims",
            existingRows = existingRows,
        )

        assertTrue(plan.isPureImsApn)
        assertEquals("ims", plan.targetApn)
        assertEquals("ims", plan.targetType)
        assertEquals(15L, plan.updateExistingId)
        assertFalse(plan.setAsPreferred)
        assertFalse(plan.shouldCreateDedicatedImsApn)
    }
}
