package com.xbot.kotogram.core.telegram.network

interface WebProxyCarrierPage {
    fun deliver(data: ByteArray)

    fun close()
}
