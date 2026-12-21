package dev.jason.gboardpatches.patches.gboard.features.editingaccesspoints

import dev.jason.gboardpatches.patches.gboard.shared.ANDROID_NS
import java.io.ByteArrayInputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Test
import org.w3c.dom.Document
import org.w3c.dom.Element

class GboardEditingAccessPointsManifestPatchTest {
    @Test
    fun `adds autofill service and Samsung Pass visibility once to the existing queries`() {
        val manifest = parse(
            "<manifest xmlns:android=\"$ANDROID_NS\" package=\"x\">" +
                "<queries><package android:name=\"com.google.android.as\"/></queries>" +
                "<application/></manifest>",
        )

        applyGboardEditingAccessPointsManifest(manifest)
        applyGboardEditingAccessPointsManifest(manifest)

        val queries = elements(manifest, "queries")
        assertEquals(1, queries.size)
        assertEquals(
            listOf("com.google.android.as") + PASSWORD_MANAGER_PACKAGES,
            elements(manifest, "package").map { it.getAttributeNS(ANDROID_NS, "name") },
        )
        assertEquals(
            listOf(AUTOFILL_SERVICE_ACTION),
            elements(manifest, "action").map { it.getAttributeNS(ANDROID_NS, "name") },
        )
    }

    @Test
    fun `creates queries before the application when the manifest has none`() {
        val manifest = parse(
            "<manifest xmlns:android=\"$ANDROID_NS\" package=\"x\"><application/></manifest>",
        )

        applyGboardEditingAccessPointsManifest(manifest)

        val children = (0 until manifest.documentElement.childNodes.length)
            .map { manifest.documentElement.childNodes.item(it) }
            .filterIsInstance<Element>()
            .map { it.tagName }
        assertEquals(listOf("queries", "application"), children)
    }

    private fun elements(document: Document, tag: String): List<Element> {
        val nodes = document.getElementsByTagName(tag)
        return (0 until nodes.length).map { nodes.item(it) as Element }
    }

    private fun parse(xml: String): Document = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = true
    }.newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
}
