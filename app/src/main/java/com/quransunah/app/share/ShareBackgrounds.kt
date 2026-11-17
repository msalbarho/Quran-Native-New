package com.quransunah.app.share

/**
 * The 50 share backgrounds packaged in `assets/share_images`.
 */
object ShareBackgrounds {
    const val ASSET_DIR = "share_images"

    val FILES: List<String> = listOf(
        "m45.webp", "m56.webp", "m67.webp", "m74.webp", "m75.webp",
        "m2.webp", "m3.webp", "m5.webp", "m6.webp", "m7.webp",
        "m8.webp", "m9.webp", "m10.webp", "m11.webp", "m13.webp",
        "m14.webp", "m15.webp", "m17.webp", "m18.webp", "m19.webp",
        "m20.webp", "m21.webp", "m22.webp", "m24.webp", "m25.webp",
        "m76.webp", "m77.webp", "m78.webp", "m79.webp", "m80.webp",
        "m81.webp", "m82.webp", "m83.webp", "m84.webp", "m85.webp",
        "m86.webp", "m87.webp", "m88.webp", "m89.webp", "m90.webp",
        "m91.webp", "m92.webp", "m93.webp", "m94.webp", "m95.webp",
        "m96.webp", "m97.webp", "m98.webp", "m99.webp", "m100.webp",
    )

    fun assetPath(fileName: String): String = "$ASSET_DIR/$fileName"

    fun pick(exclude: String? = null): String {
        val pool = if (exclude == null) FILES else FILES.filter { it != exclude }
        return (pool.ifEmpty { FILES }).random()
    }
}
