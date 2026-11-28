package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.AddEditRenterScreen
import com.example.ui.screens.CreateBillScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MonthlyReportsScreen
import com.example.ui.screens.RenterDetailScreen
import com.example.ui.screens.RenterListScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.RentViewModel

sealed class Screen {
    object Dashboard : Screen()
    object Tenants : Screen()
    object Reports : Screen()
    object Settings : Screen()
    data class CreateBill(val billId: Long? = null, val renterId: Long? = null) : Screen()
    data class AddEditRenter(val renterId: Long? = null) : Screen()
    data class RenterDetail(val renterId: Long) : Screen()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                RentFlowApp()
            }
        }
    }
}

@Composable
fun RentFlowApp(viewModel: RentViewModel = viewModel()) {
    val context = LocalContext.current
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Dashboard) }
    var screenStack by remember { mutableStateOf(listOf<Screen>(Screen.Dashboard)) }
    val snackbarHostState = remember { SnackbarHostState() }

    val userMessage by viewModel.userMessage.collectAsState()

    LaunchedEffect(userMessage) {
        userMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearUserMessage()
        }
    }

    fun navigateTo(screen: Screen) {
        screenStack = screenStack + screen
        currentScreen = screen
    }

    fun navigateBack() {
        if (screenStack.size > 1) {
            val newStack = screenStack.dropLast(1)
            screenStack = newStack
            currentScreen = newStack.last()
        } else {
            currentScreen = Screen.Dashboard
        }
    }

    val isTopLevel = currentScreen is Screen.Dashboard ||
            currentScreen is Screen.Tenants ||
            currentScreen is Screen.Reports ||
            currentScreen is Screen.Settings

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (isTopLevel) {
                NavigationBar(modifier = Modifier.testTag("bottom_nav_bar")) {
                    NavigationBarItem(
                        selected = currentScreen is Screen.Dashboard,
                        onClick = {
                            currentScreen = Screen.Dashboard
                            screenStack = listOf(Screen.Dashboard)
                        },
                        icon = { Icon(Icons.Default.Receipt, contentDescription = "Dashboard") },
                        label = { Text("Bills") },
                        modifier = Modifier.testTag("nav_item_dashboard")
                    )
                    NavigationBarItem(
                        selected = currentScreen is Screen.Tenants,
                        onClick = {
                            currentScreen = Screen.Tenants
                            screenStack = listOf(Screen.Tenants)
                        },
                        icon = { Icon(Icons.Default.People, contentDescription = "Tenants") },
                        label = { Text("Tenants") },
                        modifier = Modifier.testTag("nav_item_tenants")
                    )
                    NavigationBarItem(
                        selected = currentScreen is Screen.Reports,
                        onClick = {
                            currentScreen = Screen.Reports
                            screenStack = listOf(Screen.Reports)
                        },
                        icon = { Icon(Icons.Default.BarChart, contentDescription = "Reports") },
                        label = { Text("Reports") },
                        modifier = Modifier.testTag("nav_item_reports")
                    )
                    NavigationBarItem(
                        selected = currentScreen is Screen.Settings,
                        onClick = {
                            currentScreen = Screen.Settings
                            screenStack = listOf(Screen.Settings)
                        },
                        icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                        label = { Text("Settings") },
                        modifier = Modifier.testTag("nav_item_settings")
                    )
                }
            }
        }
    ) { innerPadding ->
        when (val screen = currentScreen) {
            is Screen.Dashboard -> {
                HomeScreen(
                    viewModel = viewModel,
                    onCreateBillClick = { navigateTo(Screen.CreateBill()) },
                    onEditBillClick = { billId -> navigateTo(Screen.CreateBill(billId = billId)) },
                    onViewRentersClick = { navigateTo(Screen.Tenants) },
                    onManagePropertiesClick = { navigateTo(Screen.Settings) },
                    modifier = Modifier.padding(innerPadding)
                )
            }
            is Screen.Tenants -> {
                RenterListScreen(
                    viewModel = viewModel,
                    onNavigateBack = {
                        currentScreen = Screen.Dashboard
                        screenStack = listOf(Screen.Dashboard)
                    },
                    onAddRenterClick = { navigateTo(Screen.AddEditRenter()) },
                    onRenterClick = { rId -> navigateTo(Screen.RenterDetail(rId)) },
                    onCreateBillForRenter = { rId -> navigateTo(Screen.CreateBill(renterId = rId)) },
                    modifier = Modifier.padding(innerPadding)
                )
            }
            is Screen.Reports -> {
                MonthlyReportsScreen(
                    viewModel = viewModel,
                    onNavigateBack = {
                        currentScreen = Screen.Dashboard
                        screenStack = listOf(Screen.Dashboard)
                    },
                    modifier = Modifier.padding(innerPadding)
                )
            }
            is Screen.Settings -> {
                SettingsScreen(
                    viewModel = viewModel,
                    onNavigateBack = {
                        currentScreen = Screen.Dashboard
                        screenStack = listOf(Screen.Dashboard)
                    },
                    modifier = Modifier.padding(innerPadding)
                )
            }
            is Screen.CreateBill -> {
                CreateBillScreen(
                    viewModel = viewModel,
                    initialBillId = screen.billId,
                    preselectedRenterId = screen.renterId,
                    onNavigateBack = { navigateBack() },
                    onBillSaved = { billId, openSms ->
                        navigateBack()
                    },
                    modifier = Modifier.padding(innerPadding)
                )
            }
            is Screen.AddEditRenter -> {
                AddEditRenterScreen(
                    viewModel = viewModel,
                    renterId = screen.renterId,
                    onNavigateBack = { navigateBack() },
                    modifier = Modifier.padding(innerPadding)
                )
            }
            is Screen.RenterDetail -> {
                RenterDetailScreen(
                    renterId = screen.renterId,
                    viewModel = viewModel,
                    onNavigateBack = { navigateBack() },
                    onEditRenterClick = { rId -> navigateTo(Screen.AddEditRenter(renterId = rId)) },
                    onCreateBillClick = { rId -> navigateTo(Screen.CreateBill(renterId = rId)) },
                    onEditBillClick = { bId -> navigateTo(Screen.CreateBill(billId = bId)) },
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}
