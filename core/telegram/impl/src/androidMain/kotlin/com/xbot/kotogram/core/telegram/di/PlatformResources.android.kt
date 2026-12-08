package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.resources.ContentInputFiles
import com.xbot.kotogram.core.telegram.resources.GeneratedFiles
import com.xbot.kotogram.core.telegram.resources.InputFiles

internal actual fun platformInputFiles(generated: GeneratedFiles): InputFiles = ContentInputFiles(generated)
