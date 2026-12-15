package com.example.acceptor

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class Ride(
    val fare: Int,
    val timestamp: Long,
    val orderType: String = "Bike",
    val pickup: String = "",
    val drop: String = ""
)

object RideHistory {
    private const val PREFS = "rider_prefs"
    private const val KEY = "history"
    private const val MAX_ENTRIES = 500

    fun add(
        context: Context,
        fare: Int,
        orderType: String,
        pickup: String,
        drop: String
    ) {
        val list = getAll(context).toMutableList()
        list.add(
            0,
            Ride(
                fare = fare,
                timestamp = System.currentTimeMillis(),
                orderType = orderType,
                pickup = pickup,
                drop = drop
            )
        )
        val trimmed = if (list.size > MAX_ENTRIES) list.take(MAX_ENTRIES) else list
        save(context, trimmed)
    }

    fun getAll(context: Context): List<Ride> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            val out = mutableListOf<Ride>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    Ride(
                        fare = o.getInt("fare"),
                        timestamp = o.getLong("ts"),
                        orderType = o.optString("type", "Bike"),
                        pickup = o.optString("pickup"),
                        drop = o.optString("drop")
                    )
                )
            }
            out
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun save(context: Context, list: List<Ride>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("fare", it.fare)
                put("ts", it.timestamp)
                put("type", it.orderType)
                put("pickup", it.pickup)
                put("drop", it.drop)
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, arr.toString()).apply()
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove(KEY).apply()
    }

    fun getRidesInRange(
        context: Context,
        startMillis: Long,
        endMillis: Long
    ): List<Ride> {
        return getAll(context).filter {
            it.timestamp in startMillis until endMillis
        }
    }

    /** Rides accepted today (00:00 to 23:59 local time) */
    fun getTodayRides(context: Context): List<Ride> {
        val start = startOfDay(0)
        val end = endOfDay(0)
        return getAll(context).filter { it.timestamp in start until end }
    }

    fun startOfDay(offsetDays: Int = 0): Long {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, offsetDays)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun endOfDay(offsetDays: Int = 0): Long {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, offsetDays)
        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 59)
        cal.set(Calendar.SECOND, 59)
        cal.set(Calendar.MILLISECOND, 999)
        return cal.timeInMillis + 1
    }

    fun startOfWeek(offsetWeeks: Int = 0): Long {
        val cal = Calendar.getInstance()
        cal.firstDayOfWeek = Calendar.MONDAY
        cal.add(Calendar.WEEK_OF_YEAR, offsetWeeks)
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun endOfWeek(offsetWeeks: Int = 0): Long {
        return startOfWeek(offsetWeeks) + 7L * 24 * 60 * 60 * 1000
    }

    fun startOfMonth(offsetMonths: Int = 0): Long {
        val cal = Calendar.getInstance()
        cal.add(Calendar.MONTH, offsetMonths)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun endOfMonth(offsetMonths: Int = 0): Long {
        val cal = Calendar.getInstance()
        cal.add(Calendar.MONTH, offsetMonths)
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 59)
        cal.set(Calendar.SECOND, 59)
        cal.set(Calendar.MILLISECOND, 999)
        return cal.timeInMillis + 1
    }

    fun formatTime(timestamp: Long): String {
        return SimpleDateFormat("h:mm a", Locale.getDefault())
            .format(Date(timestamp))
    }

    fun formatDayLabel(timestamp: Long): String {
        return SimpleDateFormat("d MMM yyyy", Locale.getDefault())
            .format(Date(timestamp))
    }

    fun formatDayShort(timestamp: Long): String {
        return SimpleDateFormat("d MMM", Locale.getDefault())
            .format(Date(timestamp))
    }
}