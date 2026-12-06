package br.edu.uea.passanorte.data

import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.HTTP
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface AuthApi {
    @POST("api/v1/tourists")
    suspend fun registerTourist(@Body body: TouristCreate): MeResponse

    @POST("api/v1/session")
    suspend fun login(@Body body: LoginRequest): TokenResponse

    @POST("api/v1/session/refresh")
    suspend fun refresh(@Body body: RefreshRequest): TokenResponse

    @HTTP(method = "DELETE", path = "api/v1/session", hasBody = true)
    suspend fun logout(@Body body: RefreshRequest)

    @GET("api/v1/me")
    suspend fun me(): MeResponse

    @PATCH("api/v1/me")
    suspend fun updateMe(@Body body: MeUpdate): MeResponse

    @GET("api/v1/me/interests")
    suspend fun interests(): InterestsResponse

    @PUT("api/v1/me/interests")
    suspend fun setInterests(@Body body: InterestsResponse): InterestsResponse
}

interface CatalogApi {
    @GET("api/v1/categories")
    suspend fun categories(): ItemList<CategoryOut>

    @GET("api/v1/tourist-spots")
    suspend fun spots(
        @Query("q") query: String? = null,
        @Query("category") categoryId: String? = null,
        @Query("interests") interests: String? = null,
        @Query("lat") lat: Double? = null,
        @Query("lng") lng: Double? = null,
    ): ItemList<TouristSpot>

    @GET("api/v1/tourist-spots/{spot_id}")
    suspend fun spot(@Path("spot_id") spotId: String): TouristSpotDetail

    @GET("api/v1/routes")
    suspend fun routes(): ItemList<RouteOut>

    @GET("api/v1/routes/{route_id}")
    suspend fun route(@Path("route_id") routeId: String): RouteOut

    @GET("api/v1/events")
    suspend fun events(@Query("tourist_spot_id") spotId: String? = null): ItemList<EventOut>
}

interface GamificationApi {
    @GET("api/v1/reward-operations/{operation_id}")
    suspend fun rewardOperation(@Path("operation_id") operationId: String): RewardOperation

    @POST("api/v1/reward-operations/{operation_id}/retry")
    suspend fun retryReward(@Path("operation_id") operationId: String): RewardOperation

    @POST("api/v1/visits")
    suspend fun checkin(@Body body: VisitCreate): VisitResult

    @GET("api/v1/visits")
    suspend fun visits(): ItemList<VisitResult>

    @GET("api/v1/visits/{spot_id}")
    suspend fun visit(@Path("spot_id") spotId: String): VisitResult

    @POST("api/v1/routes/{route_id}/enrollments")
    suspend fun enroll(@Path("route_id") routeId: String): Enrollment

    @DELETE("api/v1/enrollments/{route_id}")
    suspend fun withdraw(@Path("route_id") routeId: String)

    @GET("api/v1/enrollments")
    suspend fun enrollments(): ItemList<Enrollment>

    @GET("api/v1/enrollments/{route_id}")
    suspend fun enrollment(@Path("route_id") routeId: String): Enrollment
}

interface BenefitsApi {
    @GET("api/v1/coupons")
    suspend fun coupons(): ItemList<Coupon>

    @GET("api/v1/coupons/{coupon_id}")
    suspend fun coupon(@Path("coupon_id") id: String): Coupon

    @POST("api/v1/coupons/{coupon_id}/redemptions")
    suspend fun redeem(
        @Path("coupon_id") id: String,
        @Header("Idempotency-Key") key: String,
    ): CouponReceipt

    @GET("api/v1/me/coupons")
    suspend fun myCoupons(): ItemList<CouponReceipt>

    @GET("api/v1/me/balance")
    suspend fun balance(): BalanceResponse
}

interface ChatApi {
    @POST("api/v1/conversations")
    suspend fun createConversation(): ConversationCreated

    @GET("api/v1/conversations/{id}")
    suspend fun conversation(@Path("id") id: String): ConversationOut

    @POST("api/v1/conversations/{id}/messages")
    suspend fun sendMessage(@Path("id") id: String, @Body body: MessageSend): MessageReply
}

interface NotificationsApi {
    @GET("api/v1/notification-preferences")
    suspend fun preferences(): NotificationPreferences

    @PUT("api/v1/notification-preferences")
    suspend fun updatePreferences(@Body preferences: NotificationPreferences): NotificationPreferences

    @POST("api/v1/devices")
    suspend fun register(@Body device: DeviceRegistration): RegisteredDevice

    @DELETE("api/v1/devices/{id}")
    suspend fun unregister(@Path("id") id: String)

    @GET("api/v1/notifications")
    suspend fun notifications(): ItemList<Notification>

    @PATCH("api/v1/notifications/{id}/read")
    suspend fun markRead(@Path("id") id: String): Notification
}

@Serializable
data class NotificationPreferences(val enabled: Boolean)

@Serializable
data class DeviceRegistration(val token: String)

@Serializable
data class RegisteredDevice(val id: String)

@Serializable
data class Notification(
    val id: String,
    val kind: String,
    val sourceId: String? = null,
    val title: String? = null,
    val body: String? = null,
    val createdAt: String? = null,
    val readAt: String? = null,
)
