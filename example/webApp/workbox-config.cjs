module.exports = {
  // ComposePWA replaces these two values on every build. Do not change them.
  globDirectory: "set-by-composepwa",
  swDest: "set-by-composepwa",

  globPatterns: [
    "**/*.{html,css,js,json,png,jpg,jpeg,svg,gif,webp,ico,ttf,woff,woff2,wasm,cvr}",
  ],
  maximumFileSizeToCacheInBytes: 10 * 1024 * 1024,
  skipWaiting: true,
  clientsClaim: true,
  cleanupOutdatedCaches: true,
};
