package com.xbot.kotogram.core.telegram.di

import okio.FileSystem

// Workaround: FileSystem.SYSTEM lives in Okio's systemFileSystem source set, which nonWeb's shared metadata doesn't see.
internal expect val systemFileSystem: FileSystem
