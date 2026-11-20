package com.jadwalkuliahku.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.jadwalkuliahku.app.ui.courseform.CourseFormScreen
import com.jadwalkuliahku.app.ui.courseform.CourseFormViewModel
import com.jadwalkuliahku.app.ui.onboarding.LocationSetupScreen
import com.jadwalkuliahku.app.ui.onboarding.LocationSetupViewModel
import com.jadwalkuliahku.app.ui.onboarding.WelcomeScreen
import com.jadwalkuliahku.app.ui.settings.SettingsScreen
import com.jadwalkuliahku.app.ui.settings.SettingsViewModel
import com.jadwalkuliahku.app.ui.theme.IndigoPrimary
import com.jadwalkuliahku.app.ui.theme.SapphireBlue
import com.jadwalkuliahku.app.ui.theme.SurfaceCardLight
import com.jadwalkuliahku.app.ui.theme.TextMutedLight
import com.jadwalkuliahku.app.ui.theme.TextPrimaryLight
import com.jadwalkuliahku.app.ui.today.TodayScreen
import com.jadwalkuliahku.app.ui.today.TodayViewModel
import com.jadwalkuliahku.app.ui.weekly.WeeklyScreen
import com.jadwalkuliahku.app.ui.weekly.WeeklyViewModel

object Destinations {
    const val WELCOME = "welcome"
    const val LOCATION_SETUP = "location_setup"
    const val MAIN = "main"
    const val COURSE_FORM = "course_form/{courseId}"

    fun courseForm(courseId: Int = 0): String = "course_form/$courseId"
}

@Composable
fun AppNavigation(
    isLocationConfigured: Boolean,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val startDestination = if (isLocationConfigured) Destinations.MAIN else Destinations.WELCOME

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable(Destinations.WELCOME) {
            WelcomeScreen(
                onStartSetup = {
                    navController.navigate(Destinations.LOCATION_SETUP)
                }
            )
        }

        composable(Destinations.LOCATION_SETUP) {
            val viewModel: LocationSetupViewModel = viewModel(factory = LocationSetupViewModel.Factory)
            LocationSetupScreen(
                viewModel = viewModel,
                onSetupComplete = {
                    navController.navigate(Destinations.MAIN) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(Destinations.MAIN) {
            MainTabsScreen(
                onNavigateToCourseForm = { courseId ->
                    navController.navigate(Destinations.courseForm(courseId))
                }
            )
        }

        composable(
            route = Destinations.COURSE_FORM,
            arguments = listOf(
                navArgument("courseId") {
                    type = NavType.IntType
                    defaultValue = 0
                }
            )
        ) { backStackEntry ->
            val courseId = backStackEntry.arguments?.getInt("courseId") ?: 0
            val viewModel: CourseFormViewModel = viewModel(factory = CourseFormViewModel.Factory)
            CourseFormScreen(
                viewModel = viewModel,
                courseId = courseId,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}

@Composable
fun MainTabsScreen(
    onNavigateToCourseForm: (courseId: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        modifier = modifier,
        bottomBar = {
            NavigationBar(
                containerColor = SurfaceCardLight
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Today,
                            contentDescription = "Hari Ini"
                        )
                    },
                    label = { Text("Hari Ini") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = IndigoPrimary,
                        selectedTextColor = IndigoPrimary,
                        indicatorColor = SapphireBlue.copy(alpha = 0.15f),
                        unselectedIconColor = TextMutedLight,
                        unselectedTextColor = TextMutedLight
                    )
                )

                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = "Mingguan"
                        )
                    },
                    label = { Text("Mingguan") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = IndigoPrimary,
                        selectedTextColor = IndigoPrimary,
                        indicatorColor = SapphireBlue.copy(alpha = 0.15f),
                        unselectedIconColor = TextMutedLight,
                        unselectedTextColor = TextMutedLight
                    )
                )

                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Pengaturan"
                        )
                    },
                    label = { Text("Pengaturan") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = IndigoPrimary,
                        selectedTextColor = IndigoPrimary,
                        indicatorColor = SapphireBlue.copy(alpha = 0.15f),
                        unselectedIconColor = TextMutedLight,
                        unselectedTextColor = TextMutedLight
                    )
                )
            }
        }
    ) { innerPadding ->
        when (selectedTab) {
            0 -> {
                val todayViewModel: TodayViewModel = viewModel(factory = TodayViewModel.Factory)
                TodayScreen(
                    viewModel = todayViewModel,
                    onNavigateToCourseForm = onNavigateToCourseForm,
                    modifier = Modifier.padding(innerPadding)
                )
            }
            1 -> {
                val weeklyViewModel: WeeklyViewModel = viewModel(factory = WeeklyViewModel.Factory)
                WeeklyScreen(
                    viewModel = weeklyViewModel,
                    onNavigateToCourseForm = onNavigateToCourseForm,
                    modifier = Modifier.padding(innerPadding)
                )
            }
            else -> {
                val settingsViewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)
                SettingsScreen(
                    viewModel = settingsViewModel,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}
