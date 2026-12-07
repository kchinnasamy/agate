package com.lazydevs.agate.ui

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey

/** The navigation back stack, starting at [start]; Android keeps it across process death. */
@Composable
expect fun rememberAgateBackStack(start: NavKey): MutableList<NavKey>
