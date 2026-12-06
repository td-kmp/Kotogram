package com.xbot.kotogram.shared.webproxy

import kotlinx.serialization.json.JsonPrimitive

// Copied from Telegram for iOS's WebProxyWebViewHardening: the relay's own policy, applied before the page's code runs.
internal object WebProxyHardening {
    fun contentSecurityPolicy(host: String): String = [
        "default-src 'none'",
        "base-uri 'none'",
        "child-src 'none'",
        "connect-src https://$host wss://$host",
        "font-src 'none'",
        "form-action 'none'",
        "frame-src 'none'",
        "img-src 'none'",
        "manifest-src 'none'",
        "media-src 'none'",
        "object-src 'none'",
        "script-src 'unsafe-inline'",
        "style-src 'none'",
        "worker-src 'none'",
    ].joinToString("; ")

    fun script(
        host: String,
        flag: String,
    ): String =
        """
        (() => {
          'use strict';
          const define = (target, name, descriptor) => {
            if (!target) return;
            try { Object.defineProperty(target, name, descriptor); } catch (error) {}
          };
          const constant = (target, name, value) => define(target, name, {value, configurable: false, writable: false, enumerable: false});
          const unavailable = (target, name) => constant(target, name, undefined);
          let installed = false;
          try {
            const root = document.documentElement || document.appendChild(document.createElement('html'));
            const head = document.head || root.insertBefore(document.createElement('head'), root.firstChild);
            const policy = document.createElement('meta');
            policy.setAttribute('http-equiv', 'Content-Security-Policy');
            policy.setAttribute('content', ${javaScriptString(contentSecurityPolicy(host))});
            head.insertBefore(policy, head.firstChild);
            const prefetch = document.createElement('meta');
            prefetch.setAttribute('http-equiv', 'x-dns-prefetch-control');
            prefetch.setAttribute('content', 'off');
            head.insertBefore(prefetch, policy.nextSibling);
            installed = true;
          } catch (error) {}
          for (const name of ['localStorage', 'sessionStorage', 'indexedDB', 'webkitIndexedDB', 'caches']) unavailable(globalThis, name);
          define(document, 'cookie', {get: () => '', set: () => {}, configurable: false, enumerable: false});
          for (const name of ['Worker', 'SharedWorker', 'BroadcastChannel']) unavailable(globalThis, name);
          unavailable(globalThis.navigator, 'serviceWorker');
          for (const name of ['Audio', 'AudioContext', 'webkitAudioContext', 'OfflineAudioContext', 'webkitOfflineAudioContext', 'RTCPeerConnection', 'webkitRTCPeerConnection']) unavailable(globalThis, name);
          for (const name of ['clipboard', 'mediaDevices', 'geolocation', 'bluetooth', 'usb', 'hid', 'serial', 'credentials', 'getUserMedia', 'webkitGetUserMedia']) unavailable(globalThis.navigator, name);
          constant(globalThis, 'open', () => null);
          constant(globalThis, 'print', () => {});
          constant(globalThis, 'alert', () => {});
          constant(globalThis, 'confirm', () => false);
          constant(globalThis, 'prompt', () => null);
          constant(globalThis, ${javaScriptString(flag)}, installed);
        })();
        """.trimIndent()

    fun javaScriptString(value: String): String = JsonPrimitive(value).toString()
}
