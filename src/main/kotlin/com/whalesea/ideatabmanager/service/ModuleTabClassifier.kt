package com.whalesea.ideatabmanager.service

import com.whalesea.ideatabmanager.model.TabReference

/** Identity of an IDE module; [key] must be stable across sessions, [name] is shown to the user. */
data class ModuleDescriptor(
    val key: String,
    val name: String,
    val disambiguator: String? = null,
)

/** Open tabs that belong to one project module (or the fallback bucket for unassigned files). */
data class ModuleTabBucket(
    val key: String,
    val displayName: String,
    val tabs: List<TabReference>,
    val activeFileUrl: String?,
)

/**
 * Pure module classification used by automatic tab grouping.
 *
 * Platform lookups are injected so the grouping rules can be unit tested without an IDE runtime.
 */
object ModuleTabClassifier {
    const val OTHER_MODULE_KEY = "other"

    fun classify(
        tabs: List<TabReference>,
        activeFileUrl: String?,
        otherDisplayName: String,
        resolveModule: (TabReference) -> ModuleDescriptor?,
    ): List<ModuleTabBucket> {
        val uniqueTabs = tabs.filter { it.fileUrl.isNotBlank() }.distinctBy { it.fileUrl }.map { it.copy() }
        val descriptorsByUrl = uniqueTabs.associate { it.fileUrl to resolveModule(it) }
        val nameCounts = descriptorsByUrl.values.filterNotNull()
            .distinctBy(ModuleDescriptor::key)
            .groupingBy(ModuleDescriptor::name)
            .eachCount()

        fun displayName(descriptor: ModuleDescriptor?): String = when {
            descriptor == null -> otherDisplayName
            (nameCounts[descriptor.name] ?: 0) > 1 && !descriptor.disambiguator.isNullOrBlank() ->
                "${descriptor.name} (${descriptor.disambiguator})"
            else -> descriptor.name
        }

        val buckets = linkedMapOf<String, MutableList<TabReference>>()
        val names = mutableMapOf<String, String>()
        uniqueTabs.forEach { reference ->
            val descriptor = descriptorsByUrl[reference.fileUrl]
            val key = descriptor?.key ?: OTHER_MODULE_KEY
            buckets.getOrPut(key) { mutableListOf() } += reference
            names.putIfAbsent(key, displayName(descriptor))
        }

        val orderedKeys = buckets.keys.sortedWith(
            compareBy<String> { it == OTHER_MODULE_KEY }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { names.getValue(it) },
        )
        return orderedKeys.map { key ->
            val bucketTabs = buckets.getValue(key)
            ModuleTabBucket(
                key = key,
                displayName = names.getValue(key),
                tabs = bucketTabs,
                activeFileUrl = bucketTabs.firstOrNull { it.fileUrl == activeFileUrl }?.fileUrl
                    ?: bucketTabs.firstOrNull()?.fileUrl,
            )
        }
    }
}
