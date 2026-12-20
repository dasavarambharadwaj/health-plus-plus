package io.github.dasavarambharadwaj.healthplusplus.healthdata

import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthFeatureFlag
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionCatalog
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionGroup
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionState
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HealthPermissionCatalogTest {

    @Test
    fun recordTypeCodesCoverAll42RecordTypesWithUniquePermanentCodes() {
        assertEquals(42, RecordTypeCode.entries.size)
        val codes = RecordTypeCode.entries.map(RecordTypeCode::code)
        assertEquals(42, codes.toSet().size)
        assertEquals((1..42).toSet(), codes.toSet())
        for (entry in RecordTypeCode.entries) {
            assertEquals(entry, RecordTypeCode.fromCode(entry.code))
            assertTrue(
                "Record permission must start with READ_: ${entry.permissionName}",
                entry.permissionName.startsWith(HealthPermissionCatalog.READ_PREFIX),
            )
            assertTrue(
                "Record permission must exist in catalog: ${entry.permissionName}",
                entry.permissionName in HealthPermissionCatalog.recordPermissions,
            )
        }
    }

    @Test
    fun catalogContainsOnlyReadNonFhirPermissions() {
        assertEquals(39, HealthPermissionCatalog.recordPermissions.size)
        assertEquals(3, HealthPermissionCatalog.specialAccessPermissions.size)
        assertEquals(42, HealthPermissionCatalog.allPermissions.size)

        for (permission in HealthPermissionCatalog.allPermissions) {
            assertTrue("Must start with READ_: $permission", permission.startsWith(HealthPermissionCatalog.READ_PREFIX))
            assertFalse("Write permission forbidden: $permission", permission.contains("WRITE_"))
            assertFalse("FHIR medical permission deferred to E09: $permission", permission.contains("READ_MEDICAL_DATA_"))
        }
    }

    @Test
    fun requestablePermissionsOmitUnavailableFeatureFlaggedPermissions() {
        val features = mapOf(
            HealthFeatureFlag.ACTIVITY_INTENSITY to false,
            HealthFeatureFlag.PLANNED_EXERCISE to true,
            HealthFeatureFlag.READ_HEALTH_DATA_IN_BACKGROUND to false,
            HealthFeatureFlag.READ_HEALTH_DATA_HISTORY to false,
            HealthFeatureFlag.MINDFULNESS_SESSION to true,
            HealthFeatureFlag.SKIN_TEMPERATURE to false,
        )

        val activityPermissions = HealthPermissionCatalog.requestablePermissionsFor(
            group = HealthPermissionGroup.ACTIVITY_AND_WORKOUTS,
            featureAvailability = features,
        )
        assertFalse("android.permission.health.READ_ACTIVITY_INTENSITY" in activityPermissions)
        assertTrue("android.permission.health.READ_PLANNED_EXERCISE" in activityPermissions)
        assertTrue("android.permission.health.READ_STEPS" in activityPermissions)

        assertTrue(
            HealthPermissionCatalog.requestablePermissionsFor(
                group = HealthPermissionGroup.BACKGROUND_ACCESS,
                featureAvailability = features,
            ).isEmpty(),
        )
        assertTrue(
            HealthPermissionCatalog.requestablePermissionsFor(
                group = HealthPermissionGroup.HISTORY_ACCESS,
                featureAvailability = features,
            ).isEmpty(),
        )
        // Exercise routes are always manual inside Health Connect settings.
        assertTrue(
            HealthPermissionCatalog.requestablePermissionsFor(
                group = HealthPermissionGroup.EXERCISE_ROUTES,
                featureAvailability = features,
            ).isEmpty(),
        )

        val allRecords = HealthPermissionCatalog.allRequestableRecordPermissions(features)
        assertFalse("android.permission.health.READ_ACTIVITY_INTENSITY" in allRecords)
        assertFalse("android.permission.health.READ_SKIN_TEMPERATURE" in allRecords)
        assertTrue("android.permission.health.READ_MINDFULNESS" in allRecords)
    }

    @Test
    fun resolveAllStatesMarksGrantedDeniedAndUnavailableAccurately() {
        val features = mapOf(
            HealthFeatureFlag.ACTIVITY_INTENSITY to false,
            HealthFeatureFlag.READ_HEALTH_DATA_IN_BACKGROUND to false,
            HealthFeatureFlag.READ_HEALTH_DATA_HISTORY to true,
            HealthFeatureFlag.PLANNED_EXERCISE to true,
            HealthFeatureFlag.MINDFULNESS_SESSION to true,
            HealthFeatureFlag.SKIN_TEMPERATURE to true,
        )
        val granted = setOf("android.permission.health.READ_STEPS")

        val entries = HealthPermissionCatalog.resolveAllStates(
            grantedPermissions = granted,
            featureAvailability = features,
        ).associate { it.definition.permission to it.state }

        assertEquals(HealthPermissionState.GRANTED, entries["android.permission.health.READ_STEPS"])
        assertEquals(HealthPermissionState.DENIED, entries["android.permission.health.READ_HEART_RATE"])
        assertEquals(HealthPermissionState.DENIED, entries[HealthPermissionCatalog.PERMISSION_READ_HEALTH_DATA_HISTORY])
        assertEquals(HealthPermissionState.UNAVAILABLE, entries["android.permission.health.READ_ACTIVITY_INTENSITY"])
        assertEquals(
            HealthPermissionState.UNAVAILABLE,
            entries[HealthPermissionCatalog.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND],
        )
    }

    @Test
    fun missingFeatureKeysResolveToUnavailableConsistentWithRequestablePermissions() {
        val entries = HealthPermissionCatalog.resolveAllStates(
            grantedPermissions = setOf(
                "android.permission.health.READ_ACTIVITY_INTENSITY",
                HealthPermissionCatalog.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND,
                HealthPermissionCatalog.PERMISSION_READ_HEALTH_DATA_HISTORY,
            ),
            featureAvailability = emptyMap(),
        ).associate { it.definition.permission to it.state }

        assertEquals(
            HealthPermissionState.UNAVAILABLE,
            entries["android.permission.health.READ_ACTIVITY_INTENSITY"],
        )
        assertEquals(
            HealthPermissionState.UNAVAILABLE,
            entries[HealthPermissionCatalog.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND],
        )
        assertEquals(
            HealthPermissionState.UNAVAILABLE,
            entries[HealthPermissionCatalog.PERMISSION_READ_HEALTH_DATA_HISTORY],
        )
        assertEquals(
            HealthPermissionState.UNAVAILABLE,
            entries["android.permission.health.READ_PLANNED_EXERCISE"],
        )
        assertEquals(
            HealthPermissionState.UNAVAILABLE,
            entries["android.permission.health.READ_MINDFULNESS"],
        )
        assertEquals(
            HealthPermissionState.UNAVAILABLE,
            entries["android.permission.health.READ_SKIN_TEMPERATURE"],
        )
    }
}
