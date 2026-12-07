package com.kkphim.app.data.remote

import com.kkphim.app.data.model.ApiListResponse
import com.kkphim.app.data.model.MovieDetailResponse
import com.kkphim.app.data.model.TaxonomyResponse
import com.kkphim.app.data.model.YearsResponse
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Tài liệu API: https://kkphim1.com/api-document
 * Base URL: https://phimapi.com/
 */
interface PhimApi {

    @GET("v1/api/danh-sach")
    suspend fun getLatest(
        @Query("page") page: Int = 1,
        @Query("category") category: String? = null,
        @Query("country") country: String? = null,
        @Query("year") year: String? = null,
        @Query("sort_lang") sortLang: String? = null,
        @Query("sort_field") sortField: String = "modified.time",
        @Query("sort_type") sortType: String = "desc",
    ): ApiListResponse

    @GET("v1/api/danh-sach/{type}")
    suspend fun getByType(
        @Path("type") type: String,
        @Query("page") page: Int = 1,
        @Query("category") category: String? = null,
        @Query("country") country: String? = null,
        @Query("year") year: String? = null,
        @Query("sort_lang") sortLang: String? = null,
    ): ApiListResponse

    @GET("v1/api/phim/{slug}")
    suspend fun getDetail(
        @Path("slug") slug: String,
    ): MovieDetailResponse

    @GET("v1/api/tim-kiem")
    suspend fun search(
        @Query("keyword") keyword: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 24,
    ): ApiListResponse

    @GET("v1/api/the-loai")
    suspend fun getCategories(): TaxonomyResponse

    @GET("v1/api/quoc-gia")
    suspend fun getCountries(): TaxonomyResponse

    @GET("nam-phat-hanh")
    suspend fun getYears(): YearsResponse
}
