package c2cw.bymusic.core.designsystem

/** Stable IDs are stored in preferences and backups. */
enum class PlaybackPageStyle(val id: String) {
    CLASSIC("classic"),
    VINYL("vinyl"),
    IMMERSIVE("immersive"),
    COVER("cover");

    companion object {
        fun restore(id: String?, oldTurntable: Boolean?): PlaybackPageStyle =
            entries.firstOrNull { it.id == id } ?: if (oldTurntable == false) CLASSIC else VINYL
    }
}
