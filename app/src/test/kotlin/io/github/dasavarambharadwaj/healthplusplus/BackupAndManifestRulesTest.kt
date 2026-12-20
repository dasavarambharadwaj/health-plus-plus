package io.github.dasavarambharadwaj.healthplusplus

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class BackupAndManifestRulesTest {

    private val androidNs = "http://schemas.android.com/apk/res/android"
    private val toolsNs = "http://schemas.android.com/tools"

    private fun appDir(): File {
        val candidates = listOf(File("."), File("app"))
        return candidates.firstOrNull { File(it, "src/main/AndroidManifest.xml").exists() }
            ?: error("Could not locate app directory from ${File(".").absolutePath}")
    }

    private fun parseXml(relativePath: String) = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = true
    }.newDocumentBuilder().parse(File(appDir(), relativePath))

    @Test
    fun appManifestEnforcesOfflineGuardsNoBackupAndRationaleHandlers() {
        val doc = parseXml("src/main/AndroidManifest.xml")

        val removedPermissions = mutableSetOf<String>()
        val usesPermissions = doc.getElementsByTagName("uses-permission")
        for (i in 0 until usesPermissions.length) {
            val el = usesPermissions.item(i) as Element
            if (el.getAttributeNS(toolsNs, "node") == "remove") {
                removedPermissions += el.getAttributeNS(androidNs, "name")
            }
        }
        assertTrue("android.permission.INTERNET" in removedPermissions)
        assertTrue("android.permission.ACCESS_NETWORK_STATE" in removedPermissions)
        assertTrue("android.permission.ACCESS_WIFI_STATE" in removedPermissions)

        val removedFeatures = mutableSetOf<String>()
        val usesFeatures = doc.getElementsByTagName("uses-feature")
        for (i in 0 until usesFeatures.length) {
            val el = usesFeatures.item(i) as Element
            if (el.getAttributeNS(toolsNs, "node") == "remove") {
                removedFeatures += el.getAttributeNS(androidNs, "name")
            }
        }
        assertTrue("android.hardware.wifi" in removedFeatures)

        val appEl = doc.getElementsByTagName("application").item(0) as Element
        assertEquals("false", appEl.getAttributeNS(androidNs, "allowBackup"))
        assertEquals("@xml/data_extraction_rules", appEl.getAttributeNS(androidNs, "dataExtractionRules"))

        val activities = doc.getElementsByTagName("activity")
        var foundRationale = false
        for (i in 0 until activities.length) {
            val el = activities.item(i) as Element
            if (el.getAttributeNS(androidNs, "name") == ".PermissionsRationaleActivity") {
                assertEquals("true", el.getAttributeNS(androidNs, "exported"))
                foundRationale = hasAction(el, "androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE")
            }
        }
        assertTrue("PermissionsRationaleActivity with ACTION_SHOW_PERMISSIONS_RATIONALE required", foundRationale)

        val aliases = doc.getElementsByTagName("activity-alias")
        var foundAlias = false
        for (i in 0 until aliases.length) {
            val el = aliases.item(i) as Element
            if (el.getAttributeNS(androidNs, "name") == ".ViewPermissionUsageActivity") {
                assertEquals("true", el.getAttributeNS(androidNs, "exported"))
                assertEquals(".PermissionsRationaleActivity", el.getAttributeNS(androidNs, "targetActivity"))
                assertEquals(
                    "android.permission.START_VIEW_PERMISSION_USAGE",
                    el.getAttributeNS(androidNs, "permission"),
                )
                foundAlias = hasAction(el, "android.intent.action.VIEW_PERMISSION_USAGE") &&
                    hasCategory(el, "android.intent.category.HEALTH_PERMISSIONS")
            }
        }
        assertTrue("ViewPermissionUsageActivity alias required for Android 14+", foundAlias)
    }

    @Test
    fun dataExtractionRulesBlockCloudBackupAndExcludeBothDbsWithSidecarsFromTransfer() {
        val doc = parseXml("src/main/res/xml/data_extraction_rules.xml")
        val expectedDbFiles = setOf(
            "health_cache.db",
            "health_cache.db-wal",
            "health_cache.db-shm",
            "health_cache.db-journal",
            "app_state.db",
            "app_state.db-wal",
            "app_state.db-shm",
            "app_state.db-journal",
        )

        val cloudBackup = doc.getElementsByTagName("cloud-backup").item(0) as Element
        val cloudExcludes = excludedEntries(cloudBackup)
        for (domain in listOf("root", "file", "sharedpref", "external")) {
            assertTrue("cloud-backup must exclude $domain=.", (domain to ".") in cloudExcludes)
        }
        for (dbFile in expectedDbFiles) {
            assertTrue("cloud-backup must exclude database/$dbFile", ("database" to dbFile) in cloudExcludes)
        }

        val deviceTransfer = doc.getElementsByTagName("device-transfer").item(0) as Element
        val transferExcludes = excludedEntries(deviceTransfer)
        for (dbFile in expectedDbFiles) {
            assertTrue("device-transfer must exclude database/$dbFile", ("database" to dbFile) in transferExcludes)
        }
    }

    private fun excludedEntries(section: Element): Set<Pair<String, String>> {
        val excludes = section.getElementsByTagName("exclude")
        return buildSet {
            for (i in 0 until excludes.length) {
                val el = excludes.item(i) as Element
                add(el.getAttribute("domain") to el.getAttribute("path"))
            }
        }
    }

    private fun hasAction(parent: Element, expectedAction: String): Boolean {
        val actions = parent.getElementsByTagName("action")
        return (0 until actions.length).any {
            (actions.item(it) as Element).getAttributeNS(androidNs, "name") == expectedAction
        }
    }

    private fun hasCategory(parent: Element, expectedCategory: String): Boolean {
        val categories = parent.getElementsByTagName("category")
        return (0 until categories.length).any {
            (categories.item(it) as Element).getAttributeNS(androidNs, "name") == expectedCategory
        }
    }
}
