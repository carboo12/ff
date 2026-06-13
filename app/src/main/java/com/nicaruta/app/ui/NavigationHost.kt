package com.nicaruta.app.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.nicaruta.app.features.cliente.ui.ClienteScreen
import com.nicaruta.app.features.transportista.ui.TransportistaScreen
import com.nicaruta.app.features.admin.ui.AdminDashboardScreen
import com.nicaruta.app.features.admin.ui.DocsScreen
import com.nicaruta.app.features.perfil.ui.PerfilScreen
import com.nicaruta.app.viewmodel.NicaRutaViewModel
import com.nicaruta.app.viewmodel.UserRole

/**
 * Immutable Navigation State representing the active route/destination in the applet.
 */
sealed class NavigationState {
    object ClienteDestination : NavigationState()
    object TransportistaDestination : NavigationState()
    object AdminDestination : NavigationState()
    object DocsDestination : NavigationState()
    object PerfilDestination : NavigationState()
}

private fun getNavigationIndex(state: NavigationState): Int {
    return when (state) {
        is NavigationState.ClienteDestination -> 0
        is NavigationState.TransportistaDestination -> 1
        is NavigationState.AdminDestination -> 2
        is NavigationState.DocsDestination -> 3
        is NavigationState.PerfilDestination -> 4
    }
}

/**
 * Centralized NavigationHost that dictates entry point and screen composition
 * using the immutable user role navigation state.
 */
@Composable
fun NavigationHost(
    currentRole: UserRole,
    viewModel: NicaRutaViewModel,
    modifier: Modifier = Modifier
) {
    // Map the user role to an immutable navigation state
    val navigationState = when (currentRole) {
        UserRole.CLIENTE -> NavigationState.ClienteDestination
        UserRole.TRANSPORTISTA -> NavigationState.TransportistaDestination
        UserRole.ADMIN -> NavigationState.AdminDestination
        UserRole.DOCS -> NavigationState.DocsDestination
        UserRole.PERFIL -> NavigationState.PerfilDestination
    }

    AnimatedContent(
        targetState = navigationState,
        transitionSpec = {
            val initialIndex = getNavigationIndex(initialState)
            val targetIndex = getNavigationIndex(targetState)
            
            if (targetIndex > initialIndex) {
                // Moving forward: Slide in from right (with scale), Slide out to left (with scale)
                (slideInHorizontally(
                    animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioLowBouncy),
                    initialOffsetX = { fullWidth -> (fullWidth * 0.15f).toInt() }
                ) + scaleIn(
                    initialScale = 0.95f,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioLowBouncy)
                ) + fadeIn(
                    animationSpec = spring(stiffness = Spring.StiffnessMedium)
                )).togetherWith(
                    slideOutHorizontally(
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        targetOffsetX = { fullWidth -> (-fullWidth * 0.15f).toInt() }
                    ) + scaleOut(
                        targetScale = 0.95f,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium)
                    ) + fadeOut(
                        animationSpec = spring(stiffness = Spring.StiffnessMedium)
                    )
                )
            } else {
                // Moving backward: Slide in from left (with scale), Slide out to right (with scale)
                (slideInHorizontally(
                    animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioLowBouncy),
                    initialOffsetX = { fullWidth -> (-fullWidth * 0.15f).toInt() }
                ) + scaleIn(
                    initialScale = 0.95f,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioLowBouncy)
                ) + fadeIn(
                    animationSpec = spring(stiffness = Spring.StiffnessMedium)
                )).togetherWith(
                    slideOutHorizontally(
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        targetOffsetX = { fullWidth -> (fullWidth * 0.15f).toInt() }
                    ) + scaleOut(
                        targetScale = 0.95f,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium)
                    ) + fadeOut(
                        animationSpec = spring(stiffness = Spring.StiffnessMedium)
                    )
                )
            }
        },
        label = "navigation_host_transition",
        modifier = modifier.fillMaxSize()
    ) { state ->
        when (state) {
            is NavigationState.ClienteDestination -> {
                ClienteScreen(
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxSize()
                )
            }
            is NavigationState.TransportistaDestination -> {
                TransportistaScreen(
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxSize()
                )
            }
            is NavigationState.AdminDestination -> {
                AdminDashboardScreen(
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxSize()
                )
            }
            is NavigationState.DocsDestination -> {
                DocsScreen(
                    modifier = Modifier.fillMaxSize()
                )
            }
            is NavigationState.PerfilDestination -> {
                PerfilScreen(
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
