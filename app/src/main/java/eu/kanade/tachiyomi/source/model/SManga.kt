@file:Suppress("PropertyName")

package eu.kanade.tachiyomi.source.model

import kotlinx.serialization.json.JsonObject
import java.io.Serializable

interface SManga : Serializable {

    var url: String

    var title: String

    var artist: String?

    var author: String?

    var description: String?

    var genre: String?

    var status: Int

    var rating: Float

    /**
     * Compatibility setter for newer Keiyoushi / tachiyomix 1.7+ extensions that
     * compile against `SManga.setRating(SManga.Rating)` while keeping
     * `var rating: Float` (`setRating(F)V`) intact for older extensions.
     */
    fun setRating(rating: Rating?) {
        this.rating = rating?.normalized10() ?: -1f
    }

    var thumbnail_url: String?

    var update_strategy: UpdateStrategy

    var initialized: Boolean

    /**
     * Extra metadata associated with the manga.
     *
     * The JSON object is not visible to users and is intended for internal or source-specific
     * purposes. Apps may define their own namespaced keys (e.g., `"mihon.*"`) for sources to populate.
     *
     * @since tachiyomix 1.6
     */
    var memo: JsonObject
        get() = JsonObject(emptyMap())
        set(value) {}

    fun getGenres(): List<String>? {
        return parseSourceGenres(genre)
    }

    fun copy() = create().also {
        it.url = url
        it.title = title
        it.artist = artist
        it.author = author
        it.description = description
        it.genre = genre
        it.status = status
        if (this is SMangaImpl) {
            it.setRating(this.resolveRatingObj())
        } else {
            it.rating = rating
        }
        it.thumbnail_url = thumbnail_url
        it.update_strategy = update_strategy
        it.initialized = initialized
        it.memo = memo
    }

    /**
     * Structured rating model expected by newer Keiyoushi / tachiyomix extensions
     * (`eu.kanade.tachiyomi.source.model.SManga$Rating`).
     */
    data class Rating(
        val value: Float,
        val max: Float = 10f,
        val votes: Int? = null,
    ) : Serializable {
        /** Compatibility constructor for Mihon/Keiyoushi extensions (e.g. MangaFire)
         *  compiled against `SManga$Rating.<init>(ILjava/lang/Integer;)V`. */
        constructor(score: Int, votes: Int?) : this(
            value = score.toFloat(),
            max = if (score > 10) 100f else 10f,
            votes = votes,
        )

        fun normalized10(): Float {
            if (!value.isFinite() || value < 0f || !max.isFinite() || max <= 0f) return -1f
            return ((value / max) * 10f).coerceIn(0f, 10f)
        }

        override fun toString(): String = "Rating(value=$value, max=$max, votes=$votes)"

        companion object {
            @JvmStatic
            fun fromNormalized10(score: Float): Rating? {
                if (!score.isFinite() || score < 0f) return null
                return Rating(value = score, max = 10f, votes = null)
            }

            @JvmStatic
            @JvmOverloads
            fun of(value: Float?, max: Float = 10f, votes: Int? = null): Rating? {
                if (value == null || !value.isFinite() || value < 0f || !max.isFinite() || max <= 0f) return null
                return Rating(value = value, max = max, votes = votes)
            }

            @JvmStatic
            @JvmOverloads
            fun of(value: Double?, max: Double = 10.0, votes: Int? = null): Rating? {
                if (value == null || !value.isFinite() || value < 0.0 || !max.isFinite() || max <= 0.0) return null
                return Rating(value = value.toFloat(), max = max.toFloat(), votes = votes)
            }

            @JvmStatic
            @JvmOverloads
            fun of(value: Int?, max: Int = 10, votes: Int? = null): Rating? {
                if (value == null || value < 0 || max <= 0) return null
                return Rating(value = value.toFloat(), max = max.toFloat(), votes = votes)
            }
        }
    }

    companion object {
        const val UNKNOWN = 0
        const val ONGOING = 1
        const val COMPLETED = 2
        const val LICENSED = 3
        const val PUBLISHING_FINISHED = 4
        const val CANCELLED = 5
        const val ON_HIATUS = 6

        fun create(): SManga {
            return SMangaImpl()
        }
    }
}
