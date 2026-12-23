package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object BackupManager {

    private const val APP_IDENTIFIER = "DayMate"

    fun encodeToJson(payload: BackupPayload): String {
        val root = JSONObject().apply {
            put("app", APP_IDENTIFIER)
            put("schemaVersion", payload.schemaVersion)
            put("exportedAt", payload.exportedAt)

            put("activities", JSONArray().apply {
                payload.activities.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("title", a.title)
                        put("category", a.category)
                        put("notes", a.notes)
                        put("colorKey", a.colorKey)
                        put("iconKey", a.iconKey)
                        put("isArchived", a.isArchived)
                        put("createdAt", a.createdAt)
                    })
                }
            })

            put("schedules", JSONArray().apply {
                payload.schedules.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("activityId", s.activityId)
                        put("hour", s.hour)
                        put("minute", s.minute)
                        put("daysMask", s.daysMask)
                        put("alertMode", s.alertMode)
                        put("label", s.label)
                        put("isEnabled", s.isEnabled)
                        put("createdAt", s.createdAt)
                    })
                }
            })

            put("trackerRecords", JSONArray().apply {
                payload.records.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("activityId", r.activityId)
                        put("dateKey", r.dateKey)
                        put("status", r.status)
                        put("note", r.note)
                        put("completedAt", r.completedAt)
                    })
                }
            })

            put("preferences", JSONArray().apply {
                payload.preferences.forEach { p ->
                    put(JSONObject().apply {
                        put("key", p.key)
                        put("value", p.value)
                    })
                }
            })
        }
        return root.toString(2)
    }

    fun decodeFromJson(json: String): Result<BackupPayload> = runCatching {
        val root = JSONObject(json)
        val activities = mutableListOf<ActivityEntity>()
        val activitiesArr = root.optJSONArray("activities") ?: JSONArray()
        for (i in 0 until activitiesArr.length()) {
            val obj = activitiesArr.getJSONObject(i)
            val title = obj.optString("title").trim()
            if (title.isEmpty()) continue
            activities.add(
                ActivityEntity(
                    id = obj.optLong("id", 0L),
                    title = title,
                    category = obj.optString("category", "Personal"),
                    notes = obj.optString("notes", ""),
                    colorKey = obj.optString("colorKey", "teal"),
                    iconKey = obj.optString("iconKey", "check"),
                    isArchived = obj.optBoolean("isArchived", false),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }

        val schedules = mutableListOf<ScheduleEntity>()
        val schedulesArr = root.optJSONArray("schedules") ?: JSONArray()
        for (i in 0 until schedulesArr.length()) {
            val obj = schedulesArr.getJSONObject(i)
            val alertMode = obj.optString("alertMode", AlertModes.SILENT).let {
                if (it == AlertModes.ALARM) AlertModes.ALARM else AlertModes.SILENT
            }
            schedules.add(
                ScheduleEntity(
                    id = obj.optLong("id", 0L),
                    activityId = obj.optLong("activityId", 0L),
                    hour = obj.optInt("hour", 8).coerceIn(0, 23),
                    minute = obj.optInt("minute", 0).coerceIn(0, 59),
                    daysMask = obj.optInt("daysMask", DaysMask.ALL_DAYS),
                    alertMode = alertMode,
                    label = obj.optString("label", ""),
                    isEnabled = obj.optBoolean("isEnabled", true),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }

        val records = mutableListOf<TrackerRecordEntity>()
        val recordsArr = root.optJSONArray("trackerRecords") ?: JSONArray()
        for (i in 0 until recordsArr.length()) {
            val obj = recordsArr.getJSONObject(i)
            val dateKey = obj.optString("dateKey").trim()
            if (dateKey.isEmpty()) continue
            val status = obj.optString("status", TrackerStatuses.DONE).let {
                if (it == TrackerStatuses.SKIPPED) TrackerStatuses.SKIPPED else TrackerStatuses.DONE
            }
            records.add(
                TrackerRecordEntity(
                    id = obj.optLong("id", 0L),
                    activityId = obj.optLong("activityId", 0L),
                    dateKey = dateKey,
                    status = status,
                    note = obj.optString("note", ""),
                    completedAt = obj.optLong("completedAt", System.currentTimeMillis())
                )
            )
        }

        val preferences = mutableListOf<PreferenceEntity>()
        val prefsArr = root.optJSONArray("preferences") ?: JSONArray()
        for (i in 0 until prefsArr.length()) {
            val obj = prefsArr.getJSONObject(i)
            val key = obj.optString("key").trim()
            if (key.isEmpty()) continue
            preferences.add(PreferenceEntity(key = key, value = obj.optString("value", "")))
        }

        BackupPayload(
            schemaVersion = root.optInt("schemaVersion", 1),
            exportedAt = root.optLong("exportedAt", System.currentTimeMillis()),
            activities = activities,
            schedules = schedules,
            records = records,
            preferences = preferences
        )
    }

    suspend fun writeToUri(context: Context, uri: Uri, payload: BackupPayload): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val json = encodeToJson(payload)
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(json.toByteArray(Charsets.UTF_8))
                    stream.flush()
                } ?: error("Unable to open destination file.")
                payload.activities.size
            }
        }

    suspend fun readFromUri(context: Context, uri: Uri): Result<BackupPayload> =
        withContext(Dispatchers.IO) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader(Charsets.UTF_8).readText()
                } ?: error("Unable to read selected backup file.")
                decodeFromJson(text).getOrThrow()
            }
        }
}
