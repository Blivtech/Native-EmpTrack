package com.blivtech.emptrack.utils

import android.content.Context
import com.blivtech.emptrack.data.model.SubStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Subscription gate with LOCAL CACHE so /status is NOT called on every Home open.
 *
 * API is called ONLY when:
 *   - no cached status yet (first time / after login), OR
 *   - cached plan is not ACTIVE (TRIAL / PENDING / EXPIRED / NONE), OR
 *   - cached expiry date has PASSED (confirm a renewal / lapse).
 * If cached plan is ACTIVE and expiry still in the future → use cache, SKIP API.
 *
 * Also keeps the 1-day grace after "I've paid" (PENDING).
 */
object SubscriptionGate {

    private const val PREF = "sub_gate"
    private const val KEY_PAID_AT  = "mark_paid_at"
    private const val KEY_PLAN     = "c_plan"
    private const val KEY_STATUS   = "c_status"
    private const val KEY_EXPIRY   = "c_expiry"     // yyyy-MM-dd
    private const val KEY_DAYSLEFT = "c_daysleft"
    private const val GRACE_MS = 24L * 60 * 60 * 1000

    private val df = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    // ── caching ──
    fun cache(ctx: Context, s: SubStatus) {
        prefs(ctx).edit()
            .putString(KEY_PLAN, s.plan)
            .putString(KEY_STATUS, s.status)
            .putString(KEY_EXPIRY, s.expiryDate ?: "")
            .putInt(KEY_DAYSLEFT, s.daysLeft)
            .apply()
    }

    fun cachedStatus(ctx: Context): SubStatus? {
        val p = prefs(ctx)
        val plan = p.getString(KEY_PLAN, null) ?: return null
        return SubStatus(
            plan = plan,
            status = p.getString(KEY_STATUS, "EXPIRED") ?: "EXPIRED",
            expiryDate = p.getString(KEY_EXPIRY, null)?.ifBlank { null },
            daysLeft = p.getInt(KEY_DAYSLEFT, 0),
            expired = isExpiredDate(p.getString(KEY_EXPIRY, ""))
        )
    }

    fun clearCache(ctx: Context) {
        prefs(ctx).edit().remove(KEY_PLAN).remove(KEY_STATUS)
            .remove(KEY_EXPIRY).remove(KEY_DAYSLEFT).apply()
    }

    /** ⭐ Should we hit /status now? true = call API, false = trust cache. */
    fun needsApiCheck(ctx: Context): Boolean {
        val p = prefs(ctx)
        p.getString(KEY_PLAN, null) ?: return true          // nothing cached → check
        val status = p.getString(KEY_STATUS, "") ?: ""
        val expiry = p.getString(KEY_EXPIRY, "") ?: ""
        if (!status.equals("ACTIVE", true)) return true     // TRIAL/PENDING/EXPIRED → always check
        return isExpiredDate(expiry)                         // ACTIVE but date passed → check
    }

    // ── 1-day grace ──
    fun recordMarkPaid(ctx: Context) { prefs(ctx).edit().putLong(KEY_PAID_AT, System.currentTimeMillis()).apply() }
    fun clearMarkPaid(ctx: Context) { prefs(ctx).edit().remove(KEY_PAID_AT).apply() }
    private fun withinGrace(ctx: Context): Boolean {
        val t = prefs(ctx).getLong(KEY_PAID_AT, 0L); if (t == 0L) return false
        return System.currentTimeMillis() - t <= GRACE_MS
    }
    fun graceHoursLeft(ctx: Context): Int {
        val t = prefs(ctx).getLong(KEY_PAID_AT, 0L); if (t == 0L) return 0
        val left = GRACE_MS - (System.currentTimeMillis() - t)
        return if (left <= 0) 0 else (left / (60 * 60 * 1000)).toInt().coerceAtLeast(1)
    }

    // ── access decision ──
    fun isAllowed(ctx: Context, s: SubStatus): Boolean = when (s.status.uppercase()) {
        "ACTIVE", "TRIAL" -> { clearMarkPaid(ctx); !s.expired }
        "PENDING"         -> withinGrace(ctx)
        else              -> false
    }

    fun isAllowedFromCache(ctx: Context): Boolean {
        val c = cachedStatus(ctx) ?: return false
        return isAllowed(ctx, c)
    }

    // ── helpers ──
    private fun isExpiredDate(dateStr: String?): Boolean {
        if (dateStr.isNullOrBlank()) return true
        return try {
            val d = df.parse(dateStr) ?: return true
            val today = df.parse(df.format(Date()))!!
            d.before(today)
        } catch (e: Exception) { true }
    }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
}
