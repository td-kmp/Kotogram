package com.xbot.kotogram.core.telegram.di

actual abstract class PlatformContext private constructor() {
    companion object INSTANCE : PlatformContext()
}
