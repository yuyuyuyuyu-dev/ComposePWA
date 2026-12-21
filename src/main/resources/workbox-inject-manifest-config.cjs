module.exports = {
  // ComposePWA replaces these three values on every build. Do not change them.
  globDirectory: "set-by-composepwa",
  swDest: "set-by-composepwa",
  swSrc: "set-by-composepwa",

  globPatterns: [
    "**/*.{html,css,js,json,png,jpg,jpeg,svg,gif,webp,ico,ttf,woff,woff2,wasm,cvr}",
  ],
  globIgnores: ["workbox/**"],
  maximumFileSizeToCacheInBytes: 10 * 1024 * 1024,
};
