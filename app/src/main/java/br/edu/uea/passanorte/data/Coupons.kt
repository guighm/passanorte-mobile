package br.edu.uea.passanorte.data

import kotlinx.serialization.Serializable

@Serializable
data class Coupon(
    val id: String,
    val title: String,
    val partnerName: String,
    val benefit: String,
    val conditions: String,
    val cost: Long,
    val availability: Int,
    val isActive: Boolean,
    val alreadyRedeemed: Boolean,
    val redeemable: Boolean,
)

@Serializable
data class CouponReceipt(
    val id: String,
    val couponId: String,
    val code: String,
    val qrSvg: String,
    val snapshot: CouponSnapshot,
    val cost: Long,
    val status: String,
    val usedAt: String? = null,
)

@Serializable
data class CouponSnapshot(
    val title: String,
    val partnerName: String,
    val benefit: String,
    val conditions: String,
)
