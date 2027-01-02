@file:Suppress("ktlint:standard:package-name")

package com.sentaroh.android.SMBSync2.compose

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.markdownj.MarkdownProcessor
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class LocalDocumentPolicyTest {
    @Test
    fun offlinePolicyPrecedesMarkdownAndKeepsInlineStyling() {
        val body =
            File("src/androidTest/assets/local_document_probe.md").inputStream().use {
                MarkdownProcessor().markdown(false, it)
            }
        assertTrue(body.contains("href=\"https://127.0.0.1:47171/link\""))
        assertTrue(body.contains("src=\"https://127.0.0.1:47171/image.png\""))
        assertTrue(body.contains("<strong>Phase71 local text</strong>"))
        val html = wrapLocalDocumentHtml(body, 0x123456, 0x654321)
        val head = html.substringBefore("</head>")
        assertTrue(head.contains("http-equiv=\"Content-Security-Policy\""))
        assertTrue(head.contains("content=\"default-src 'none'; style-src 'unsafe-inline'; base-uri 'none'; form-action 'none'\""))
        assertTrue(head.contains("background:#654321;color:#123456"))
        assertTrue(html.substringAfter("<body>").startsWith(body))
    }

    @Test
    fun privateFilesHaveNoGrantProviderOrAutomaticBackup() {
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val parser = factory.newDocumentBuilder()
        val manifest = parser.parse(File("src/main/AndroidManifest.xml"))
        val app = manifest.getElementsByTagName("application").item(0) as Element
        val android = "http://schemas.android.com/apk/res/android"
        assertEquals("false", app.getAttributeNS(android, "allowBackup"))
        assertEquals("@xml/data_extraction_rules", app.getAttributeNS(android, "dataExtractionRules"))
        val rules = parser.parse(File("src/main/res/xml/data_extraction_rules.xml"))
        for (mode in listOf("cloud-backup", "device-transfer")) {
            val section = rules.getElementsByTagName(mode).item(0) as Element
            val exclusions = section.getElementsByTagName("exclude")
            val domains =
                (0 until exclusions.length)
                    .map { exclusions.item(it) as Element }
                    .filter { it.getAttribute("path") == "." }
                    .map { it.getAttribute("domain") }
            assertTrue(mode, domains.containsAll(listOf("file", "sharedpref")))
        }
        val providers = app.getElementsByTagName("provider")
        for (i in 0 until providers.length) {
            val provider = providers.item(i) as Element
            assertFalse(provider.getAttributeNS(android, "name").endsWith(".FileProvider"))
            assertFalse(provider.getAttributeNS(android, "grantUriPermissions") == "true")
        }
        assertFalse(File("src/main/res/xml/file_provider_paths.xml").exists())
    }
}
