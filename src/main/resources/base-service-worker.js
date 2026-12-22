importScripts("workbox/workbox-sw.js");

workbox.setConfig({ modulePathPrefix: "workbox/" });

self.skipWaiting();
workbox.core.clientsClaim();
workbox.precaching.cleanupOutdatedCaches();
workbox.precaching.precacheAndRoute(self.__WB_MANIFEST);
