package com.whalesea.ideatabmanager.service

import com.whalesea.ideatabmanager.model.TabReference
import kotlin.test.Test
import kotlin.test.assertEquals

class ModuleTabClassifierTest {
    @Test
    fun `classifies open tabs by module key and preserves tab order inside each bucket`() {
        val tabs = listOf(
            reference("file:///project/app/Main.kt"),
            reference("file:///project/core/Api.kt"),
            reference("file:///project/app/ViewModel.kt"),
            reference("file:///project/core/Model.kt"),
        )

        val buckets = ModuleTabClassifier.classify(tabs, "file:///project/core/Model.kt", OTHER) { tab ->
            when {
                tab.projectRelativePath!!.startsWith("app/") -> ModuleDescriptor("app.iml", "app")
                tab.projectRelativePath!!.startsWith("core/") -> ModuleDescriptor("core.iml", "core")
                else -> null
            }
        }

        assertEquals(listOf("app", "core"), buckets.map { it.displayName })
        assertEquals(
            listOf("file:///project/app/Main.kt", "file:///project/app/ViewModel.kt"),
            buckets[0].tabs.map { it.fileUrl },
        )
        assertEquals("file:///project/app/Main.kt", buckets[0].activeFileUrl)
        assertEquals(
            listOf("file:///project/core/Api.kt", "file:///project/core/Model.kt"),
            buckets[1].tabs.map { it.fileUrl },
        )
        assertEquals("file:///project/core/Model.kt", buckets[1].activeFileUrl)
    }

    @Test
    fun `puts files without a module into the last bucket and ignores blank or duplicate URLs`() {
        val tabs = listOf(
            reference("file:///project/app/Main.kt"),
            reference("file:///external/notes.txt"),
            reference(""),
            reference("file:///project/app/Main.kt"),
        )

        val buckets = ModuleTabClassifier.classify(tabs, "file:///external/notes.txt", OTHER) { tab ->
            if (tab.fileUrl.contains("/app/")) ModuleDescriptor("app.iml", "app") else null
        }

        assertEquals(listOf("app", OTHER), buckets.map { it.displayName })
        assertEquals(1, buckets[0].tabs.size)
        assertEquals(listOf("file:///external/notes.txt"), buckets[1].tabs.map { it.fileUrl })
        assertEquals("file:///external/notes.txt", buckets[1].activeFileUrl)
    }

    @Test
    fun `disambiguates distinct modules that share a display name`() {
        val tabs = listOf(
            reference("file:///repo/a/src/A.kt"),
            reference("file:///repo/b/src/B.kt"),
        )

        val buckets = ModuleTabClassifier.classify(tabs, null, OTHER) { tab ->
            when {
                tab.fileUrl.contains("/a/") -> ModuleDescriptor("file:///repo/a/app.csproj", "app", "a")
                else -> ModuleDescriptor("file:///repo/b/app.csproj", "app", "b")
            }
        }

        assertEquals(listOf("app (a)", "app (b)"), buckets.map { it.displayName })
    }

    private fun reference(url: String): TabReference = TabReference(
        fileUrl = url,
        projectRelativePath = url.substringAfter("file:///project/").takeIf { it != url },
        lastKnownName = url.substringAfterLast('/'),
    )

    private companion object {
        const val OTHER = "Other Files"
    }
}
