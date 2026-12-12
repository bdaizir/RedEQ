package com.redeq.app

data class EqPreset(
    val id: String,
    val name: String,
    val description: String,
    val preampDb: Float,
    val bandsDb: FloatArray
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

    val POP = EqPreset(
        id = "pop",
        name = "Поп",
        description = "Сбалансированный V-профиль, чистый вокал и лёгкий блеск",
        preampDb = -3.0f,
        bandsDb = floatArrayOf(1.5f, 3.0f, 2.5f, 0.5f, -0.5f, 0.0f, 1.5f, 2.5f, 2.0f, 1.5f)
    )

    val ROCK = EqPreset(
        id = "rock",
        name = "Рок",
        description = "Плотные гитары, собранный бас и выразительные тарелки",
        preampDb = -4.0f,
        bandsDb = floatArrayOf(4.0f, 3.0f, 1.0f, -1.0f, -1.5f, 0.5f, 2.5f, 3.5f, 4.0f, 3.5f)
    )

    val HIPHOP = EqPreset(
        id = "hiphop",
        name = "Хип-хоп",
        description = "Мощный саб-бас, чёткий бит и разборчивый речитатив",
        preampDb = -6.0f,
        bandsDb = floatArrayOf(6.0f, 5.5f, 3.0f, 0.0f, -1.5f, -1.0f, 1.0f, 2.0f, 3.0f, 2.5f)
    )

    val EDM = EqPreset(
        id = "edm",
        name = "Электроника",
        description = "Глубокий клубный бас и энергичные высокие частоты",
        preampDb = -5.5f,
        bandsDb = floatArrayOf(5.5f, 5.0f, 2.0f, -1.0f, -2.0f, 0.0f, 1.5f, 3.5f, 4.5f, 5.0f)
    )

    val JAZZ = EqPreset(
        id = "jazz",
        name = "Джаз",
        description = "Тёплый контрабас, натуральная середина и мягкие верха",
        preampDb = -2.5f,
        bandsDb = floatArrayOf(2.0f, 2.5f, 1.0f, 1.5f, 0.0f, 0.0f, 1.0f, 2.0f, 2.5f, 1.5f)
    )

    val CLASSICAL = EqPreset(
        id = "classical",
        name = "Классика",
        description = "Широкая сцена и естественный баланс струнных",
        preampDb = -2.5f,
        bandsDb = floatArrayOf(1.5f, 1.0f, 0.0f, 0.0f, -0.5f, 0.0f, 0.5f, 1.5f, 2.0f, 2.5f)
    )

    val METAL = EqPreset(
        id = "metal",
        name = "Метал",
        description = "Быстрая атака, поджатая середина и агрессивный верх",
        preampDb = -4.5f,
        bandsDb = floatArrayOf(4.5f, 4.0f, 1.0f, -2.0f, -2.5f, 0.0f, 3.0f, 4.5f, 4.0f, 3.5f)
    )

    val RNB = EqPreset(
        id = "rnb",
        name = "R&B / Соул",
        description = "Бархатный низ, выдвинутый вокал и мягкие высокие",
        preampDb = -4.5f,
        bandsDb = floatArrayOf(4.5f, 4.0f, 1.5f, 0.5f, -0.5f, 1.0f, 2.0f, 1.5f, 2.0f, 2.5f)
    )

    val ACOUSTIC = EqPreset(
        id = "acoustic",
        name = "Акустика",
        description = "Чистый голос и естественное звучание живых инструментов",
        preampDb = -3.0f,
        bandsDb = floatArrayOf(1.0f, 1.5f, 0.5f, -1.0f, 0.5f, 2.0f, 3.0f, 2.5f, 1.5f, 2.0f)
    )

    val LOFI = EqPreset(
        id = "lofi",
        name = "Lo-Fi",
        description = "Тёплый винтажный тон, мягкий бас и приглушённый верх",
        preampDb = -3.0f,
        bandsDb = floatArrayOf(2.5f, 3.0f, 2.0f, 1.0f, 0.5f, 0.0f, -1.0f, -2.0f, -3.5f, -4.5f)
    )

    val GENERAL: List<EqPreset> = listOf(MUSIC, HYBRID, MOVIES, STOCK)
    val GENRES: List<EqPreset> = listOf(
        POP, ROCK, HIPHOP, EDM, JAZZ, CLASSICAL, METAL, RNB, ACOUSTIC, LOFI
    )
    val BUILT_IN: List<EqPreset> = GENERAL + GENRES

    fun byId(id: String): EqPreset = BUILT_IN.firstOrNull { it.id == id } ?: MUSIC
}
