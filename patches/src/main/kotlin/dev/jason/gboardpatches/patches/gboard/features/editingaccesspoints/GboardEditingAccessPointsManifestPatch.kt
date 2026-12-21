package dev.jason.gboardpatches.patches.gboard.features.editingaccesspoints

import app.morphe.patcher.patch.resourcePatch
import dev.jason.gboardpatches.patches.gboard.shared.childElements
import dev.jason.gboardpatches.patches.gboard.shared.manifestAndroidAttribute
import dev.jason.gboardpatches.patches.gboard.shared.setManifestAndroidAttribute
import dev.jason.gboardpatches.patches.shared.Constants.COMPATIBILITY_GBOARD
import org.w3c.dom.Document
import org.w3c.dom.Element

/**
 * Package visibility for the Passwords button: the autofill services (to read their settings
 * screen) and Samsung Pass, so the button can find a screen that exists instead of guessing.
 */
internal val gboardEditingAccessPointsManifestPatch = resourcePatch(
    description = "宣告 Toolbar Editing Buttons 密碼按鈕所需的自動填入服務與 Samsung Pass package visibility。",
) {
    compatibleWith(COMPATIBILITY_GBOARD)

    finalize {
        document("AndroidManifest.xml").use(::applyGboardEditingAccessPointsManifest)
    }
}

internal fun applyGboardEditingAccessPointsManifest(document: Document) {
    val manifest = document.documentElement
    val queries = manifest.childElements("queries").firstOrNull()
        ?: document.createElement("queries").also { created ->
            val application = manifest.childElements("application").firstOrNull()
            if (application == null) {
                manifest.appendChild(created)
            } else {
                manifest.insertBefore(created, application)
            }
        }
    val intent = queries.childElements("intent").firstOrNull { candidate ->
        candidate.childElements("action").any {
            it.manifestAndroidAttribute("name") == AUTOFILL_SERVICE_ACTION
        }
    } ?: document.createElement("intent").also(queries::appendChild)
    if (intent.childElements("action").none {
            it.manifestAndroidAttribute("name") == AUTOFILL_SERVICE_ACTION
        }) {
        document.createElement("action").also(intent::appendChild)
            .setManifestAndroidAttribute("name", AUTOFILL_SERVICE_ACTION)
    }
    PASSWORD_MANAGER_PACKAGES.forEach { name -> ensurePackageQuery(document, queries, name) }
}

private fun ensurePackageQuery(document: Document, queries: Element, name: String) {
    if (queries.childElements("package").any { it.manifestAndroidAttribute("name") == name }) {
        return
    }
    document.createElement("package").also(queries::appendChild)
        .setManifestAndroidAttribute("name", name)
}

internal const val AUTOFILL_SERVICE_ACTION = "android.service.autofill.AutofillService"
internal val PASSWORD_MANAGER_PACKAGES = listOf(
    "com.samsung.android.samsungpass",
    "com.samsung.android.samsungpassautofill",
)
