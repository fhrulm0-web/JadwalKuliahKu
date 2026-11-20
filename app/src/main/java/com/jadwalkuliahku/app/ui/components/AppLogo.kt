package com.jadwalkuliahku.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jadwalkuliahku.app.R

@Composable
fun AppLogo(
    modifier: Modifier = Modifier,
    size: Dp = 80.dp
) {
    Image(
        painter = painterResource(id = R.drawable.ic_app_logo),
        contentDescription = "Logo JadwalKuliahKu",
        modifier = modifier.size(size)
    )
}
