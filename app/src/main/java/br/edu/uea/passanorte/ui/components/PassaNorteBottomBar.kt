package br.edu.uea.passanorte.ui.components

import br.edu.uea.passanorte.ui.theme.Mint
import br.edu.uea.passanorte.ui.theme.GreenDeep
import br.edu.uea.passanorte.ui.theme.DividerBlue
import br.edu.uea.passanorte.ui.theme.AppSurface
import br.edu.uea.passanorte.R
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import br.edu.uea.passanorte.Routes
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.edu.uea.passanorte.ui.theme.BodyText

data class BottomNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val iconSize: Dp = 22.dp
)

internal fun NavHostController.navigateFromBottomBar(route: String) {
    if (currentDestination?.route == route) return
    navigate(route) {
        popUpTo(Routes.HOME) { saveState = route != Routes.HOME }
        launchSingleTop = true
        restoreState = route != Routes.HOME
    }
}

@Composable
fun PassaNorteBottomBar(
    currentRoute: String,
    onNavigate: (String) -> Unit
) {
    val items = listOf(
        BottomNavItem("home", stringResource(R.string.a6_nav_explore), Icons.Rounded.Explore, iconSize = 20.dp),
        BottomNavItem("minhas_rotas", stringResource(R.string.a6_nav_routes), Icons.Rounded.Map, iconSize = 18.dp),
        BottomNavItem("guia_ia", stringResource(R.string.a6_nav_guide), Icons.Rounded.AutoAwesome, iconSize = 22.dp),
        BottomNavItem(Routes.CUPONS, stringResource(R.string.a6_nav_coupons), Icons.Rounded.ConfirmationNumber),
        BottomNavItem("perfil", stringResource(R.string.a6_nav_profile), Icons.Rounded.Person, iconSize = 16.dp)
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppSurface)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = DividerBlue)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .padding(horizontal = 8.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                BottomBarButton(
                    item = item,
                    selected = currentRoute == item.route,
                    onClick = { onNavigate(item.route) }
                )
            }
        }
    }
}

@Composable
private fun RowScope.BottomBarButton(
    item: BottomNavItem,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tint = if (selected) GreenDeep else BodyText
    Column(
        modifier = Modifier
            .weight(1f)
            .selectable(
                selected = selected,
                role = Role.Tab,
                onClick = onClick
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 64.dp, height = 32.dp)
                .clip(RoundedCornerShape(50))
                .background(if (selected) Mint else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(item.iconSize)
            )
        }
        Text(
            text = item.label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.sp,
            color = if (selected) GreenDeep else BodyText
        )
    }
}