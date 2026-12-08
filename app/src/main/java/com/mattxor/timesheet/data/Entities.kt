package com.mattxor.timesheet.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class Project(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val number: String,
    val name: String,
    /** Removed projects are hidden from the tiles but kept so history still shows their names. */
    val archived: Boolean = false,
    /** Labour hours allotted to the job, in milliseconds. Null = no budget set. */
    val budgetMillis: Long? = null,
    /** Time from this project's entries that were removed by history clean-up, so the hours
        used on the job don't drop when old history is cleared. */
    @ColumnInfo(defaultValue = "0") val prunedMillis: Long = 0,
)

/**
 * One line in the time log. [day] is the local date (LocalDate.toEpochDay()) it belongs to.
 *
 * Timer entries: [startMillis]..[endMillis] are the start/stop timestamps; a running timer has
 * [endMillis] == null.
 *
 * Any hand edit stamps [startEditedAtMillis] (the "edited at" time) and keeps the first value of
 * whatever changed in originalStartMillis / originalEndMillis / originalDurationMillis /
 * originalProjectId, so the log can show what it was before.
 *
 * Manual entries ([manual] == true): a total amount of time, [durationMillis], added at
 * [createdAtMillis]. Their start/end are both set to the time they were added.
 */
@Entity(
    tableName = "time_entries",
    foreignKeys = [
        ForeignKey(
            entity = Project::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("projectId"), Index("day"), Index("endMillis")],
)
data class TimeEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val day: Long,
    val startMillis: Long,
    val endMillis: Long? = null,
    @ColumnInfo(defaultValue = "0") val manual: Boolean = false,
    val durationMillis: Long? = null,
    @ColumnInfo(defaultValue = "0") val createdAtMillis: Long = startMillis,
    val originalStartMillis: Long? = null,
    val startEditedAtMillis: Long? = null,
    val originalEndMillis: Long? = null,
    val originalDurationMillis: Long? = null,
    val originalProjectId: Long? = null,
    /** Set for "set today's total" adjustments: the total the project was set to. The adjustment
        itself is [durationMillis], which may be negative. */
    val setTotalMillis: Long? = null,
    /** A start/stop entry typed in by hand afterwards (e.g. for a missed day), added at [createdAtMillis]. */
    @ColumnInfo(defaultValue = "0") val addedByHand: Boolean = false,
) {
    fun elapsed(now: Long): Long =
        if (manual) (durationMillis ?: 0L)
        else ((endMillis ?: now) - startMillis).coerceAtLeast(0)

    val isRunning: Boolean get() = !manual && endMillis == null

    val isEdited: Boolean get() = startEditedAtMillis != null

    val isAdjustment: Boolean get() = manual && setTotalMillis != null
}

data class ProjectTotal(
    val projectId: Long,
    val totalMillis: Long,
)

data class DayProjectTotal(
    val day: Long,
    val projectId: Long,
    val totalMillis: Long,
)
