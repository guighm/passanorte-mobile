package br.edu.uea.passanorte.data

import android.content.Context

data class SavedRoutePoint(val id: String, val name: String)

internal class SavedRoutePoints(private val context: Context) {
    private fun preferences(userId: String) =
        context.getSharedPreferences("saved_route_points_$userId", Context.MODE_PRIVATE)

    fun list(userId: String): List<SavedRoutePoint> =
        preferences(userId).all.mapNotNull { (id, value) ->
            (value as? String)?.let { SavedRoutePoint(id, it) }
        }.sortedBy { it.name }

    fun save(userId: String, point: SavedRoutePoint): Boolean =
        preferences(userId).edit().putString(point.id, point.name).commit()
}
