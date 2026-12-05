package com.xbot.kotogram.shared.webproxy

import com.xbot.kotogram.shared.webproxy.WebProxyHardening.javaScriptString
import kotlin.time.Duration.Companion.milliseconds

// Adapted from Telegram for iOS's WebProxyWebViewCarrier: the bridge object, exposed only once the policy is in place.
internal object WebProxyBridge {
    // Copied from TDLib's td_api.tl, updateWebProxyCarrierClosed.
    const val CLOSE_MESSAGE = """{"t":"close"}"""
    val CloseDelay = 200.milliseconds

    fun script(
        objectName: String,
        nonce: String,
        flag: String,
        sendFunction: String,
    ): String =
        """
        (() => {
          'use strict';
          const send = $sendFunction;
          const nonce = ${javaScriptString(nonce)};
          if (globalThis[${javaScriptString(flag)}] !== true) {
            send({kind: 'hardening', nonce, data: 'failed'});
            return;
          }
          const bridge = {onmessage: null};
          Object.defineProperty(bridge, 'postMessage', {value: value => {
            if (typeof value === 'string') {
              send({kind: 'control', nonce, data: value});
              return;
            }
            let bytes;
            if (value instanceof ArrayBuffer) bytes = new Uint8Array(value);
            else if (ArrayBuffer.isView(value)) bytes = new Uint8Array(value.buffer, value.byteOffset, value.byteLength);
            else throw new TypeError('The bridge accepts strings or binary data');
            let binary = '';
            const chunk = 0x8000;
            for (let i = 0; i < bytes.length; i += chunk) {
              binary += String.fromCharCode(...bytes.subarray(i, Math.min(i + chunk, bytes.length)));
            }
            send({kind: 'binary', nonce, data: btoa(binary)});
          }, enumerable: true});
          Object.seal(bridge);
          Object.defineProperty(globalThis, ${javaScriptString(
            objectName,
        )}, {value: bridge, configurable: false, writable: false});
        })();
        """.trimIndent()

    fun deliveryBody(objectName: String): String =
        """
        const bridge = globalThis[${javaScriptString(objectName)}];
        if (!bridge || typeof bridge.onmessage !== 'function') return false;
        if (kind === 'text') {
          bridge.onmessage({data: payload});
          return true;
        }
        let bytes;
        if (typeof Uint8Array.fromBase64 === 'function') {
          bytes = Uint8Array.fromBase64(payload);
        } else {
          const raw = atob(payload);
          bytes = new Uint8Array(raw.length);
          for (let i = 0; i < raw.length; i++) bytes[i] = raw.charCodeAt(i);
        }
        bridge.onmessage({data: bytes.buffer});
        return true;
        """.trimIndent()
}
