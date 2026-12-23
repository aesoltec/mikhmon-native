package com.aesoltec.mikhmon.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import com.aesoltec.mikhmon.ui.AppViewModel
import kotlinx.coroutines.delay

/**
 * Déconnexion automatique après inactivité, comme le minuteur de `js/mikhmon.js`.
 * Le délai est réglable dans les paramètres (0 = désactivé).
 */
@Composable
fun IdleTimeoutEffect(vm: AppViewModel, content: @Composable () -> Unit) {
    var lastInteraction by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(10_000)
            val minutes = vm.preferences.sessionTimeoutMinutes
            if (minutes > 0 && System.currentTimeMillis() - lastInteraction >= minutes * 60_000L) {
                vm.logoutAdmin()
                break
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial)
                        lastInteraction = System.currentTimeMillis()
                    }
                }
            }
    ) {
        content()
    }
}
