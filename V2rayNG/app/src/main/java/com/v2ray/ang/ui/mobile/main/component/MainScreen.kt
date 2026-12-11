package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.runtime.Composable
import com.v2ray.ang.ui.mobile.main.MainAction
import com.v2ray.ang.vm.MainViewModel

/**
 * Mobile main screen: the Jagh home screen only. There is no drawer, no
 * server list, and no extra menu — one connect button, the info grid, and
 * the credit line. The [onNavigate] parameter is kept for signature
 * compatibility with the activity; the home screen does not navigate anywhere.
 */
@Composable
fun MainScreen(
    mainViewModel: MainViewModel,
    onAction: (MainAction) -> Unit,
    onNavigate: (MainDestination) -> Unit,
) {
    JaghHomeScreen(mainViewModel = mainViewModel, onAction = onAction)
}
