package com.kkphim.app.data.model

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

data class Taxonomy(
    @SerializedName("_id") val id: String? = null,
    val name: String? = null,
    val slug: String? = null,
)

data class Tmdb(
    val id: String? = null,
    val type: String? = null,
    val season: Int? = null,
    @SerializedName("vote_average") val voteAverage: Double = 0.0,
    @SerializedName("vote_count") val voteCount: Int = 0,
)

data class Imdb(
    val id: String? = null,
    @SerializedName("vote_average") val voteAverage: Double = 0.0,
    @SerializedName("vote_count") val voteCount: Int = 0,
)

data class Modified(
    val time: String? = null,
)

data class EpisodeSummary(
    @SerializedName("server_name") val serverName: String? = null,
    @SerializedName("is_ai") val isAi: Boolean = false,
    val name: String? = null,
)

data class Episode(
    val name: String? = null,
    val slug: String? = null,
    val filename: String? = null,
    @SerializedName("link_embed") val linkEmbed: String? = null,
    @SerializedName("link_m3u8") val linkM3u8: String? = null,
)

data class Server(
    @SerializedName("server_name") val serverName: String? = null,
    @SerializedName("is_ai") val isAi: Boolean = false,
    @SerializedName("server_data") val serverData: List<Episode> = emptyList(),
)

data class Movie(
    @SerializedName("_id") val id: String? = null,
    val name: String = "",
    val slug: String = "",
    @SerializedName("origin_name") val originName: String? = null,
    val content: String? = null,
    val type: String? = null,
    val status: String? = null,
    @SerializedName("thumb_url") val thumbUrl: String? = null,
    @SerializedName("poster_url") val posterUrl: String? = null,
    @SerializedName("trailer_url") val trailerUrl: String? = null,
    val time: String? = null,
    @SerializedName("episode_current") val episodeCurrent: String? = null,
    @SerializedName("episode_total") val episodeTotal: String? = null,
    val quality: String? = null,
    val lang: String? = null,
    val year: Int? = null,
    val view: Long? = null,
    val actor: List<String> = emptyList(),
    val director: List<String> = emptyList(),
    val category: List<Taxonomy> = emptyList(),
    val country: List<Taxonomy> = emptyList(),
    val episodes: List<Server> = emptyList(),
    @SerializedName("last_episodes") val lastEpisodes: List<EpisodeSummary> = emptyList(),
    val tmdb: Tmdb? = null,
    val imdb: Imdb? = null,
    val modified: Modified? = null,
) {
    val displayPoster: String?
        get() = posterUrl ?: thumbUrl

    val displayThumb: String?
        get() = thumbUrl ?: posterUrl

    val genresText: String
        get() = category.orEmpty().mapNotNull { it.name }.joinToString(", ")

    val countriesText: String
        get() = country.orEmpty().mapNotNull { it.name }.joinToString(", ")
}

data class Pagination(
    @SerializedName("totalItems") val totalItems: Int = 0,
    @SerializedName("totalItemsPerPage") val totalItemsPerPage: Int = 24,
    @SerializedName("currentPage") val currentPage: Int = 1,
    @SerializedName("totalPages") val totalPages: Int = 1,
    @SerializedName("pageRanges") val pageRanges: Int = 0,
)

data class ListParams(
    val pagination: Pagination? = null,
    val keyword: String? = null,
    @SerializedName("type_slug") val typeSlug: String? = null,
)

data class ListData(
    val items: List<Movie> = emptyList(),
    val params: ListParams? = null,
)

data class ApiListResponse(
    val status: JsonElement? = null,
    val message: String? = null,
    val data: ListData? = null,
    // Dạng phản hồi cũ (legacy)
    val items: List<Movie>? = null,
    val pagination: Pagination? = null,
) {
    val movies: List<Movie>
        get() = data?.items ?: items.orEmpty()

    val pageInfo: Pagination?
        get() = data?.params?.pagination ?: pagination
}

data class TaxonomyResponse(
    val status: JsonElement? = null,
    val data: TaxonomyData? = null,
)

data class TaxonomyData(
    val items: List<Taxonomy> = emptyList(),
)

data class YearItem(
    val year: Int = 0,
)

data class YearData(
    val items: List<YearItem> = emptyList(),
)

data class YearsResponse(
    val status: JsonElement? = null,
    val data: YearData? = null,
)

data class DetailData(
    val item: Movie? = null,
)

data class MovieDetailResponse(
    val status: JsonElement? = null,
    val data: DetailData? = null,
    // Dạng phản hồi cũ (legacy)
    val movie: Movie? = null,
    val episodes: List<Server>? = null,
) {
    val item: Movie?
        get() {
            // Gson không gọi constructor mặc định nên field vắng mặt có thể là null;
            // luôn chuẩn hoá danh sách tập để tránh NPE ở tầng UI.
            val rootEpisodes = episodes.orEmpty()

            data?.item?.let { fromV1 ->
                val itemEpisodes = (fromV1.episodes as List<Server>?).orEmpty()
                return fromV1.copy(
                    episodes = itemEpisodes.ifEmpty { rootEpisodes }.normalizedServers(),
                )
            }

            // Dạng cũ: thông tin phim nằm ở "movie", danh sách tập nằm ở root "episodes".
            return movie?.let { base ->
                val baseEpisodes = (base.episodes as List<Server>?).orEmpty()
                val episodes = if (rootEpisodes.isNotEmpty()) rootEpisodes else baseEpisodes
                base.copy(episodes = episodes.normalizedServers())
            }
        }
}

private fun List<Server>.normalizedServers(): List<Server> =
    map { server -> server.copy(serverData = server.serverData.orEmpty()) }
