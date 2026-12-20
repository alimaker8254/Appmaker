package com.wronlock.app

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

class AppLockAccessibilityService : AccessibilityService() {
    private var lastPackage: String? = null
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val packageName = event.packageName?.toString() ?: return
        val ownPackage = applicationContext.packageName
        val previous = lastPackage
        if (previous != null && previous != packageName &&
            previous != ownPackage && packageName != ownPackage) {
            UnlockState.relock(previous)
        }
        lastPackage = packageName
        if (packageName == ownPackage) return
        if (packageName in SecurityStore.lockedPackages(this) && !UnlockState.isUnlocked(packageName)) {
            startActivity(Intent(this, LockActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(LockActivity.EXTRA_TARGET_PACKAGE, packageName)
            })
        }
    }
    override fun onInterrupt() = Unit
}
