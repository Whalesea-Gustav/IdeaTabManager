package com.whalesea.ideatabmanager.service

import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.service
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.FileEditorManagerListener
import com.intellij.openapi.module.ModuleUtilCore
import com.intellij.openapi.project.Project
import com.intellij.openapi.roots.ProjectFileIndex
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.vfs.VirtualFileManager
import com.whalesea.ideatabmanager.IdeaTabManagerBundle
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Groups currently open editor tabs into Tab Groups according to their IDE module.
 *
 * The classification uses public platform APIs and runs off EDT; only the final state update
 * happens on EDT. When auto-sync is enabled, open/close events coalesce into one refresh so
 * switching groups or opening many files at once does not trigger a refresh per file.
 */
class ModuleTabGroupingService(private val project: Project) : Disposable {
    private val state = project.service<TabGroupProjectState>()
    private val connection = project.messageBus.connect(this)
    private val syncPending = AtomicBoolean(false)

    init {
        connection.subscribe(FileEditorManagerListener.FILE_EDITOR_MANAGER, object : FileEditorManagerListener {
            override fun fileOpened(source: FileEditorManager, file: VirtualFile) = scheduleSync()
            override fun fileClosed(source: FileEditorManager, file: VirtualFile) = scheduleSync()
        })
    }

    /** Creates or refreshes auto module groups from the current open editor tabs. */
    fun groupOpenTabsByModule(onComplete: (AutoGroupApplyResult) -> Unit = {}) {
        captureAndClassify { buckets ->
            onComplete(state.applyAutoGroups(buckets))
        }
    }

    fun setAutoGroupingEnabled(enabled: Boolean) {
        state.setAutoGroupByModuleEnabled(enabled)
        if (enabled) scheduleSync()
    }

    private fun scheduleSync() {
        if (project.isDisposed || !state.isAutoGroupByModuleEnabled()) return
        if (!syncPending.compareAndSet(false, true)) return
        ApplicationManager.getApplication().invokeLater {
            if (project.isDisposed || !state.isAutoGroupByModuleEnabled()) {
                syncPending.set(false)
                return@invokeLater
            }
            captureAndClassify { buckets ->
                syncPending.set(false)
                if (!project.isDisposed && state.isAutoGroupByModuleEnabled()) {
                    state.applyAutoGroups(buckets, recordUndo = false)
                }
            }
        }
    }

    /** Must be called on EDT: reads the open tabs, classifies off EDT, delivers buckets on EDT. */
    private fun captureAndClassify(onReady: (List<ModuleTabBucket>) -> Unit) {
        val captured = state.captureOpenTabs()
        ApplicationManager.getApplication().executeOnPooledThread {
            val buckets = ApplicationManager.getApplication().runReadAction<List<ModuleTabBucket>> { classifyOpenTabs(captured) }
            ApplicationManager.getApplication().invokeLater {
                if (!project.isDisposed) onReady(buckets)
            }
        }
    }

    private fun classifyOpenTabs(captured: CapturedOpenTabs): List<ModuleTabBucket> =
        ModuleTabClassifier.classify(
            tabs = captured.tabs,
            activeFileUrl = captured.activeFileUrl,
            otherDisplayName = IdeaTabManagerBundle.message("group.other-module"),
        ) { reference ->
            val file = VirtualFileManager.getInstance().findFileByUrl(reference.fileUrl) ?: return@classify null
            if (!file.isValid || file.isDirectory) return@classify null
            val module = ModuleUtilCore.findModuleForFile(file, project)
                ?: ProjectFileIndex.getInstance(project).getModuleForFile(file)
                ?: return@classify null
            val moduleFile = module.moduleFile
            ModuleDescriptor(
                key = moduleFile?.url ?: "module:${module.name}",
                name = module.name,
                disambiguator = moduleFile?.parent?.name,
            )
        }

    override fun dispose() {
        syncPending.set(false)
    }
}
