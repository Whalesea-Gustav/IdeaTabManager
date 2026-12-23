package com.whalesea.ideatabmanager

import com.intellij.openapi.project.Project
import com.intellij.util.messages.MessageBus
import com.whalesea.ideatabmanager.model.TabGroupState
import com.whalesea.ideatabmanager.model.TabGroupRecord
import com.whalesea.ideatabmanager.model.TabReference
import com.whalesea.ideatabmanager.service.ModuleTabBucket
import com.whalesea.ideatabmanager.service.TabGroupChangeListener
import com.whalesea.ideatabmanager.service.TabGroupProjectState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import java.lang.reflect.Proxy

class TabGroupProjectStateTest {
    @Test
    fun `new project state starts at the first schema version`() {
        assertEquals(1, TabGroupState().schemaVersion)
    }

    @Test
    fun `creating a group records an undo snapshot of the previous group state`() {
        val state = newState()

        state.createGroup("Feature")
        val undo = state.takeUndoOperation()

        assertEquals(true, undo is com.whalesea.ideatabmanager.service.TabGroupUndoOperation.Groups)
        val snapshot = (undo as com.whalesea.ideatabmanager.service.TabGroupUndoOperation.Groups).state
        state.restoreGroups(snapshot)

        assertEquals(emptyList(), state.groups())
    }

    @Test
    fun `a group deduplicates URLs but files can belong to multiple groups`() {
        val state = newState()
        val shared = reference("file:///project/CommonTypes.h")
        val combat = state.createGroup("Combat", "red", listOf(shared, shared.copy()), shared.fileUrl)
        val inventory = state.createGroup("Inventory", "green", listOf(shared), shared.fileUrl)

        assertEquals(1, combat.tabs.size)
        assertEquals(1, inventory.tabs.size)
        assertEquals(2, state.groups().size)
    }

    @Test
    fun `removing the active file selects the next group file`() {
        val state = newState()
        val first = reference("file:///project/A.kt")
        val second = reference("file:///project/B.kt")
        val group = state.createGroup("Feature", "blue", listOf(first, second), first.fileUrl)

        val updated = state.removeTabFromGroup(group.id, first.fileUrl)

        assertEquals(listOf(second.fileUrl), updated?.tabs?.map { it.fileUrl })
        assertEquals(second.fileUrl, updated?.activeFileUrl)
    }

    @Test
    fun `service exposes defensive copies of persisted records`() {
        val state = newState()
        val group = state.createGroup("Feature", "blue", listOf(reference("file:///project/A.kt")), null)

        val exposed = state.groups().single()
        exposed.name = "Mutated outside service"
        exposed.tabs.clear()

        val persisted = state.groups().single()
        assertEquals(group.name, persisted.name)
        assertEquals(1, persisted.tabs.size)
    }

    @Test
    fun `updating a group clears an active file no longer in its snapshot`() {
        val state = newState()
        val first = reference("file:///project/A.kt")
        val second = reference("file:///project/B.kt")
        val group = state.createGroup("Feature", "blue", listOf(first), first.fileUrl)

        val updated = state.updateGroup(group.id, listOf(second, second.copy()), first.fileUrl)

        assertEquals(listOf(second.fileUrl), updated?.tabs?.map { it.fileUrl })
        assertNull(updated?.activeFileUrl)
    }

    @Test
    fun `moving a tab persists its position inside the group`() {
        val state = newState()
        val first = reference("file:///project/A.kt")
        val second = reference("file:///project/B.kt")
        val third = reference("file:///project/C.kt")
        val group = state.createGroup("Feature", "blue", listOf(first, second, third), first.fileUrl)

        assertEquals(true, state.moveTabBefore(group.id, third.fileUrl, first.fileUrl))
        assertEquals(listOf(third.fileUrl, first.fileUrl, second.fileUrl), state.groups().single().tabs.map { it.fileUrl })
        assertEquals(false, state.moveTabBefore(group.id, second.fileUrl, null))
    }

    @Test
    fun `group mutations record an undo snapshot while reorder does not replace it`() {
        val state = newState()
        val first = reference("file:///project/A.kt")
        val second = reference("file:///project/B.kt")
        val group = state.createGroup("Feature", "blue", listOf(first), first.fileUrl)
        state.takeUndoOperation()

        state.addTabToGroup(group.id, second)
        assertEquals(listOf(first.fileUrl), state.groups().single().tabs.take(1).map { it.fileUrl })
        state.moveTabBefore(group.id, second.fileUrl, first.fileUrl)
        val undo = state.takeUndoOperation() as com.whalesea.ideatabmanager.service.TabGroupUndoOperation.Groups

        state.restoreGroups(undo.state)
        assertEquals(listOf(first.fileUrl), state.groups().single().tabs.map { it.fileUrl })
    }

    @Test
    fun `collapse state is persisted with the group record`() {
        val state = newState()
        val group = state.createGroup("Feature")

        val collapsed = state.setGroupCollapsed(group.id, true)

        assertEquals(true, collapsed?.isCollapsed)
        assertEquals(true, state.groups().single().isCollapsed)
    }

    @Test
    fun `group title and note are persisted as separate user-facing metadata`() {
        val state = newState()
        val group = state.createGroup("Combat")

        state.renameGroup(group.id, "Combat Refactor")
        state.updateGroupComment(group.id, "AI, hit reactions, and shared combat types")

        val stored = state.groups().single()
        assertEquals("Combat Refactor", stored.name)
        assertEquals("AI, hit reactions, and shared combat types", stored.comment)
    }

    @Test
    fun `recent groups are ordered by last use time`() {
        val state = newState()
        state.loadState(
            TabGroupState(
                groups = mutableListOf(
                    TabGroupRecord(id = "older", name = "Older", lastUsedAtEpochMs = 100),
                    TabGroupRecord(id = "recent", name = "Recent", lastUsedAtEpochMs = 200),
                ),
            ),
        )

        assertEquals(listOf("recent", "older"), state.recentGroups().map { it.id })
    }

    @Test
    fun `moving a group changes only persisted display order`() {
        val state = newState()
        val first = state.createGroup("First", "blue", listOf(reference("file:///project/First.kt")), null)
        val second = state.createGroup("Second", "red", listOf(reference("file:///project/Second.kt")), null)
        val third = state.createGroup("Third", "green", listOf(reference("file:///project/Third.kt")), null)

        assertEquals(true, state.moveGroupBefore(third.id, first.id))
        assertEquals(listOf(third.id, first.id, second.id), state.groups().map { it.id })
        assertEquals(listOf("file:///project/Third.kt"), state.groups().first().tabs.map { it.fileUrl })
        assertEquals(false, state.moveGroupBefore(third.id, first.id))
        assertEquals(true, state.moveGroupBefore(third.id, null))
        assertEquals(listOf(first.id, second.id, third.id), state.groups().map { it.id })
        assertEquals(false, state.moveGroupBefore("missing", null))
    }

    @Test
    fun `applying auto groups creates one managed group per module bucket with a stable color`() {
        val state = newState()
        val app = reference("file:///project/app/Main.kt")
        val core = reference("file:///project/core/Api.kt")

        val result = state.applyAutoGroups(
            listOf(
                ModuleTabBucket("app.iml", "app", listOf(app), app.fileUrl),
                ModuleTabBucket("core.iml", "core", listOf(core), core.fileUrl),
            ),
        )

        assertEquals(2, result.created)
        assertEquals(2, result.totalTabs)
        val groups = state.groups()
        assertEquals(listOf("app", "core"), groups.map { it.name })
        assertEquals(listOf("app.iml", "core.iml"), groups.map { it.autoModuleKey })
        assertEquals(listOf(app.fileUrl), groups[0].tabs.map { it.fileUrl })
        assertEquals(app.fileUrl, groups[0].activeFileUrl)
        assertEquals(
            com.whalesea.ideatabmanager.toolwindow.TabGroupColorPalette.colorIdForKey("app.iml"),
            groups[0].colorId,
        )
    }

    @Test
    fun `reapplying auto groups preserves group identity and metadata while updating tabs`() {
        val state = newState()
        val first = reference("file:///project/app/Main.kt")
        val second = reference("file:///project/app/ViewModel.kt")
        state.applyAutoGroups(listOf(ModuleTabBucket("app.iml", "app", listOf(first), first.fileUrl)))
        val createdId = state.groups().single().id
        state.renameGroup(createdId, "Application")
        state.updateGroupComment(createdId, "Startup code")
        state.setGroupCollapsed(createdId, true)
        state.changeGroupColor(createdId, "#123456")

        val result = state.applyAutoGroups(
            listOf(ModuleTabBucket("app.iml", "app", listOf(first, second), second.fileUrl)),
        )

        assertEquals(0, result.created)
        assertEquals(1, result.updated)
        val group = state.groups().single()
        assertEquals(createdId, group.id)
        assertEquals("Application", group.name)
        assertEquals("Startup code", group.comment)
        assertEquals(true, group.isCollapsed)
        assertEquals("#123456", group.colorId)
        assertEquals(listOf(first.fileUrl, second.fileUrl), group.tabs.map { it.fileUrl })
        assertEquals(second.fileUrl, group.activeFileUrl)
    }

    @Test
    fun `stale auto groups are removed while user-owned groups are untouched`() {
        val state = newState()
        val manual = state.createGroup("Manual", "red", listOf(reference("file:///project/a.kt")), null)
        state.applyAutoGroups(
            listOf(
                ModuleTabBucket("app.iml", "app", listOf(reference("file:///project/app/A.kt")), null),
                ModuleTabBucket("core.iml", "core", listOf(reference("file:///project/core/B.kt")), null),
            ),
        )

        state.applyAutoGroups(
            listOf(ModuleTabBucket("app.iml", "app", listOf(reference("file:///project/app/A.kt")), null)),
        )

        assertEquals(listOf("Manual", "app"), state.groups().map { it.name })
        assertEquals(listOf(manual.id), state.groups().filter { it.autoModuleKey == null }.map { it.id })
    }

    @Test
    fun `auto grouping toggle is persisted with the project state`() {
        val state = newState()
        state.setAutoGroupByModuleEnabled(true)

        assertEquals(true, state.isAutoGroupByModuleEnabled())
        assertEquals(true, state.state.autoGroupByModule)
    }

    @Test
    fun `blank group names and color IDs are rejected`() {
        val state = newState()

        assertFailsWith<IllegalArgumentException> { state.createGroup("   ") }
        assertFailsWith<IllegalArgumentException> { state.createGroup("Feature", " ") }
    }

    private fun newState(): TabGroupProjectState {
        val messageBus = Proxy.newProxyInstance(
            MessageBus::class.java.classLoader,
            arrayOf(MessageBus::class.java),
        ) { _, method, _ ->
            if (method.name == "syncPublisher") TabGroupChangeListener { } else null
        } as MessageBus
        val project = Proxy.newProxyInstance(
            Project::class.java.classLoader,
            arrayOf(Project::class.java),
        ) { _, method, _ ->
            if (method.name == "getMessageBus") messageBus else null
        } as Project
        return TabGroupProjectState(project)
    }

    private fun reference(url: String): TabReference = TabReference(
        fileUrl = url,
        lastKnownName = url.substringAfterLast('/'),
    )
}
