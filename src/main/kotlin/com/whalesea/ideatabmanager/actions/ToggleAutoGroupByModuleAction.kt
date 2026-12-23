package com.whalesea.ideatabmanager.actions

import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.components.service
import com.intellij.openapi.project.DumbAwareToggleAction
import com.whalesea.ideatabmanager.service.TabGroupProjectState

/** Opt-in live mode that keeps auto module groups in sync as editor tabs open or close. */
class ToggleAutoGroupByModuleAction : DumbAwareToggleAction() {
    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT

    override fun isSelected(event: AnActionEvent): Boolean =
        event.project?.service<TabGroupProjectState>()?.isAutoGroupByModuleEnabled() == true

    override fun setSelected(event: AnActionEvent, state: Boolean) {
        event.project?.let { TabGroupCommands.setAutoGroupByModuleEnabled(it, state) }
    }
}
