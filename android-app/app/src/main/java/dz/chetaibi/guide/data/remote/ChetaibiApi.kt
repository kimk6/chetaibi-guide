package dz.chetaibi.guide.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ChetaibiApi {
    @GET("sync")
    suspend fun sync(@Query("sinceVersion") sinceVersion: Int): SyncResponseDto

    @GET("places/{id}")
    suspend fun getPlaceDetail(@Path("id") id: String): PlaceDetailResponseDto

    @POST("community/reviews")
    suspend fun submitReview(@Body body: ReviewSubmitDto): GenericSubmitResponse

    @POST("community/reports")
    suspend fun submitReport(@Body body: ReportSubmitDto): GenericSubmitResponse

    @GET("weather")
    suspend fun getWeather(): WeatherResponseDto

    @GET("hero-moods")
    suspend fun getHeroMoods(): HeroMoodsResponseDto
}
