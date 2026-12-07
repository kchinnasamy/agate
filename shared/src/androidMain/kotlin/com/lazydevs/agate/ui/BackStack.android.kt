package com.lazydevs.agate.ui

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack

@Composable
actual fun rememberAgateBackStack(start: NavKey): MutableList<NavKey> = rememberNavBackStack(start)
