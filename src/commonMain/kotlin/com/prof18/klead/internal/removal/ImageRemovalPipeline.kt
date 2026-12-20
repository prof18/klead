package com.prof18.klead.internal.removal

import com.fleeksoft.ksoup.nodes.Element
import com.fleeksoft.ksoup.nodes.TextNode
import com.prof18.klead.RemovalRecord
import com.prof18.klead.internal.dom.SMALL_IMAGE_MAX_DIMENSION
import com.prof18.klead.internal.dom.hasLargeResponsiveSource

internal object ImageRemovalPipeline {
    fun apply(
        content: Element,
        metadataImage: String?,
        debug: MutableList<RemovalRecord>,
        hintFor: (Element) -> String,
        checkCancelled: () -> Unit = {},
    ) {
        checkCancelled()
        removeSmallImages(content, debug, checkCancelled)
        checkCancelled()
        deduplicateImages(content, debug, checkCancelled)
        checkCancelled()
        removeCoverImage(content, metadataImage, debug, hintFor, checkCancelled)
    }

    private fun removeSmallImages(content: Element, debug: MutableList<RemovalRecord>, checkCancelled: () -> Unit) {
        for (image in content.select("img").toList()) {
            checkCancelled()
            if (image.isSmallImage() && !image.isLinkedAuthorImage()) {
                recordAndRemove(image, debug, "removeSmallImages", "img", "small image dimensions")
            }
        }
    }

    private fun deduplicateImages(content: Element, debug: MutableList<RemovalRecord>, checkCancelled: () -> Unit) {
        val seen = mutableMapOf<String, Element>()
        val seenVariants = mutableMapOf<String, Element>()
        // Per figure: re-searching every ancestor figure for a caption per duplicate image was quadratic.
        val figureHasCaption = HashMap<Element, Boolean>()
        val paragraphHasText = HashMap<Element, Boolean>()
        // Per ancestor: images sharing a file name each re-measured the text of every shared ancestor. Removing
        // images cannot change a wrapper's verdict (images carry no text and count as visual children).
        val visualOnlyWrappers = HashMap<Element, Boolean>()
        for (image in content.select("img[src]").toList()) {
            checkCancelled()
            if (!image.isDeduplicableImage(paragraphHasText)) continue
            val key = image.imageKey() ?: continue
            val firstImage = seen[key]
            if (firstImage == null) {
                seen[key] = image
            } else if (!image.isRepeatedCaptionedFigureImage(firstImage, figureHasCaption)) {
                recordAndRemove(image, debug, "deduplicateImages", "img[src]", "duplicate image")
                continue
            }

            val variantKey = imageVariantKey(key) ?: continue
            val firstVariant = seenVariants[variantKey]
            if (firstVariant == null) {
                seenVariants[variantKey] = image
            } else if (
                image.isSameVisualImageVariant(firstVariant, visualOnlyWrappers) &&
                !image.isRepeatedCaptionedFigureImage(firstVariant, figureHasCaption)
            ) {
                recordAndRemove(image, debug, "deduplicateImages", "img[src]", "duplicate image variant")
            }
        }
    }

    private fun removeCoverImage(
        content: Element,
        metadataImage: String?,
        debug: MutableList<RemovalRecord>,
        hintFor: (Element) -> String,
        checkCancelled: () -> Unit,
    ) {
        val coverKey = metadataImage?.trim()?.takeIf { it.isNotBlank() } ?: return
        for (image in content.select("img[src]").toList()) {
            checkCancelled()
            val key = image.imageKey() ?: continue
            if (key == coverKey) {
                if (image.hasVisibleImageCaption()) continue
                val target = image.coverImageRemovalTarget(content)
                if (!target.hasCoverImageHint(image, hintFor)) continue
                recordAndRemove(
                    target,
                    debug,
                    "removeCoverImage",
                    coverImageSelector(target),
                    "duplicates metadata image",
                )
            }
        }
    }

    private fun Element.coverImageRemovalTarget(root: Element): Element {
        var target = this
        var current = parent()
        while (current != null && current != root && current.isVisualOnlyImageWrapper()) {
            target = current
            current = current.parent()
        }
        return target
    }

    private fun Element.isVisualOnlyImageWrapper(): Boolean {
        if (normalName() !in VISUAL_IMAGE_WRAPPER_TAGS) return false
        if (text().trim().isNotBlank()) return false
        return children().all { child ->
            child.normalName() in VISUAL_IMAGE_WRAPPER_TAGS ||
                child.normalName() in VISUAL_IMAGE_LEAF_TAGS
        }
    }

    // An <img> has no text, so "text outside this image" is the paragraph's own text: computed once per
    // paragraph instead of once per image, which was quadratic for paragraphs holding many images.
    private fun Element.isDeduplicableImage(paragraphHasText: MutableMap<Element, Boolean>): Boolean {
        val parent = parent() ?: return true
        if (parent.normalName() != "p") return true
        return !paragraphHasText.getOrPut(parent) { parent.textOutside(this).isNotBlank() }
    }

    private fun Element.isRepeatedCaptionedFigureImage(
        firstImage: Element,
        figureHasCaption: MutableMap<Element, Boolean>,
    ): Boolean {
        val figure = captionedFigureAncestor(figureHasCaption) ?: return false
        val firstFigure = firstImage.captionedFigureAncestor(figureHasCaption) ?: return false
        return figure !== firstFigure
    }

    private fun Element.isSameVisualImageVariant(
        firstImage: Element,
        visualOnlyWrappers: MutableMap<Element, Boolean>,
    ): Boolean {
        val firstParents = firstImage.parents().toHashSet()
        var current = parent()
        while (current != null) {
            val wrapper = current
            if (visualOnlyWrappers.getOrPut(
                    wrapper,
                ) { wrapper.isVisualOnlyImageWrapper() } && wrapper in firstParents
            ) {
                return true
            }
            current = current.parent()
        }
        return false
    }

    private fun Element.captionedFigureAncestor(figureHasCaption: MutableMap<Element, Boolean>): Element? =
        parents().firstOrNull { ancestor ->
            ancestor.normalName() == "figure" &&
                figureHasCaption.getOrPut(ancestor) { ancestor.selectFirst("figcaption") != null }
        }

    private fun Element.hasVisibleImageCaption(): Boolean = parents().any { figure ->
        figure.normalName() == "figure" &&
            figure.select("figcaption, [class*=caption], [class*=credit], [id*=caption], [id*=credit]")
                .any { it.text().trim().isNotBlank() }
    }

    private fun Element.textOutside(excluded: Element): String =
        childNodes().filterNot { it === excluded }.joinToString(" ") { node ->
            when (node) {
                is TextNode -> node.text()
                is Element -> node.text()
                else -> ""
            }
        }.trim()

    private fun Element.hasCoverImageHint(image: Element, hintFor: (Element) -> String): Boolean {
        val hints = listOfNotNull(
            hintFor(this),
            parent()?.let(hintFor),
            hintFor(image),
        ).joinToString(" ")
        return COVER_IMAGE_HINTS.any { it in hints }
    }

    private fun Element.imageKey(): String? = replacementImageSource()
        ?: absUrl("src").ifBlank { attr("src").trim() }.ifBlank { null }

    private fun Element.replacementImageSource(): String? {
        val lazySource = firstAttr(
            "data-src",
            "data-original",
            "data-original-src",
            "data-lazy-src",
            "data-url",
            "data-image-loader",
        )
        // A lazy attribute repeating the src (The Hindu sets data-original to the same 1x1 spacer) names the
        // placeholder, not the image, and would make every such image a duplicate of the first.
        if (lazySource != null && lazySource != attr("src").trim()) return lazySource

        val pictureSrcset = parents().firstOrNull { it.normalName() == "picture" }
            ?.selectFirst("source[srcset], source[srcSet], source[data-srcset]")
            // A lazy source's srcset is an inline placeholder shared by every picture of the same size
            // (Brightspot), so its data-srcset names the image.
            ?.firstAttr("data-srcset", "srcset", "srcSet")
        pictureSrcset?.let(::largestSrcsetUrl)?.let { return it }

        // A lazy image whose src is an inline placeholder is the image named by its own srcset, so a
        // <noscript> fallback of the same picture (Sportskeeda) is recognized as its duplicate.
        if (!attr("src").trim().startsWith("data:", ignoreCase = true)) return null
        return firstAttr("data-srcset", "data-lazy-srcset", "srcset", "srcSet")?.let(::largestSrcsetUrl)
    }

    private fun Element.firstAttr(vararg names: String): String? = names.firstNotNullOfOrNull { name ->
        absUrl(name).ifBlank { attr(name).trim() }.ifBlank { null }
    }

    private fun largestSrcsetUrl(srcset: String): String? = srcset.split(srcsetDelimiter)
        .mapNotNull { candidate ->
            val parts = candidate.trim().split(WHITESPACE_PATTERN)
            val url = parts.firstOrNull()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val width = parts.getOrNull(1)?.removeSuffix("w")?.toIntOrNull()
                ?: parts.getOrNull(1)?.removeSuffix("x")?.toDoubleOrNull()?.times(1_000)?.toInt()
                ?: 0
            url to width
        }
        .maxByOrNull { it.second }
        ?.first

    private fun imageVariantKey(source: String): String? {
        val candidate = source
            .substringBefore(",")
            .trim()
            .split(WHITESPACE_PATTERN)
            .firstOrNull()
            ?.substringBefore("#")
            ?: return null
        // Next.js serves every image from /_next/image and names the real one in its url parameter.
        val url = (candidate.nextImageTarget() ?: candidate.substringBefore("?")).trimEnd('/')
        return url.substringAfterLast('/').lowercase().ifBlank { null }
    }

    private fun String.nextImageTarget(): String? {
        if (!substringBefore("?").endsWith("/_next/image")) return null
        val target = substringAfter("?", "").split('&')
            .firstOrNull { it.startsWith("url=") }
            ?.removePrefix("url=")
            ?.replace("%2F", "/", ignoreCase = true)
            ?: return null
        return target.substringBefore("%3F").substringBefore("?").ifBlank { null }
    }

    private fun coverImageSelector(element: Element): String = when {
        element.id().isNotBlank() -> "#${element.id()}"
        element.className().isNotBlank() -> ".${element.classNames().joinToString(".")}"
        else -> element.normalName()
    }

    private fun Element.isSmallImage(): Boolean {
        val width = dimension("width")
        val height = dimension("height")
        return width != null &&
            height != null &&
            width > 0 &&
            height > 0 &&
            width <= SMALL_IMAGE_MAX_DIMENSION &&
            height <= SMALL_IMAGE_MAX_DIMENSION &&
            !hasLargeResponsiveSource()
    }

    private fun Element.isLinkedAuthorImage(): Boolean {
        if (attr("alt").trim().isBlank()) return false
        val link = parent()?.takeIf { it.normalName() == "a" } ?: return false
        val href = link.attr("href").trim().lowercase()
        if (href.isBlank()) return false
        return link.attr("rel").contains("author", ignoreCase = true) ||
            "/author" in href ||
            href.startsWith("/@") ||
            href.contains("/@")
    }

    private fun Element.dimension(name: String): Int? = attr(name).dimensionValue()
        ?: styleDimensionPattern(name)
            .find(attr("style"))
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()

    private fun styleDimensionPattern(name: String): Regex = when (name) {
        "width" -> WIDTH_STYLE_DIMENSION_PATTERN
        "height" -> HEIGHT_STYLE_DIMENSION_PATTERN
        else -> Regex("""$name\s*:\s*(\d+)px""", RegexOption.IGNORE_CASE)
    }

    private fun String.dimensionValue(): Int? =
        DIMENSION_VALUE_PATTERN.find(this)?.groupValues?.getOrNull(1)?.toIntOrNull()

    private val VISUAL_IMAGE_WRAPPER_TAGS = setOf(
        "a",
        "div",
        "figure",
        "picture",
        "span",
    )

    private val VISUAL_IMAGE_LEAF_TAGS = setOf(
        "img",
        "source",
    )

    private val COVER_IMAGE_HINTS = listOf(
        "post-thumbnail",
        "featured",
        "hero",
        "cover",
        "wp-post-image",
        "image-link",
    )

    private val DIMENSION_VALUE_PATTERN = Regex("""^\s*(\d+)""")
    private val srcsetDelimiter = Regex(""",\s+""")
    private val WHITESPACE_PATTERN = Regex("""\s+""")

    // Not border-width, min-width, line-height and the like.
    private val WIDTH_STYLE_DIMENSION_PATTERN = Regex("""(?<![\w-])width\s*:\s*(\d+)px""", RegexOption.IGNORE_CASE)
    private val HEIGHT_STYLE_DIMENSION_PATTERN = Regex("""(?<![\w-])height\s*:\s*(\d+)px""", RegexOption.IGNORE_CASE)
}
