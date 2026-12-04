package com.lazydevs.gravel.ui

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey

/** The navigation back stack, starting at [start]; Android keeps it across process death. */
@Composable
expect fun rememberGravelBackStack(start: NavKey): MutableList<NavKey>
