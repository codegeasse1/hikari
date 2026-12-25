@file:Suppress("PropertyName")

package eu.kanade.tachiyomi.source.model

import kotlinx.serialization.json.JsonObject

class SMangaImpl : SManga {

    override lateinit var url: String

    override lateinit var title: String

    override var artist: String? = null

    override var author: String? = null

    override var description: String? = null

    override var genre: String? = null

    override var status: Int = 0

    private var ratingObj: SManga.Rating? = null

    override var rating: Float = -1f
        set(value) {
            field = value
            val cur = ratingObj
            if (cur != null && cur.normalized10() != value) {
                ratingObj = null
            }
        }

    override fun setRating(rating: SManga.Rating?) {
        this.ratingObj = rating
        this.rating = rating?.normalized10() ?: -1f
    }

    /** Called by the build-time bytecode bridge `getRating()LSManga$Rating;` so
     *  extensions compiled against `tachiyomix 1.7+` receive the original
     *  `Rating(value, max, votes)` object while older extensions keep `getRating()F`. */
    fun resolveRatingObj(): SManga.Rating? =
        ratingObj ?: SManga.Rating.fromNormalized10(rating)

    override var thumbnail_url: String? = null

    override var update_strategy: UpdateStrategy = UpdateStrategy.ALWAYS_UPDATE

    override var initialized: Boolean = false

    override var memo: JsonObject = JsonObject(emptyMap())
}
