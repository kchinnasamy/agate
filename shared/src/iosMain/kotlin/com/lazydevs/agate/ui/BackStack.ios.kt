package com.lazydevs.agate.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavKey

@Composable
actual fun rememberAgateBackStack(start: NavKey): MutableList<NavKey> = remember { mutableStateListOf(start) }
