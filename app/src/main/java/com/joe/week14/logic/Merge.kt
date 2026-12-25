package com.joe.week14.logic

import com.joe.week14.data.AppData

// Joins the data on this phone with the online copy.
//
// "base" is how the data looked the last time both were the same. By comparing with it we can tell
// who made a change: if only one side is different from the base, that side is the new one.

/** What a newly installed app starts with. It is the base the first time a phone syncs. */
val freshData = AppData(buses = startBuses())

/** [base] is null the first time. If both sides changed the same thing, the phone wins, but not the first time. */
fun mergeData(base: AppData?, phone: AppData, online: AppData): AppData {
    val old = base ?: freshData
    val phoneWins = base != null

    fun <T> pick(from: (AppData) -> T): T = pickNewer(from(old), from(phone), from(online), phoneWins)

    return AppData(
        userName = pick { it.userName },
        semester = pick { it.semester },
        deadlines = mergeLists(old.deadlines, phone.deadlines, online.deadlines, phoneWins, { it.id }, { item, id -> item.copy(id = id) }) {
            it.copy(id = 0)
        },
        classes = mergeLists(old.classes, phone.classes, online.classes, phoneWins, { it.id }, { item, id -> item.copy(id = id) }) {
            it.copy(id = 0)
        },
        buses = mergeLists(old.buses, phone.buses, online.buses, phoneWins, { it.id }, { item, id -> item.copy(id = id) }) {
            it.copy(id = 0, remindMe = false) // the same bus with another bell is still the same bus
        },
        // There is only one goal and one style for each subject
        subjects = mergeItems(old.subjects, phone.subjects, online.subjects, phoneWins) { it.key },
        styles = mergeItems(old.styles, phone.styles, online.styles, phoneWins) { it.key },
        reminders = pick { it.reminders },
        look = pick { it.look },
        lastScheduleCheck = listOfNotNull(phone.lastScheduleCheck, online.lastScheduleCheck).maxOrNull(),
    )
}

private fun <T> pickNewer(old: T, phone: T, online: T, phoneWins: Boolean): T = when {
    phone == old -> online
    online == old -> phone
    else -> if (phoneWins) phone else online
}

/**
 * Merges lists where every item has an id. Two phones can use the same id for two different new
 * items. Both must be kept, so the one on this phone gets another id first.
 */
private fun <T : Any> mergeLists(
    old: List<T>,
    phone: List<T>,
    online: List<T>,
    phoneWins: Boolean,
    idOf: (T) -> Int,
    withId: (T, Int) -> T,
    contentOf: (T) -> Any, // two new items with the same content are the same thing, added on both phones
): List<T> {
    val oldIds = old.map(idOf).toSet()
    val onlineById = online.associateBy(idOf)
    val newOnline = online.filter { idOf(it) !in oldIds }.map(contentOf).toSet()
    val usedIds = (old + phone + online).map(idOf).toMutableSet()

    val phoneItems = phone.mapNotNull { item ->
        val id = idOf(item)
        when {
            id in oldIds -> item
            onlineById[id] == item -> item
            contentOf(item) in newOnline -> null // it was added online too, and one is enough
            id in onlineById -> {
                val freeId = newId(usedIds)
                usedIds += freeId
                withId(item, freeId)
            }
            else -> item
        }
    }
    return mergeItems(old, phoneItems, online, phoneWins, idOf)
}

private fun <T : Any, K> mergeItems(
    old: List<T>,
    phone: List<T>,
    online: List<T>,
    phoneWins: Boolean,
    keyOf: (T) -> K,
): List<T> {
    val oldByKey = old.associateBy(keyOf)
    val phoneByKey = phone.associateBy(keyOf)
    val onlineByKey = online.associateBy(keyOf)

    return (onlineByKey.keys + phoneByKey.keys).mapNotNull { key ->
        val oldItem = oldByKey[key]
        val phoneItem = phoneByKey[key]
        val onlineItem = onlineByKey[key]
        val newer = pickNewer(oldItem, phoneItem, onlineItem, phoneWins)
        // Deleted on one side but edited on the other: keep the edited one, so nothing is lost
        val bothChanged = phoneItem != oldItem && onlineItem != oldItem
        if (bothChanged) newer ?: phoneItem ?: onlineItem else newer
    }
}

/** A random id, so that two phones almost never pick the same one. */
fun newId(usedIds: Collection<Int>): Int =
    generateSequence { (1..1_000_000_000).random() }.first { it !in usedIds }
