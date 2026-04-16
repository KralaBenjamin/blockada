package com.example.blockada

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

class AppAccessibilityService : AccessibilityService() {
    override fun onServiceConnected() {
        super.onServiceConnected()
        BlockadaRuntime.attachAccessibilityService(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val packageName = event.packageName?.toString().orEmpty()
        if (packageName.isBlank()) return
        BlockadaRuntime.handleForegroundPackage(this, packageName)
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        BlockadaRuntime.detachAccessibilityService(this)
        super.onDestroy()
    }
}
