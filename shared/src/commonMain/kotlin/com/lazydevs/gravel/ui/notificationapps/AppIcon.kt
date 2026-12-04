package com.lazydevs.gravel.ui.notificationapps

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The launcher icon of [packageName] where the platform has one; a neutral tile otherwise. */
@Composable
expect fun AppIcon(packageName: String, modifier: Modifier = Modifier, size: Dp = 36.dp)
