package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.resources.GeneratedFiles
import com.xbot.kotogram.core.telegram.resources.InputFiles
import com.xbot.kotogram.core.telegram.resources.LocalInputFiles

internal actual fun platformInputFiles(generated: GeneratedFiles): InputFiles = LocalInputFiles()
