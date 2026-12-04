package com.lazydevs.gravel.ui

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack

@Composable
actual fun rememberGravelBackStack(start: NavKey): MutableList<NavKey> = rememberNavBackStack(start)
