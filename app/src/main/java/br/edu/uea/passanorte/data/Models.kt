package br.edu.uea.passanorte.data

import kotlinx.serialization.Serializable

// ---------- auth ----------

@Serializable
data class TouristCreate(
    val name: String,
    val surname: String,
    val email: String,
    val password: String,
    val phone: String,
    val countryOfOrigin: String,
    val cpf: String? = null,
    val passport: String? = null,
    val consentVersion: String,
    val acceptTerms: Boolean,
    val acceptPrivacy: Boolean,
    val categoryIds: List<String> = emptyList(),
)

@Serializable
data class LoginRequest(
    val email: String,
    val password: String,
    val panel: Boolean = false,
)

@Serializable
data class RefreshRequest(val refreshToken: String)

@Serializable
data class TokenResponse(
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: Long,
    val tokenType: String = "bearer",
)

@Serializable
data class MeResponse(
    val id: String,
    val role: String,
    val name: String,
    val surname: String,
    val email: String,
    val countryOfOrigin: String,
    val partnerId: String? = null,
    val phone: String? = null,
)

@Serializable
data class MeUpdate(
    val name: String? = null,
    val surname: String? = null,
    val phone: String? = null,
)

@Serializable
data class InterestsResponse(val categoryIds: List<String> = emptyList())

// ---------- catalog ----------

@Serializable
data class CategoryOut(val id: String, val name: String)

@Serializable
data class TouristSpot(
    val id: String,
    val name: String,
    val description: String,
    val latitude: Double,
    val longitude: Double,
    val status: String,
    val address: String? = null,
    val imageUrl: String? = null,
    val durationMinutes: Int? = null,
    val mapsUrl: String,
    val categories: List<CategoryOut> = emptyList(),
)

// Detalhe: TouristSpot + campos extras.
@Serializable
data class TouristSpotDetail(
    val id: String,
    val name: String,
    val description: String,
    val latitude: Double,
    val longitude: Double,
    val status: String,
    val address: String? = null,
    val imageUrl: String? = null,
    val durationMinutes: Int? = null,
    val mapsUrl: String,
    val categories: List<CategoryOut> = emptyList(),
    val toleranceRadiusM: Int = 100,
    val schedule: List<ScheduleWindow> = emptyList(),
    val events: List<EventOut> = emptyList(),
    val timezone: String = "America/Manaus",
)

@Serializable
data class ScheduleWindow(
    val dayOfWeek: Int,
    val opensAt: String? = null,
    val closesAt: String? = null,
    val allDay: Boolean = false,
)

@Serializable
data class EventOut(
    val id: String,
    val touristSpotId: String? = null,
    val title: String? = null,
    val description: String,
    val startsAt: String? = null,
    val occursAt: String? = null,
    val endsAt: String? = null,
    val ticketPrice: Double? = null,
)

@Serializable
data class RouteOut(
    val id: String,
    val name: String,
    val description: String? = null,
    val points: List<String> = emptyList(),
    val categoryIds: List<String> = emptyList(),
    val rewardAmount: Int = 0,
    val isActive: Boolean = true,
)

@Serializable
data class ItemList<T>(
    val items: List<T> = emptyList(),
    val total: Int = 0,
)

// ---------- gamification (visits + enrollments) ----------

@Serializable
data class VisitCreate(
    val touristSpotId: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val accuracyM: Double? = null,
)

@Serializable
data class VisitResult(
    val occurredAt: String? = null,
    val id: String? = null,
    val status: String,
    val touristSpotId: String? = null,
    val distanceM: Double? = null,
    val toleranceM: Int? = null,
    val alreadyVisited: Boolean = false,
    val rewardStatus: String? = null,
    val operationId: String? = null,
    val balance: Long? = null,
    // corpo de rejeição (422) do geofence
    val message: String? = null,
)

@Serializable
data class Enrollment(
    val id: String,
    val routeId: String,
    val routeName: String,
    val status: String,
    val visited: List<String> = emptyList(),
    val pending: List<String> = emptyList(),
    val percent: Double = 0.0,
    val rewardStatus: String? = null,
    val operationId: String? = null,
    val balance: Long? = null,
)

@Serializable
data class RewardOperation(
    val rewardStatus: String,
    val operationId: String? = null,
    val balance: Long? = null,
)

// ---------- benefits ----------

@Serializable
data class BalanceResponse(
    val balance: Long = 0,
    val currency: String = "guarana",
)

// ---------- chatbot ----------

@Serializable
data class ConversationCreated(
    val id: String,
    val userId: String? = null,
    val createdAt: String? = null,
)

@Serializable
data class ConversationMessage(
    val id: String? = null,
    val role: String,
    val content: String,
)

@Serializable
data class ConversationOut(
    val id: String,
    val createdAt: String? = null,
    val messages: List<ConversationMessage> = emptyList(),
)

@Serializable
data class MessageSend(val content: String)

@Serializable
data class ChatReference(
    val sourceType: String? = null,
    val sourceId: String? = null,
    val title: String? = null,
)

@Serializable
data class MessageReply(
    val conversationId: String,
    val messageId: String? = null,
    val reply: String,
    val references: List<ChatReference> = emptyList(),
    val estimatedCost: Double? = null,
)

// ---------- erros ----------

/** Envelope do app {"error":{"code","message","details"}}. */
@Serializable
data class AppErrorEnvelope(val error: AppErrorBody? = null, val message: String? = null)

@Serializable
data class AppErrorBody(
    val code: String = "internal_error",
    val message: String = "Erro inesperado.",
    val details: Map<String, kotlinx.serialization.json.JsonElement> = emptyMap(),
)
