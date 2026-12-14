package com.example.staffportal.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.LocaleListCompat
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.example.staffportal.AppViewModel
import com.example.staffportal.DetailActivity
import com.example.staffportal.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

sealed class Screen(val route: String) {
    data object Splash : Screen("splash")
    data object Login : Screen("login")
    data object Register : Screen("register")
    data object MainContainer : Screen("main_container")
}

sealed class MainTab(val route: String, val labelRes: Int) {
    data object Home : MainTab("tab_home", R.string.bottom_home)
    data object Settings : MainTab("tab_settings", R.string.bottom_settings)
    data object Profile : MainTab("tab_profile", R.string.bottom_profile)
}

@Composable
fun StaffPortalApp(viewModel: AppViewModel) {
    val rootNavController = rememberNavController()

    NavHost(
        navController = rootNavController,
        startDestination = Screen.Splash.route
    ) {
        composable(Screen.Splash.route) {
            SplashScreenView(
                onFinished = {
                    val target = if (viewModel.isAuthenticated) Screen.MainContainer.route else Screen.Login.route
                    rootNavController.navigate(target) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Login.route) {
            LoginScreen(
                viewModel = viewModel,
                onLoginSuccess = {
                    rootNavController.navigate(Screen.MainContainer.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNavigateToRegister = {
                    rootNavController.navigate(Screen.Register.route)
                }
            )
        }

        composable(Screen.Register.route) {
            RegisterScreen(
                viewModel = viewModel,
                onBackToLogin = {
                    rootNavController.popBackStack()
                }
            )
        }

        composable(Screen.MainContainer.route) {
            LaunchedEffect(viewModel.isAuthenticated) {
                if (!viewModel.isAuthenticated) {
                    rootNavController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }

            if (viewModel.isAuthenticated) {
                AuthenticatedMainScreen(
                    viewModel = viewModel,
                    onConfirmLogout = {
                        viewModel.logout()
                        rootNavController.navigate(Screen.Login.route) {
                            popUpTo(Screen.MainContainer.route) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun SplashScreenView(onFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(1800)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colorResource(R.color.brand_primary))
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(colorResource(R.color.brand_accent))
                    .border(2.dp, colorResource(R.color.white), RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.logo_badge_text),
                    color = colorResource(R.color.white),
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    textAlign = TextAlign.Center
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.app_name),
                    color = colorResource(R.color.white),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.splash_subtitle),
                    color = colorResource(R.color.text_muted_light),
                    fontSize = 13.sp
                )
            }

            CircularProgressIndicator(
                color = colorResource(R.color.brand_accent),
                strokeWidth = 3.dp,
                modifier = Modifier.size(36.dp)
            )
        }
    }
}

@Composable
fun LoginScreen(
    viewModel: AppViewModel,
    onLoginSuccess: () -> Unit,
    onNavigateToRegister: () -> Unit
) {
    val context = LocalContext.current
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val errEmpty = stringResource(R.string.error_empty_fields)
    val errInvalid = stringResource(R.string.error_invalid_credentials)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colorResource(R.color.brand_primary))
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.login_title),
                color = colorResource(R.color.white),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.login_subtitle),
                color = colorResource(R.color.text_muted_light),
                fontSize = 13.sp
            )

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                placeholder = { Text(stringResource(R.string.hint_email), color = colorResource(R.color.text_muted_light)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colorResource(R.color.brand_surface),
                    unfocusedContainerColor = colorResource(R.color.brand_surface),
                    focusedBorderColor = colorResource(R.color.brand_accent),
                    unfocusedBorderColor = colorResource(R.color.brand_border),
                    focusedTextColor = colorResource(R.color.white),
                    unfocusedTextColor = colorResource(R.color.white)
                ),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                placeholder = { Text(stringResource(R.string.hint_password), color = colorResource(R.color.text_muted_light)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colorResource(R.color.brand_surface),
                    unfocusedContainerColor = colorResource(R.color.brand_surface),
                    focusedBorderColor = colorResource(R.color.brand_accent),
                    unfocusedBorderColor = colorResource(R.color.brand_border),
                    focusedTextColor = colorResource(R.color.white),
                    unfocusedTextColor = colorResource(R.color.white)
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    if (email.isBlank() || password.isBlank()) {
                        Toast.makeText(context, errEmpty, Toast.LENGTH_SHORT).show()
                    } else if (viewModel.login(email, password)) {
                        onLoginSuccess()
                    } else {
                        Toast.makeText(context, errInvalid, Toast.LENGTH_SHORT).show()
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colorResource(R.color.brand_accent)),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(
                    text = stringResource(R.string.btn_login),
                    color = colorResource(R.color.white),
                    fontWeight = FontWeight.Bold
                )
            }

            TextButton(onClick = onNavigateToRegister) {
                Text(
                    text = stringResource(R.string.link_register),
                    color = colorResource(R.color.text_muted_light),
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
fun RegisterScreen(
    viewModel: AppViewModel,
    onBackToLogin: () -> Unit
) {
    val context = LocalContext.current
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var employeeId by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val errEmpty = stringResource(R.string.error_empty_fields)
    val msgSuccess = stringResource(R.string.msg_register_success)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorResource(R.color.brand_primary))
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
            TextButton(onClick = onBackToLogin) {
                Text(stringResource(R.string.back_to_login), color = colorResource(R.color.text_muted_light))
            }
        }

        Text(
            text = stringResource(R.string.register_title),
            color = colorResource(R.color.white),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        val fieldColors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colorResource(R.color.brand_surface),
            unfocusedContainerColor = colorResource(R.color.brand_surface),
            focusedBorderColor = colorResource(R.color.brand_accent),
            unfocusedBorderColor = colorResource(R.color.brand_border),
            focusedTextColor = colorResource(R.color.white),
            unfocusedTextColor = colorResource(R.color.white)
        )

        Column(
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                placeholder = { Text(stringResource(R.string.hint_fullname), color = colorResource(R.color.text_muted_light)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                placeholder = { Text(stringResource(R.string.hint_reg_email), color = colorResource(R.color.text_muted_light)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = employeeId,
                onValueChange = { employeeId = it },
                placeholder = { Text(stringResource(R.string.hint_employee_id), color = colorResource(R.color.text_muted_light)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                placeholder = { Text(stringResource(R.string.hint_password), color = colorResource(R.color.text_muted_light)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(6.dp))

            Button(
                onClick = {
                    if (viewModel.registerEmployee(fullName, email, employeeId, password)) {
                        Toast.makeText(context, msgSuccess, Toast.LENGTH_SHORT).show()
                        onBackToLogin()
                    } else {
                        Toast.makeText(context, errEmpty, Toast.LENGTH_SHORT).show()
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colorResource(R.color.brand_accent)),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(
                    text = stringResource(R.string.btn_register),
                    color = colorResource(R.color.white),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthenticatedMainScreen(
    viewModel: AppViewModel,
    onConfirmLogout: () -> Unit
) {
    val innerNavController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showLogoutDialog by remember { mutableStateOf(false) }
    var showOptionsMenu by remember { mutableStateOf(false) }

    val navBackStackEntry by innerNavController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: MainTab.Home.route

    val bottomTabs = listOf(MainTab.Home, MainTab.Settings, MainTab.Profile)

    fun navigateSingleTop(route: String) {
        innerNavController.navigate(route) {
            popUpTo(innerNavController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = colorResource(R.color.surface_white),
            title = {
                Text(
                    text = stringResource(R.string.dialog_logout_title),
                    color = colorResource(R.color.danger_red),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.dialog_logout_message),
                    color = colorResource(R.color.text_gray),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(stringResource(R.string.dialog_cancel), color = colorResource(R.color.text_gray))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutDialog = false
                    onConfirmLogout()
                }) {
                    Text(
                        stringResource(R.string.dialog_confirm),
                        color = colorResource(R.color.brand_primary),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = colorResource(R.color.brand_primary),
                modifier = Modifier.width(270.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(vertical = 12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(colorResource(R.color.brand_accent)),
                            contentAlignment = Alignment.Center
                        ) {
                            val initial = viewModel.currentUser?.fullName?.firstOrNull()?.uppercase() ?: "E"
                            Text(
                                text = initial,
                                color = colorResource(R.color.white),
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp
                            )
                        }
                        Text(
                            text = stringResource(R.string.drawer_header_title),
                            color = colorResource(R.color.white),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp
                        )
                    }

                    HorizontalDivider(
                        color = colorResource(R.color.brand_border),
                        modifier = Modifier.padding(vertical = 12.dp)
                    )

                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.nav_home_drawer)) },
                        selected = currentRoute == MainTab.Home.route,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navigateSingleTop(MainTab.Home.route)
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = colorResource(R.color.brand_selected),
                            selectedTextColor = colorResource(R.color.white),
                            unselectedTextColor = colorResource(R.color.white)
                        )
                    )

                    Spacer(Modifier.height(6.dp))

                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.nav_settings_drawer)) },
                        selected = currentRoute == MainTab.Settings.route,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navigateSingleTop(MainTab.Settings.route)
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = colorResource(R.color.brand_selected),
                            selectedTextColor = colorResource(R.color.white),
                            unselectedTextColor = colorResource(R.color.white)
                        )
                    )

                    Spacer(Modifier.height(6.dp))

                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.nav_logout)) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            showLogoutDialog = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = NavigationDrawerItemDefaults.colors(
                            unselectedTextColor = colorResource(R.color.white)
                        )
                    )
                }
            }
        }
    ) {
        val snackbarMsg = stringResource(R.string.snackbar_message)
        val snackbarUndo = stringResource(R.string.snackbar_action)

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        val titleRes = when (currentRoute) {
                            MainTab.Settings.route -> R.string.settings_topbar_title
                            MainTab.Profile.route -> R.string.profile_title
                            else -> R.string.home_topbar_title
                        }
                        Text(
                            text = stringResource(titleRes),
                            color = colorResource(R.color.white),
                            fontSize = 18.sp
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = stringResource(R.string.drawer_header_title),
                                tint = colorResource(R.color.white)
                            )
                        }
                    },
                    actions = {
                        if (currentRoute == MainTab.Settings.route) {
                            Box {
                                IconButton(onClick = { showOptionsMenu = true }) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = stringResource(R.string.menu_options_title),
                                        tint = colorResource(R.color.white)
                                    )
                                }
                                OptionsDropdownMenu(
                                    expanded = showOptionsMenu,
                                    onDismiss = { showOptionsMenu = false },
                                    onOptionSelected = { optionText ->
                                        viewModel.selectedMenuPreference = optionText
                                        showOptionsMenu = false
                                    }
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colorResource(R.color.brand_primary)
                    )
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = colorResource(R.color.bottom_nav_bg)
                ) {
                    bottomTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateSingleTop(tab.route) },
                            icon = {
                                val icon = when (tab) {
                                    MainTab.Home -> Icons.Default.Home
                                    MainTab.Settings -> Icons.Default.Settings
                                    MainTab.Profile -> Icons.Default.Badge
                                }
                                Icon(icon, contentDescription = stringResource(tab.labelRes))
                            },
                            label = {
                                Text(
                                    text = stringResource(tab.labelRes),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = colorResource(R.color.brand_primary),
                                selectedTextColor = colorResource(R.color.brand_primary),
                                unselectedIconColor = colorResource(R.color.text_gray),
                                unselectedTextColor = colorResource(R.color.text_gray)
                            )
                        )
                    }
                }
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                if (currentRoute == MainTab.Home.route) {
                    FloatingActionButton(
                        onClick = {
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    message = snackbarMsg,
                                    actionLabel = snackbarUndo,
                                    duration = SnackbarDuration.Short
                                )
                            }
                        },
                        shape = CircleShape,
                        containerColor = colorResource(R.color.brand_accent),
                        contentColor = colorResource(R.color.white)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.fab_content_desc)
                        )
                    }
                }
            },
            containerColor = colorResource(R.color.bg_light)
        ) { innerPadding ->
            NavHost(
                navController = innerNavController,
                startDestination = MainTab.Home.route,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable(MainTab.Home.route) {
                    HomeTabContent(viewModel = viewModel)
                }
                composable(MainTab.Settings.route) {
                    SettingsTabContent(
                        viewModel = viewModel,
                        onOpenLogoutDialog = { showLogoutDialog = true }
                    )
                }
                composable(MainTab.Profile.route) {
                    ProfileTabContent(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun HomeTabContent(viewModel: AppViewModel) {
    val context = LocalContext.current
    val webUrl = stringResource(R.string.corporate_url)
    val userName = viewModel.currentUser?.fullName ?: stringResource(R.string.user_role_default)
    val employeeId = viewModel.currentUser?.employeeId ?: "EMP-4092"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = colorResource(R.color.surface_white)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(colorResource(R.color.btn_soft_teal_bg))
                        .border(1.5.dp, colorResource(R.color.brand_primary), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.user_avatar_initials),
                        color = colorResource(R.color.brand_primary),
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = userName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = colorResource(R.color.text_dark)
                    )
                    Text(
                        text = stringResource(R.string.lifecycle_prefix, viewModel.currentLifecycleState),
                        color = colorResource(R.color.brand_selected),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = stringResource(R.string.logcat_active),
                        color = colorResource(R.color.text_gray),
                        fontSize = 12.sp
                    )
                }
            }
        }

        OutlinedButton(
            onClick = {
                val explicitIntent = Intent(context, DetailActivity::class.java).apply {
                    putExtra("EXTRA_USER_NAME", userName)
                    putExtra("EXTRA_EMPLOYEE_ID", employeeId)
                }
                context.startActivity(explicitIntent)
            },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, colorResource(R.color.brand_primary)),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = colorResource(R.color.btn_soft_teal_bg),
                contentColor = colorResource(R.color.brand_primary)
            ),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text(stringResource(R.string.btn_explicit_intent), fontWeight = FontWeight.SemiBold)
        }

        OutlinedButton(
            onClick = {
                val implicitIntent = Intent(Intent.ACTION_VIEW, Uri.parse(webUrl))
                context.startActivity(implicitIntent)
            },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, colorResource(R.color.brand_accent)),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = colorResource(R.color.btn_soft_amber_bg),
                contentColor = colorResource(R.color.brand_primary)
            ),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text(stringResource(R.string.btn_implicit_intent), fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun SettingsTabContent(
    viewModel: AppViewModel,
    onOpenLogoutDialog: () -> Unit
) {
    val currentLocales = AppCompatDelegate.getApplicationLocales()
    val isEnglishInitial = remember(currentLocales) {
        !currentLocales.isEmpty && currentLocales[0]?.language == "en"
    }
    var isEnglish by remember { mutableStateOf(isEnglishInitial) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = colorResource(R.color.surface_white)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.language_card_title),
                        fontWeight = FontWeight.Bold,
                        color = colorResource(R.color.text_dark)
                    )
                    Text(
                        text = stringResource(R.string.language_card_subtitle),
                        fontSize = 12.sp,
                        color = colorResource(R.color.text_gray)
                    )
                }

                Switch(
                    checked = isEnglish,
                    onCheckedChange = { checked ->
                        isEnglish = checked
                        val langTag = if (checked) "en" else "es"
                        AppCompatDelegate.setApplicationLocales(
                            LocaleListCompat.forLanguageTags(langTag)
                        )
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colorResource(R.color.white),
                        checkedTrackColor = colorResource(R.color.brand_accent)
                    )
                )
            }
        }

        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = colorResource(R.color.surface_white)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = stringResource(R.string.msg_pref_selected, viewModel.selectedMenuPreference),
                color = colorResource(R.color.brand_primary),
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(16.dp)
            )
        }

        OutlinedButton(
            onClick = onOpenLogoutDialog,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, colorResource(R.color.danger_red)),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text(
                text = stringResource(R.string.nav_logout),
                color = colorResource(R.color.danger_red),
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun OptionsDropdownMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onOptionSelected: (String) -> Unit
) {
    val context = LocalContext.current
    val optProfile = stringResource(R.string.menu_opt_profile)
    val optReset = stringResource(R.string.menu_opt_reset)
    val optAbout = stringResource(R.string.menu_opt_about)
    val options = listOf(optProfile, optReset, optAbout)

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.background(colorResource(R.color.surface_white))
    ) {
        Text(
            text = stringResource(R.string.menu_options_title),
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = colorResource(R.color.text_gray),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        HorizontalDivider()
        options.forEach { option ->
            DropdownMenuItem(
                text = { Text("• $option", color = colorResource(R.color.text_dark)) },
                onClick = {
                    Toast.makeText(context, option, Toast.LENGTH_SHORT).show()
                    onOptionSelected(option)
                }
            )
        }
    }
}

@Composable
fun ProfileTabContent(viewModel: AppViewModel) {
    val user = viewModel.currentUser
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = colorResource(R.color.surface_white)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = user?.fullName ?: stringResource(R.string.user_role_default),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colorResource(R.color.brand_primary)
                )
                Text(
                    text = stringResource(R.string.profile_id_label, user?.employeeId ?: "EMP-4092"),
                    color = colorResource(R.color.text_dark)
                )
                Text(
                    text = stringResource(R.string.profile_email_label, user?.email ?: "empleado@empresa.com"),
                    color = colorResource(R.color.text_dark)
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text(
                    text = stringResource(R.string.profile_pref_label, viewModel.selectedMenuPreference),
                    color = colorResource(R.color.brand_selected),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
