module.exports = {
  globDirectory: "set-by-composepwa",
  swDest: "set-by-composepwa",

  globPatterns: [],
  maximumFileSizeToCacheInBytes: 10 * 1024 * 1024,
  runtimeCaching: [
    {
      urlPattern: /.+/,
      handler: "StaleWhileRevalidate",
    },
  ],
};
