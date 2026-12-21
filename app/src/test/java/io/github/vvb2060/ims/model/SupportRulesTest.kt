package io.github.vvb2060.ims.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SupportRulesTest {
    @Test
    fun backupRestoreRequiresConfirmationWhenSimMccMncDiffers() {
        val backup = ConfigBackupSnapshot(
            id = "backup",
            name = "SIM",
            createdAtMillis = 1L,
            subId = 1,
            simTitle = "SIM",
            mcc = "460",
            mnc = "01",
            countryIso = "cn",
            featureValues = emptyMap(),
            countryMccOverride = "310",
        )

        assertFalse(SupportRules.requiresBackupMismatchConfirmation(backup, currentMcc = "460", currentMnc = "01"))
        assertTrue(SupportRules.requiresBackupMismatchConfirmation(backup, currentMcc = "310", currentMnc = "260"))
    }

    @Test
    fun suggestedApnDraftExcludesImsFromDataApn() {
        val unicom = SupportRules.buildSuggestedApnDraft("460", "01", "中国联通", "SIM 1")
        val mobile = SupportRules.buildSuggestedApnDraft("460", "00", "中国移动", "SIM 1")
        val telecom = SupportRules.buildSuggestedApnDraft("460", "11", "中国电信", "SIM 1")
        val overseas = SupportRules.buildSuggestedApnDraft("310", "380", "AT&T", "SIM 1")

        assertEquals("3gnet", unicom.apn)
        assertEquals("default,supl", unicom.type)
        assertEquals("cmnet", mobile.apn)
        assertEquals("default,supl", mobile.type)
        assertEquals("ctnet", telecom.apn)
        assertEquals("default,supl", telecom.type)
        assertEquals("internet", overseas.apn)
        assertEquals("default,supl", overseas.type)
    }

    @Test
    fun fiveGPlusIconDetectionRespectsDefaultValuesAndSaSupport() {
        assertTrue(FeatureConfigMapper.readKeys.contains("nr_advanced_sa_icon_supported_bool"))
        assertFalse(
            FeatureConfigMapper.isFiveGPlusIconEnabled(
                iconConfig = "connected_mmwave:5G,connected:5G,connected_rrc_idle:5G",
                thresholdKhz = 0,
                additionalBands = intArrayOf(),
                saIconSupported = false,
            )
        )
        assertTrue(
            FeatureConfigMapper.isFiveGPlusIconEnabled(
                iconConfig = "connected_mmwave:5G,connected:5G",
                thresholdKhz = 0,
                additionalBands = intArrayOf(),
                saIconSupported = true,
            )
        )
        assertTrue(
            FeatureConfigMapper.isFiveGPlusIconEnabled(
                iconConfig = "connected_mmwave:5G_Plus,connected:5G",
                thresholdKhz = 110_000,
                additionalBands = intArrayOf(1, 3, 8, 28, 41, 78, 79),
                saIconSupported = true,
            )
        )
    }

    @Test
    fun apnDraftMustHaveValidMccMncBeforeConfirmation() {
        val valid = ApnDraftConfig("Carrier", "internet", "default,supl", "460", "01")
        val invalid = ApnDraftConfig("Carrier", "internet", "default,supl", "460", "")

        assertNull(SupportRules.validateApnDraft(valid))
        assertNotNull(SupportRules.validateApnDraft(invalid))
    }
}
