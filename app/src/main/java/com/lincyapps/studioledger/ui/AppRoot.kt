package com.lincyapps.studioledger.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.lincyapps.studioledger.data.BillType
import com.lincyapps.studioledger.data.Repository
import com.lincyapps.studioledger.ui.bills.BillDetailScreen
import com.lincyapps.studioledger.ui.bills.BillEditorScreen
import com.lincyapps.studioledger.ui.bills.BillsScreen
import com.lincyapps.studioledger.ui.bookings.BookingDetailScreen
import com.lincyapps.studioledger.ui.bookings.BookingEditScreen
import com.lincyapps.studioledger.ui.bookings.CalendarScreen
import com.lincyapps.studioledger.ui.clients.ClientDetailScreen
import com.lincyapps.studioledger.ui.clients.ClientEditScreen
import com.lincyapps.studioledger.ui.clients.ClientsScreen
import com.lincyapps.studioledger.ui.home.HomeScreen
import com.lincyapps.studioledger.ui.more.BackupScreen
import com.lincyapps.studioledger.ui.more.BillSettingsScreen
import com.lincyapps.studioledger.ui.more.EnquiriesScreen
import com.lincyapps.studioledger.ui.more.EnquiryEditScreen
import com.lincyapps.studioledger.ui.more.MoreScreen
import com.lincyapps.studioledger.ui.more.OnboardingScreen
import com.lincyapps.studioledger.ui.more.ProfileScreen
import com.lincyapps.studioledger.ui.more.ServicesScreen

val LocalRepo = staticCompositionLocalOf<Repository> { error("Repository not provided") }

/**
 * Route contract. Optional args are passed as query params; "" means absent.
 * Screens receive a [NavHostController] and call Routes.xxx(...) helpers to navigate.
 */
object Routes {
    const val HOME = "home"
    const val CALENDAR = "calendar"
    const val BILLS = "bills"
    const val CLIENTS = "clients"
    const val MORE = "more"
    const val ENQUIRIES = "enquiries"
    const val SERVICES = "services"
    const val PROFILE = "profile"
    const val BILL_SETTINGS = "billsettings"
    const val BACKUP = "backup"
    const val ONBOARDING = "onboarding"
    const val EXPENSES = "expenses"
    fun assistant(voice: Boolean = false) = "assistant?voice=$voice"
    const val POLICIES = "policies"
    const val TEMPLATES = "templates"
    fun expenseEdit(id: String? = null, bookingId: String? = null) = "expenseEdit?id=${id.orEmpty()}&bookingId=${bookingId.orEmpty()}"

    /** Edit existing bill (billId) or create new (type + optional clientId/bookingId). */
    fun billEdit(billId: String? = null, type: BillType = BillType.INVOICE, clientId: String? = null) =
        "billEdit?billId=${billId.orEmpty()}&type=${type.name}&clientId=${clientId.orEmpty()}"
    fun billDetail(id: String) = "bill/$id"
    fun clientDetail(id: String) = "client/$id"
    fun clientEdit(id: String? = null) = "clientEdit?id=${id.orEmpty()}"
    fun bookingDetail(id: String) = "booking/$id"
    /** date = epochDay prefill (or null). */
    fun bookingEdit(id: String? = null, date: Long? = null, clientId: String? = null) =
        "bookingEdit?id=${id.orEmpty()}&date=${date?.toString().orEmpty()}&clientId=${clientId.orEmpty()}"
    fun enquiryEdit(id: String? = null) = "enquiryEdit?id=${id.orEmpty()}"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.HOME, "Home", Icons.Outlined.Home),
    Tab(Routes.CALENDAR, "Calendar", Icons.Outlined.CalendarMonth),
    Tab(Routes.BILLS, "Bills", Icons.AutoMirrored.Outlined.ReceiptLong),
    Tab(Routes.CLIENTS, "Clients", Icons.Outlined.People),
    Tab(Routes.MORE, "More", Icons.Outlined.Tune),
)

private fun String?.nz(): String? = if (this.isNullOrEmpty()) null else this

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot() {
    val repo = LocalRepo.current
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val onTab = tabs.any { it.route == route }
    var showCreate by remember { mutableStateOf(false) }
    val start = if (repo.data.value.settings.onboarded) Routes.HOME else Routes.ONBOARDING

    Scaffold(
        bottomBar = {
            if (onTab) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest, tonalElevation = 0.dp) {
                    tabs.forEach { t ->
                        NavigationBarItem(
                            selected = route == t.route,
                            onClick = {
                                nav.navigate(t.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(t.icon, contentDescription = t.label) },
                            // At very large font sizes the tab labels would wrap mid-word; icons keep their TalkBack labels.
                            label = if (androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.3f) null else ({ Text(t.label, maxLines = 1, softWrap = false) }),
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            // The main job of each tab is one tap away (DESIGN.md: "main action one tap from the tab").
            val fab: Pair<String, () -> Unit>? = when (route) {
                Routes.HOME, Routes.BILLS -> "New bill" to { nav.navigate(Routes.billEdit(type = BillType.INVOICE)) }
                Routes.CALENDAR -> "New booking" to { nav.navigate(Routes.bookingEdit()) }
                Routes.CLIENTS -> "New client" to { nav.navigate(Routes.clientEdit()) }
                else -> null
            }
            AnimatedVisibility(visible = fab != null, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
                if (fab != null) {
                    androidx.compose.material3.ExtendedFloatingActionButton(
                        onClick = fab.second,
                        icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                        text = { Text(fab.first) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = MaterialTheme.shapes.large,
                    )
                }
            }
        },
    ) { pad ->
        NavHost(
            navController = nav,
            startDestination = start,
            modifier = Modifier.padding(bottom = if (onTab) pad.calculateBottomPadding() else 0.dp),
        ) {
            composable(Routes.ONBOARDING) { OnboardingScreen(nav) }
            composable(Routes.HOME) { HomeScreen(nav) }
            composable(Routes.CALENDAR) { CalendarScreen(nav) }
            composable(Routes.BILLS) { BillsScreen(nav) }
            composable(Routes.CLIENTS) { ClientsScreen(nav) }
            composable(Routes.MORE) { MoreScreen(nav) }
            composable(Routes.ENQUIRIES) { EnquiriesScreen(nav) }
            composable(Routes.SERVICES) { ServicesScreen(nav) }
            composable(Routes.PROFILE) { ProfileScreen(nav) }
            composable(Routes.BILL_SETTINGS) { BillSettingsScreen(nav) }
            composable(Routes.BACKUP) { BackupScreen(nav) }
            composable(
                "assistant?voice={voice}",
                arguments = listOf(navArgument("voice") { type = NavType.BoolType; defaultValue = false }),
            ) { e -> com.lincyapps.studioledger.ui.assistant.AssistantScreen(nav, e.arguments?.getBoolean("voice") == true) }
            composable(Routes.EXPENSES) { com.lincyapps.studioledger.ui.more.ExpensesScreen(nav) }
            composable(Routes.POLICIES) { com.lincyapps.studioledger.ui.more.PoliciesScreen(nav) }
            composable(Routes.TEMPLATES) { com.lincyapps.studioledger.ui.more.TemplatesScreen(nav) }
            composable(
                "expenseEdit?id={id}&bookingId={bookingId}",
                arguments = listOf(
                    navArgument("id") { type = NavType.StringType; defaultValue = "" },
                    navArgument("bookingId") { type = NavType.StringType; defaultValue = "" },
                ),
            ) { e -> com.lincyapps.studioledger.ui.more.ExpenseEditScreen(nav, e.arguments?.getString("id").nz(), e.arguments?.getString("bookingId").nz()) }
            composable(
                "billEdit?billId={billId}&type={type}&clientId={clientId}",
                arguments = listOf(
                    navArgument("billId") { type = NavType.StringType; defaultValue = "" },
                    navArgument("type") { type = NavType.StringType; defaultValue = BillType.INVOICE.name },
                    navArgument("clientId") { type = NavType.StringType; defaultValue = "" },
                ),
            ) { e ->
                val a = e.arguments
                BillEditorScreen(
                    nav,
                    billId = a?.getString("billId").nz(),
                    type = runCatching { BillType.valueOf(a?.getString("type") ?: "") }.getOrDefault(BillType.INVOICE),
                    clientId = a?.getString("clientId").nz(),
                )
            }
            composable("bill/{id}") { e -> BillDetailScreen(nav, e.arguments?.getString("id").orEmpty()) }
            composable("client/{id}") { e -> ClientDetailScreen(nav, e.arguments?.getString("id").orEmpty()) }
            composable(
                "clientEdit?id={id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType; defaultValue = "" }),
            ) { e -> ClientEditScreen(nav, e.arguments?.getString("id").nz()) }
            composable("booking/{id}") { e -> BookingDetailScreen(nav, e.arguments?.getString("id").orEmpty()) }
            composable(
                "bookingEdit?id={id}&date={date}&clientId={clientId}",
                arguments = listOf(
                    navArgument("id") { type = NavType.StringType; defaultValue = "" },
                    navArgument("date") { type = NavType.StringType; defaultValue = "" },
                    navArgument("clientId") { type = NavType.StringType; defaultValue = "" },
                ),
            ) { e ->
                val a = e.arguments
                BookingEditScreen(nav, a?.getString("id").nz(), a?.getString("date").nz()?.toLongOrNull(), a?.getString("clientId").nz())
            }
            composable(
                "enquiryEdit?id={id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType; defaultValue = "" }),
            ) { e -> EnquiryEditScreen(nav, e.arguments?.getString("id").nz()) }
        }
    }

    if (showCreate) {
        val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = { showCreate = false }, sheetState = sheet, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
            Column(Modifier.padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
                Text("Create", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CreateTile("Quick bill", Icons.AutoMirrored.Outlined.ReceiptLong, Modifier.weight(1f)) { showCreate = false; nav.navigate(Routes.billEdit(type = BillType.INVOICE)) }
                    CreateTile("Quotation", Icons.Outlined.RequestQuote, Modifier.weight(1f)) { showCreate = false; nav.navigate(Routes.billEdit(type = BillType.QUOTATION)) }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CreateTile("Booking", Icons.Outlined.EventAvailable, Modifier.weight(1f)) { showCreate = false; nav.navigate(Routes.bookingEdit()) }
                    CreateTile("Enquiry", Icons.Outlined.PersonSearch, Modifier.weight(1f)) { showCreate = false; nav.navigate(Routes.enquiryEdit()) }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CreateTile("New client", Icons.Outlined.People, Modifier.weight(1f)) { showCreate = false; nav.navigate(Routes.clientEdit()) }
                    CreateTile("Record payment", Icons.Outlined.Payments, Modifier.weight(1f)) { showCreate = false; nav.navigate(Routes.BILLS) }
                }
            }
        }
    }
}

@Composable
private fun CreateTile(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    androidx.compose.material3.Surface(
        onClick = onClick, modifier = modifier.height(84.dp), shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Text(label, style = MaterialTheme.typography.titleSmall)
        }
    }
}

/** Navigate helper that avoids stacking duplicates. */
fun NavHostController.go(route: String) = navigate(route) { launchSingleTop = true }
