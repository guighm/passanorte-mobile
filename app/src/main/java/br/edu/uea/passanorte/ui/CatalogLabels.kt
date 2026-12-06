package br.edu.uea.passanorte.ui

import br.edu.uea.passanorte.AppLanguage
import br.edu.uea.passanorte.R
import br.edu.uea.passanorte.data.CategoryOut

internal fun CategoryOut.localizedName(): String {
    if (AppLanguage.locale().language != "en") return name
    val label = when (name.trim().lowercase()) {
        "cultura" -> R.string.catalog_category_culture
        "gastronomia" -> R.string.catalog_category_food
        "lazer" -> R.string.catalog_category_leisure
        else -> return name
    }
    return AppLanguage.text(label)
}
