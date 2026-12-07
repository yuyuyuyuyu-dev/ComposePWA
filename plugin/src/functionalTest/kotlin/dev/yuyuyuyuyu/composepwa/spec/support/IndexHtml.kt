package dev.yuyuyuyuyu.composepwa.spec.support

val INDEX_HTML =
    """
    <!doctype html>
    <html lang="en">
      <head>
        <meta charset="UTF-8" />
        <meta name="viewport" content="width=device-width, initial-scale=1.0" />
        <title>ComposePWA test web app</title>
      </head>
      <body>
        <script type="application/javascript" src="web-app.js"></script>
      </body>
    </html>

    """.trimIndent()

val INDEX_HTML_WITH_PWA_TAGS =
    """
    <!doctype html>
    <html lang="en">
      <head>
        <meta charset="UTF-8" />
        <meta name="viewport" content="width=device-width, initial-scale=1.0" />
        <title>ComposePWA test web app</title>
        <script
          type="application/javascript"
          src="registerServiceWorker.js"
        ></script>
        <link rel="manifest" href="manifest.json" />
      </head>
      <body>
        <script type="application/javascript" src="web-app.js"></script>
      </body>
    </html>

    """.trimIndent()
