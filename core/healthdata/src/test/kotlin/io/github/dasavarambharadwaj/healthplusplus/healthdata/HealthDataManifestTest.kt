package io.github.dasavarambharadwaj.healthplusplus.healthdata

import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class HealthDataManifestTest {

    private fun findManifestFile(): File {
        val candidates = listOf(
            File("src/main/AndroidManifest.xml"),
            File("core/healthdata/src/main/AndroidManifest.xml"),
        )
        return candidates.firstOrNull(File::exists)
            ?: error("Could not locate core/healthdata/src/main/AndroidManifest.xml from ${File(".").absolutePath}")
    }

    @Test
    fun manifestDeclaresQueriesAndExactReadOnlyPermissions() {
        val doc = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
        }.newDocumentBuilder().parse(findManifestFile())

        val androidNs = "http://schemas.android.com/apk/res/android"
        val packages = doc.getElementsByTagName("package")
        val queriedPackages = (0 until packages.length).map { index ->
            (packages.item(index) as Element).getAttributeNS(androidNs, "name")
        }
        assertTrue(
            "Must query com.google.android.apps.healthdata",
            "com.google.android.apps.healthdata" in queriedPackages,
        )

        val usesPermissions = doc.getElementsByTagName("uses-permission")
        val declared = (0 until usesPermissions.length).map { index ->
            (usesPermissions.item(index) as Element).getAttributeNS(androidNs, "name")
        }
        assertEquals("Duplicate permissions declared in manifest", declared.size, declared.toSet().size)

        val forbidden = setOf(
            "android.permission.INTERNET",
            "android.permission.ACCESS_NETWORK_STATE",
            "android.permission.ACCESS_WIFI_STATE",
        )
        for (name in declared) {
            assertFalse("Forbidden network permission in :core:healthdata: $name", name in forbidden)
            assertTrue("Only android.permission.health.READ_* allowed: $name", name.startsWith(HealthPermissionCatalog.READ_PREFIX))
            assertFalse("Write permission forbidden: $name", name.contains("WRITE_"))
            assertFalse("Medical/FHIR permission deferred to E09: $name", name.contains("READ_MEDICAL_DATA_"))
        }
        assertEquals(HealthPermissionCatalog.allPermissions, declared.toSet())
    }
}
