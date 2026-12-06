package com.xbot.kotogram.core.resources.extensions

import io.xbot.tdlib.api.User

fun User.fullName(): String = [firstName, lastName].filter { it.isNotBlank() }.joinToString(" ")
