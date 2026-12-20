package com.wronlock.app

object UnlockState {
    private val unlocked = mutableSetOf<String>()
    @Synchronized fun isUnlocked(packageName: String) = packageName in unlocked
    @Synchronized fun unlock(packageName: String) { unlocked.add(packageName) }
    @Synchronized fun relock(packageName: String) { unlocked.remove(packageName) }
}
