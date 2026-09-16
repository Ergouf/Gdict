package io.github.gdict.ui.webview

object HtmlContentBuilder {

    private val RE_CONTROL_CHARS = Regex("[\\x00-\\x08\\x0b\\x0c\\x0e-\\x1f\\x7f]")
    private val RE_RESOURCE_SRC = Regex("""(?i)(src|background|poster)=["']([^"']*(?:\.png|\.jpg|\.jpeg|\.gif|\.svg|\.webp|\.bmp|\.ico))["']""")
    private val RE_STYLESHEET_HREF = Regex("""(?i)(href)=["']([^"']*\.css(?:[?#][^"']*)?)["']""")
    private val RE_CSS_URL = Regex("""(?i)url\(\s*['"]?([^"')]*(?:\.png|\.jpg|\.jpeg|\.gif|\.svg|\.webp|\.bmp|\.ico|\.ttf|\.woff|\.woff2|\.eot|\.otf|\.css)[^"']*)['"]?\s*\)""")

    /**
     * Places an MDX article in the smallest valid document shell possible.
     *
     * The dictionary's HTML and CSS remain authoritative. The only rewrites
     * are resource URLs that must pass through the platform's MDD resource
     * adapter; no application theme or dictionary-specific renderer is added.
     */
    fun build(
        definition: String,
        css: String,
        resourcePrefix: String = "mdxres://",
        pageBackgroundColor: String? = null
    ): String {
        val bodyContent = rewriteResourceUrls(
            definition.replace(RE_CONTROL_CHARS, ""),
            resourcePrefix
        )
        val dictionaryCss = rewriteResourceUrls(css, resourcePrefix)
        val cssBlock = if (dictionaryCss.isBlank()) "" else "<style>\n$dictionaryCss\n</style>"
        val backgroundBlock = pageBackgroundColor?.let {
            "<style>html, body { background-color: $it !important; }</style>"
        }.orEmpty()

        return """
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
$cssBlock
$backgroundBlock
</head>
<body>
$bodyContent
</body>
</html>
        """.trimIndent()
    }

    private fun rewriteResourceUrls(content: String, resourcePrefix: String): String {
        if (content.isEmpty()) return content

        return content
            .replace(RE_RESOURCE_SRC) { match ->
                val attribute = match.groupValues[1]
                val path = match.groupValues[2]
                "$attribute=\"${prefixResource(path, resourcePrefix)}\""
            }
            .replace(RE_STYLESHEET_HREF) { match ->
                val attribute = match.groupValues[1]
                val path = match.groupValues[2]
                "$attribute=\"${prefixResource(path, resourcePrefix)}\""
            }
            .replace(RE_CSS_URL) { match ->
                val path = match.groupValues[1].trim()
                "url(${prefixResource(path, resourcePrefix)})"
            }
    }

    private fun prefixResource(path: String, resourcePrefix: String): String {
        val lowerPath = path.lowercase()
        return if (
            lowerPath.startsWith("http://") ||
            lowerPath.startsWith("https://") ||
            lowerPath.startsWith("data:") ||
            lowerPath.startsWith("file:") ||
            lowerPath.startsWith("mdxres://")
        ) {
            path
        } else {
            resourcePrefix + path
        }
    }
}
