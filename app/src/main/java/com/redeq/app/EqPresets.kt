package com.redeq.app

data class EqPreset(
    val id: String,
    val name: String,
    val description: String,
    val preampDb: Float,
    val bandsDb: FloatArray // 10 bands: 32, 64, 125, 250, 500, 1k, 2k, 4k, 8k, 16k Hz
)

object EqPresets {
    val FREQUENCIES = floatArrayOf(
        32f, 64f, 125f, 250f, 500f, 1000f, 2000f, 4000f, 8000f, 16000f
    )

    val FREQ_LABELS = arrayOf(
        "32", "64", "125", "250", "500", "1k", "2k", "4k", "8k", "16k"
    )

    val MUSIC = EqPreset(
        id = "music",
        name = "Музыка",
        description = "Глубокий бас без бочки, чистый вокал и яркие верха",
        preampDb = -6.0f,
        bandsDb = floatArrayOf(6.0f, 5.5f, 2.0f, -0.5f, -1.5f, -0.5f, 1.5f, 3.0f, 5.0f, 6.0f)
    )

    val HYBRID = EqPreset(
        id = "hybrid",
        name = "Гибрид",
        description = "Игры + музыка: плотный саб-бас, чёткие шаги и мягкие верха",
        preampDb = -3.5f,
        bandsDb = floatArrayOf(2.5f, 3.0f, -0.5f, -1.5f, -0.5f, 0.5f, 2.0f, 2.5f, 1.5f, 3.5f)
    )

    val MOVIES = EqPreset(
        id = "movies",
        name = "Фильмы",
        description = "Разборчивая речь, киношный низ и комфортные высокие",
        preampDb = -2.5f,
        bandsDb = floatArrayOf(2.0f, 2.5f, -1.5f, -2.5f, -0.5f, 1.5f, 2.5f, 2.0f, -1.0f, 1.5f)
    )

    val STOCK = EqPreset(
        id = "stock",
        name = "Сток",
        description = "Ровный звук без обработки (0 dB)",
        preampDb = 0.0f,
        bandsDb = floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
    )

    val BUILT_IN: List<EqPreset> = listOf(MUSIC, HYBRID, MOVIES, STOCK)

    fun byId(id: String): EqPreset = BUILT_IN.firstOrNull { it.id == id } ?: MUSIC
}
