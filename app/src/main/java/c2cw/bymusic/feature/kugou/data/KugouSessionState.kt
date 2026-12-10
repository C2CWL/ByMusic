package c2cw.bymusic.feature.kugou.data

/** UI-visible session identity; never expose the token to the discovery layer. */
internal data class KugouSessionState(val user: String? = null, val generation: Long = 0) {
    fun replacedBy(user: String?): KugouSessionState =
        KugouSessionState(user, generation + 1)
}
