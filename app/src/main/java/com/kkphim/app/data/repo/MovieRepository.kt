package com.kkphim.app.data.repo

import com.kkphim.app.data.model.ApiListResponse
import com.kkphim.app.data.model.Movie
import com.kkphim.app.data.model.MovieDetailResponse
import com.kkphim.app.data.remote.PhimApi

class MovieRepository(
    private val api: PhimApi,
) {

    suspend fun latest(
        page: Int = 1,
        category: String? = null,
        country: String? = null,
        year: String? = null,
    ): ApiListResponse = api.getLatest(
        page = page,
        category = category,
        country = country,
        year = year,
    )

    suspend fun byType(
        type: String,
        page: Int = 1,
        category: String? = null,
        country: String? = null,
        year: String? = null,
    ): ApiListResponse = api.getByType(
        type = type,
        page = page,
        category = category,
        country = country,
        year = year,
    )

    suspend fun discover(
        page: Int,
        type: String?,
        category: String?,
        country: String?,
        year: String?,
    ): ApiListResponse {
        return if (type.isNullOrBlank()) {
            latest(page = page, category = category, country = country, year = year)
        } else {
            byType(
                type = type,
                page = page,
                category = category,
                country = country,
                year = year,
            )
        }
    }

    suspend fun detail(slug: String): Movie? = api.getDetail(slug).item

    suspend fun search(keyword: String, page: Int, limit: Int = 24): ApiListResponse =
        api.search(keyword = keyword, page = page, limit = limit)

    suspend fun categories() = api.getCategories().data?.items.orEmpty()

    suspend fun countries() = api.getCountries().data?.items.orEmpty()

    suspend fun years() = api.getYears().data?.items
        ?.map { it.year }
        ?.filter { it > 0 }
        ?.distinct()
        ?.sortedDescending()
        .orEmpty()
}
