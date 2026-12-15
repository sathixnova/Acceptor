package com.example.acceptor

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.graphics.Path
import android.graphics.Rect
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class OrderAccessibilityService : AccessibilityService() {

    companion object {
        fun isAccessibilityServiceEnabled(context: Context): Boolean {
            val enabledServices = android.provider.Settings.Secure.getInt(
                context.contentResolver,
                android.provider.Settings.Secure.ACCESSIBILITY_ENABLED,
                0
            )
            if (enabledServices == 1) {
                val settingValue = android.provider.Settings.Secure.getString(
                    context.contentResolver,
                    android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
                )
                if (settingValue != null) {
                    val splitter = android.text.TextUtils.SimpleStringSplitter(':')
                    splitter.setString(settingValue)
                    while (splitter.hasNext()) {
                        val componentName = splitter.next()
                        if (componentName.contains(context.packageName, ignoreCase = true)) {
                            return true
                        }
                    }
                }
            }
            return false
        }
    }

    private var lastAcceptTime = 0L
    private var lastRejectTime = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        Log.d("ACCEPTOR", "Event: ${event.packageName} | type=${event.eventType}")

        if (!FareFilter.isServiceOn(this)) return

        // 🟢 Guest Trial Expiry Guard (10 min limit)
        if (LicenseManager.isGuest(this) && LicenseManager.isGuestTrialExpired(this)) {
            Log.w("OrderAccessibilityService", "Guest trial expired. Auto-accept blocked.")
            return
        }

        val windowsList = windows ?: return

        // 1. Check a list of valid Rapido package names
        val rapidoPackages = listOf("com.rapido.rider", "com.rapido.captain", "com.rapido.driver")
        var rapidoRoot: AccessibilityNodeInfo? = null
        for (w in windowsList) {
            val root = w.root ?: continue
            val pkg = root.packageName?.toString() ?: ""
            if (rapidoPackages.contains(pkg)) {
                rapidoRoot = root
                break
            }
        }

        if (rapidoRoot == null) {
            val active = rootInActiveWindow
            val pkg = active?.packageName?.toString() ?: ""
            if (rapidoPackages.contains(pkg)) {
                rapidoRoot = active
            }
        }

        val root = rapidoRoot ?: return

        val texts = mutableListOf<String>()
        collectTexts(root, texts)

        // ---- Check for Accept button by bounds instead of text ----
        if (!texts.contains("Accept")) {
            val acceptBounds = findAcceptBounds(root)
            if (acceptBounds == null) {
                return
            }
        }

        // 2. Get Route
        val route = extractRoute(texts)

        // 3. Get Fare
        val fare = extractFare(texts) ?: return
        val min = FareFilter.getMin(this)
        val max = FareFilter.getMax(this)

        Log.d("ACCEPTOR", "Fare: ₹$fare | range=$min..$max")

        // 4. Check Fare Filter
        if (fare !in min..max) {
            Log.d("ACCEPTOR", "Fare ₹$fare outside range $min..$max")
            if (FareFilter.isAutoRejectOn(this)) {
                val now = System.currentTimeMillis()
                if (now - lastRejectTime > 2000) {
                    lastRejectTime = now
                    rejectOrder(root)
                }
            }
            return
        }

        // 5. Check order type filter (AUTO-REJECT IF UNCHECKED)
        val orderType = extractOrderType(texts)
        val enabledTypes = FareFilter.getEnabledOrderTypes(this)
        if (orderType !in enabledTypes) {
            Log.d("ACCEPTOR", "Order type '$orderType' not enabled — auto-rejecting")

            if (FareFilter.isAutoRejectOn(this)) {
                val now = System.currentTimeMillis()
                if (now - lastRejectTime > 2000) {
                    lastRejectTime = now
                    rejectOrder(root)
                }
            }
            return
        }

        // 6. Check Distance Filter (Min Km to Max Km)
        val minKm = FareFilter.getMinKm(this)
        val maxKm = FareFilter.getMaxKm(this)
        val totalKmFloat = parseTotalKmFloat(route[0], route[2])
        if (totalKmFloat in 0.1f..99f && (totalKmFloat < minKm || totalKmFloat > maxKm)) {
            Log.d("ACCEPTOR", "Distance $totalKmFloat km outside range $minKm..$maxKm — auto-rejecting")
            if (FareFilter.isAutoRejectOn(this)) {
                val now = System.currentTimeMillis()
                if (now - lastRejectTime > 2000) {
                    lastRejectTime = now
                    rejectOrder(root)
                }
            }
            return
        }

        // 7. IN RANGE → accept
        val now = System.currentTimeMillis()
        if (now - lastAcceptTime < 2000) return
        lastAcceptTime = now

        val clicked = clickAccept(root)
        Log.d("ACCEPTOR", "Click result: $clicked")

        if (clicked) {
            RideHistory.add(
                context = this,
                fare = fare,
                orderType = orderType,
                pickup = route[1],
                drop = route[3]
            )

            Log.d("ACCEPTOR", "✅ Order accepted for ₹$fare ($orderType)")

            playAlert(fare)

            if (OrderOverlay.hasPermission(this) && FareFilter.isAlertOn(this)) {
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    OrderOverlay.show(
                        context = this,
                        fare = fare,
                        extra = 0,
                        orderType = orderType,
                        totalKm = calculateTotalKm(route[0], route[2]),
                        km1 = route[0],
                        pickup = route[1],
                        km2 = route[2],
                        drop = route[3]
                    )
                }, 500)
            }
        }
    }

    private fun playAlert(fare: Int) {
        if (FareFilter.isSoundOn(this)) {
            try {
                val toneLength = if (fare >= 100) 200 else 100
                val toneType = if (fare >= 100)
                    ToneGenerator.TONE_PROP_BEEP2
                else
                    ToneGenerator.TONE_PROP_BEEP

                val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100)
                tg.startTone(toneType, toneLength)
                android.os.Handler(android.os.Looper.getMainLooper())
                    .postDelayed({
                        try { tg.release() } catch (_: Exception) {}
                    }, toneLength.toLong() + 200)
            } catch (e: Exception) {
                Log.e("ACCEPTOR", "Tone failed", e)
            }
        }

        if (FareFilter.isVibrateOn(this)) {
            try {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val manager = getSystemService(VIBRATOR_MANAGER_SERVICE) as VibratorManager
                    manager.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    getSystemService(VIBRATOR_SERVICE) as Vibrator
                }

                val pattern = if (fare >= 100) {
                    longArrayOf(0, 200, 100, 200, 100, 200)
                } else {
                    longArrayOf(0, 200, 100, 200)
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(pattern, -1)
                }
            } catch (e: Exception) {
                Log.e("ACCEPTOR", "Vibrate failed", e)
            }
        }
    }

    private fun collectTexts(node: AccessibilityNodeInfo, out: MutableList<String>) {
        node.text?.toString()?.takeIf { it.isNotBlank() }?.let { out.add(it) }
        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { collectTexts(it, out) }
        }
    }

    private fun extractFare(texts: List<String>): Int? {
        val mainRegex = Regex("₹\\s*(\\d+)")
        texts.forEach { t ->
            mainRegex.find(t)?.let {
                val fare = it.groupValues[1].toIntOrNull()
                if (fare != null && fare > 0) return fare
            }
        }
        return null
    }

    private fun extractRoute(texts: List<String>): List<String> {
        val kmRegex = Regex("\\d+\\.\\d+\\s*[Kk]m")
        val kmIndexes = texts.indices.filter { kmRegex.matches(texts[it]) }

        if (kmIndexes.isEmpty()) {
            return listOf("—", "—", "—", "—")
        }

        val km1 = texts.getOrNull(kmIndexes.getOrNull(0) ?: 0) ?: "—"
        val pickup = texts.getOrNull((kmIndexes.getOrNull(0) ?: 0) + 1) ?: "—"

        val km2 = if (kmIndexes.size > 1) texts[kmIndexes[1]] else "—"
        val drop = if (kmIndexes.size > 1) texts.getOrNull(kmIndexes[1] + 1) ?: "—" else "—"

        return listOf(km1, pickup, km2, drop)
    }

    private fun extractOrderType(texts: List<String>): String {
        val knownTypes = listOf(
            "Bike Boost", "Bike Metro", "Bike", "Parcel", "Auto", "Cab", "Scooter"
        )
        for (t in texts) {
            for (type in knownTypes) {
                if (t.contains(type, ignoreCase = true)) return type
            }
        }
        return "Bike"
    }

    private fun calculateTotalKm(km1: String, km2: String): String {
        val regex = Regex("(\\d+(?:\\.\\d+)?)")
        val n1 = regex.find(km1)?.groupValues?.get(1)?.toFloatOrNull() ?: 0f
        val n2 = regex.find(km2)?.groupValues?.get(1)?.toFloatOrNull() ?: 0f
        val total = n1 + n2
        return if (total == total.toInt().toFloat()) {
            "${total.toInt()} km"
        } else {
            String.format("%.1f km", total)
        }
    }

    private fun parseTotalKmFloat(km1: String, km2: String): Float {
        val regex = Regex("(\\d+(?:\\.\\d+)?)")
        val n1 = regex.find(km1)?.groupValues?.get(1)?.toFloatOrNull() ?: 0f
        val n2 = regex.find(km2)?.groupValues?.get(1)?.toFloatOrNull() ?: 0f
        return n1 + n2
    }

    private fun clickAccept(node: AccessibilityNodeInfo): Boolean {
        if (node.text?.toString() == "Accept") {
            var target: AccessibilityNodeInfo? = node
            while (target != null && !target.isClickable) {
                target = target.parent
            }
            if (target?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true) {
                return true
            }
        }

        val acceptBounds = findAcceptBounds(node)
        if (acceptBounds != null) {
            val clickableNode = findClickableNodeAtBounds(node, acceptBounds)
            if (clickableNode != null) {
                if (clickableNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    return true
                }
                return tapAt(acceptBounds.exactCenterX(), acceptBounds.exactCenterY())
            }
        }

        for (i in 0 until node.childCount) {
            node.getChild(i)?.let {
                if (clickAccept(it)) return true
            }
        }
        return false
    }

    private fun findClickableNodeAtBounds(node: AccessibilityNodeInfo, targetBounds: Rect): AccessibilityNodeInfo? {
        val rect = Rect()
        node.getBoundsInScreen(rect)

        if (rect == targetBounds && node.isClickable) {
            return node
        }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findClickableNodeAtBounds(child, targetBounds)
            if (found != null) return found
        }
        return null
    }

    private fun rejectOrder(root: AccessibilityNodeInfo): Boolean {
        val acceptBounds = findAcceptBounds(root)
        val rejectNode = findRejectNode(root, acceptBounds)

        if (rejectNode == null) {
            Log.d("ACCEPTOR", "Reject node NOT found via standard findRejectNode")
            // Find reject button dynamically by looking for a node to the left of acceptBounds (No hardcoded pixel offsets)
            if (acceptBounds != null) {
                val candidateReject = findLeftNodeOfBounds(root, acceptBounds)
                if (candidateReject != null) {
                    val rect = Rect()
                    candidateReject.getBoundsInScreen(rect)
                    Log.d("ACCEPTOR", "Reject found via left-of-accept bounds: [${rect.left},${rect.top}][${rect.right},${rect.bottom}]")
                    if (candidateReject.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
                    return tapAt(rect.exactCenterX(), rect.exactCenterY())
                }
            }
            return false
        }

        val rect = Rect()
        rejectNode.getBoundsInScreen(rect)
        Log.d("ACCEPTOR", "Reject node found: [${rect.left},${rect.top}][${rect.right},${rect.bottom}]")

        if (rejectNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
            Log.d("ACCEPTOR", "Reject via performAction succeeded")
            return true
        }

        var parent = rejectNode.parent
        while (parent != null) {
            if (parent.isClickable && parent.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                Log.d("ACCEPTOR", "Reject via parent performAction succeeded")
                return true
            }
            parent = parent.parent
        }

        Log.d("ACCEPTOR", "Reject via coordinate tap")
        return tapAt(rect.exactCenterX(), rect.exactCenterY())
    }

    private fun findRejectNode(
        node: AccessibilityNodeInfo,
        acceptBounds: Rect?
    ): AccessibilityNodeInfo? {
        if (node.isClickable) {
            val rect = Rect()
            node.getBoundsInScreen(rect)

            if (rect.left < 300 && rect.width() in 60..200) {
                var hasProgressBar = false
                for (i in 0 until node.childCount) {
                    val child = node.getChild(i) ?: continue
                    val cls = child.className?.toString() ?: ""
                    if (cls.contains("ProgressBar")) {
                        hasProgressBar = true
                        break
                    }
                }

                if (hasProgressBar) {
                    if (acceptBounds == null ||
                        Math.abs(rect.exactCenterY() - acceptBounds.exactCenterY()) < 100f
                    ) {
                        return node
                    }
                }
            }
        }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findRejectNode(child, acceptBounds)
            if (found != null) return found
        }
        return null
    }

    private fun findLeftNodeOfBounds(node: AccessibilityNodeInfo, acceptBounds: Rect): AccessibilityNodeInfo? {
        if (node.isClickable) {
            val rect = Rect()
            node.getBoundsInScreen(rect)
            if (rect.right < acceptBounds.left &&
                rect.left >= 0 &&
                Math.abs(rect.exactCenterY() - acceptBounds.exactCenterY()) < 120f &&
                rect.width() in 50..300
            ) {
                return node
            }
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findLeftNodeOfBounds(child, acceptBounds)
            if (found != null) return found
        }
        return null
    }

    private fun findAcceptBounds(node: AccessibilityNodeInfo): Rect? {
        if (node.text?.toString() == "Accept") {
            var target: AccessibilityNodeInfo? = node
            while (target != null && !target.isClickable) target = target.parent
            if (target != null) {
                val rect = Rect()
                target.getBoundsInScreen(rect)
                if (rect.width() >= 200 && rect.height() >= 60) {
                    return rect
                }
            }
        }

        if (node.isClickable) {
            val rect = Rect()
            node.getBoundsInScreen(rect)
            if (rect.width() >= 300 && rect.height() >= 80 && rect.left > 250) {
                return rect
            }
        }

        for (i in 0 until node.childCount) {
            node.getChild(i)?.let {
                val r = findAcceptBounds(it)
                if (r != null) return r
            }
        }
        return null
    }

    private fun tapAt(x: Float, y: Float): Boolean {
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 50))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    override fun onInterrupt() {}
}