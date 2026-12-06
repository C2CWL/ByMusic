@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package c2cw.bymusic.core.designsystem.components

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import c2cw.bymusic.R
import com.sosauce.nekobites.components.NoXFound

@Composable
fun NoResult(
    modifier: Modifier = Modifier
) {
    NoXFound(
        modifier = modifier,
        headlineText = R.string.no_result_found,
        bodyText = R.string.better_luck_next_time,
        icon = R.drawable.search
    )
}