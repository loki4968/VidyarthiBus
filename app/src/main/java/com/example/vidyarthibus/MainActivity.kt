package com.example.vidyarthibus

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.vidyarthibus.ui.theme.VidyarthiBusTheme
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.firebase.database.*

// --- Data Models ---
data class ScheduleStop(val time: String = "", val stopName: String = "")

data class RouteInfo(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val schedule: List<ScheduleStop> = emptyList()
)

data class ChatMessage(
    val user: String = "Student",
    val message: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class AutoContact(val name: String, val phone: String)

data class TripSuggestion(
    val type: String, // "Bus" or "Metro"
    val name: String,
    val detail: String,
    val time: String,
    val color: Color
)

// --- Language Support ---
enum class AppLanguage { English, Kannada }

val Strings = mapOf(
    AppLanguage.English to mapOf(
        "app_name" to "Vidyarthi Bus",
        "select_route" to "Select Your Route",
        "search_hint" to "Search Place, Bus No, or Village...",
        "create_route" to "Create New Route",
        "save_route" to "Save Route",
        "status" to "Status",
        "schedule" to "Schedule",
        "chat" to "Chat",
        "trends" to "Trends",
        "crowd_meter" to "CROWD METER",
        "report_full" to "I'M ON THE BUS, NO MORE SEATS",
        "sos" to "SOS EMERGENCY",
        "report_empty" to "Empty",
        "report_seats" to "Seats",
        "live_track" to "Live Tracking Active",
        "tap_maps" to "Tap to see bus on Google Maps",
        "plan_trip" to "Plan Trip",
        "from" to "From (Start)",
        "to" to "To (Destination)",
        "find_routes" to "Suggest Routes",
        "updated" to "Updated",
        "min_ago" to "min ago",
        "last_seen" to "Last seen"
    ),
    AppLanguage.Kannada to mapOf(
        "app_name" to "ವಿದ್ಯಾರ್ಥಿ ಬಸ್",
        "select_route" to "ನಿಮ್ಮ ಮಾರ್ಗವನ್ನು ಆಯ್ಕೆಮಾಡಿ",
        "search_hint" to "ಸ್ಥಳ, ಬಸ್ ಸಂಖ್ಯೆ ಅಥವಾ ಹಳ್ಳಿಯನ್ನು ಹುಡುಕಿ...",
        "create_route" to "ಹೊಸ ಮಾರ್ಗವನ್ನು ರಚಿಸಿ",
        "save_route" to "ಮಾರ್ಗ ಉಳಿಸಿ",
        "status" to "ಸ್ಥಿತಿ",
        "schedule" to "ವೇಳಾಪಟ್ಟಿ",
        "chat" to "ಚಾಟ್",
        "trends" to "ಟ್ರೆಂಡ್‌ಗಳು",
        "crowd_meter" to "ಜನಸಂದಣಿ ಮೀಟರ್",
        "report_full" to "ನಾನು ಬಸ್ಸಿನಲ್ಲಿದ್ದೇನೆ, ಸೀಟುಗಳಿಲ್ಲ",
        "sos" to "SOS ತುರ್ತು",
        "report_empty" to "ಖಾಲಿ",
        "report_seats" to "ಸೀಟುಗಳಿವೆ",
        "live_track" to "ಲೈವ್ ಟ್ರ್ಯಾಕಿಂಗ್ ಸಕ್ರಿಯವಾಗಿದೆ",
        "tap_maps" to "ಬಸ್ ನೋಡಲು ಮ್ಯಾಪ್ ಮೇಲೆ ಟ್ಯಾಪ್ ಮಾಡಿ",
        "plan_trip" to "ಪ್ರವಾಸ ಯೋಜನೆ",
        "from" to "ಇಲ್ಲಿಂದ (ಪ್ರಾರಂಭ)",
        "to" to "ಇಲ್ಲಿಗೆ (ಗುರಿ)",
        "find_routes" to "ಮಾರ್ಗಗಳನ್ನು ಸೂಚಿಸಿ",
        "updated" to "ನವೀಕರಿಸಲಾಗಿದೆ",
        "min_ago" to "ನಿಮಿಷದ ಹಿಂದೆ",
        "last_seen" to "ಕೊನೆಯ ಬಾರಿ ಕಂಡಿದ್ದು"
    )
)

@Composable
fun t(key: String): String {
    val lang = LocalLanguage.current
    return Strings[lang]?.get(key) ?: key
}

val LocalLanguage = compositionLocalOf { AppLanguage.English }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createNotificationChannel()
        enableEdgeToEdge()
        setContent {
            var currentLanguage by remember { mutableStateOf(AppLanguage.English) }
            CompositionLocalProvider(LocalLanguage provides currentLanguage) {
                VidyarthiBusTheme {
                    AppNavigator(onLanguageToggle = {
                        currentLanguage = if (currentLanguage == AppLanguage.English) AppLanguage.Kannada else AppLanguage.English
                    })
                }
            }
        }
    }

    private fun createNotificationChannel() {
        val name = "Bus Alerts"
        val descriptionText = "Notifications for full buses"
        val channel = NotificationChannel("BUS_ALERTS", name, NotificationManager.IMPORTANCE_HIGH).apply {
            description = descriptionText
        }
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigator(onLanguageToggle: () -> Unit) {
    val navController = rememberNavController()
    Scaffold { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "route",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("route") { RouteScreen(navController, onLanguageToggle) }
            composable("add_route") { AddRouteScreen(navController) }
            composable("trip_planner") { TripPlannerScreen(navController) }
            composable("bus/{routeId}") { backStackEntry ->
                val routeId = backStackEntry.arguments?.getString("routeId") ?: ""
                BusScreen(routeId, navController)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouteScreen(navController: NavController, onLanguageToggle: () -> Unit) {
    val db = FirebaseDatabase.getInstance("https://vidyarthibus-5a6c7-default-rtdb.asia-southeast1.firebasedatabase.app").reference
    var routes by remember { mutableStateOf<List<RouteInfo>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var active by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        db.child("routes").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<RouteInfo>()
                for (child in snapshot.children) {
                    val route = child.getValue(RouteInfo::class.java)
                    if (route != null) list.add(route.copy(id = child.key ?: ""))
                }
                if (list.isEmpty()) {
                    val defaults = listOf(
                        RouteInfo("bus_101", "Bus 101", "Banashankari Bangalore (BSK) - Campus", listOf(ScheduleStop("08:00 AM", "Banashankari BDA Complex"), ScheduleStop("08:45 AM", "Campus Gate"))),
                        RouteInfo("bus_102", "Bus 102", "Whitefield Bangalore - Campus", listOf(ScheduleStop("07:45 AM", "ITPL Main Gate"), ScheduleStop("09:00 AM", "Campus Gate")))
                    )
                    defaults.forEach { db.child("routes").child(it.id).setValue(it) }
                }
                routes = list
                isLoading = false
            }
            override fun onCancelled(error: DatabaseError) { isLoading = false }
        })
    }

    val filteredRoutes = routes.filter { route ->
        val queryWords = searchQuery.lowercase().split(" ").filter { it.isNotBlank() }
        if (queryWords.isEmpty()) true
        else {
            val content = (route.name + " " + route.description + " " + route.schedule.joinToString(" ") { it.stopName }).lowercase()
            queryWords.all { word -> content.contains(word) }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(t("app_name"), fontWeight = FontWeight.ExtraBold) },
                actions = {
                    IconButton(onClick = { navController.navigate("trip_planner") }) { Icon(Icons.Default.Map, "Plan Trip") }
                    IconButton(onClick = onLanguageToggle) { Icon(Icons.Default.Language, "Language") }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { navController.navigate("add_route") }) {
                Icon(Icons.Default.Add, t("create_route"))
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            SearchBar(
                inputField = {
                    SearchBarDefaults.InputField(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        onSearch = { active = false },
                        expanded = active,
                        onExpandedChange = { active = it },
                        placeholder = { Text(t("search_hint")) },
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                        trailingIcon = { if (searchQuery.isNotEmpty()) Icon(Icons.Default.Close, null, Modifier.clickable { searchQuery = "" }) }
                    )
                },
                expanded = active,
                onExpandedChange = { active = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = if (active) 0.dp else 16.dp, vertical = if (active) 0.dp else 8.dp)
            ) {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(filteredRoutes) { route ->
                        ListItem(
                            headlineContent = { Text(route.name, fontWeight = FontWeight.Bold) },
                            supportingContent = { Text(route.description) },
                            leadingContent = { Icon(Icons.Default.LocationOn, null, tint = MaterialTheme.colorScheme.primary) },
                            modifier = Modifier.clickable { active = false; navController.navigate("bus/${route.id}") }
                        )
                    }
                }
            }

            if (!active) {
                if (isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(filteredRoutes) { route ->
                            Card(modifier = Modifier.fillMaxWidth().clickable { navController.navigate("bus/${route.id}") }, shape = RoundedCornerShape(16.dp)) {
                                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.DirectionsBus, null)
                                    }
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(route.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                        Text(route.description, style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
                                    }
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddRouteScreen(navController: NavController) {
    val db = FirebaseDatabase.getInstance("https://vidyarthibus-5a6c7-default-rtdb.asia-southeast1.firebasedatabase.app").reference
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var stop1Name by remember { mutableStateOf("") }
    var stop1Time by remember { mutableStateOf("") }
    var stop2Name by remember { mutableStateOf("") }
    var stop2Time by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(t("create_route")) },
                navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Bus Number") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = stop1Time, onValueChange = { stop1Time = it }, label = { Text("Time") }, modifier = Modifier.weight(0.3f))
                OutlinedTextField(value = stop1Name, onValueChange = { stop1Name = it }, label = { Text("Stop 1") }, modifier = Modifier.weight(0.7f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = stop2Time, onValueChange = { stop2Time = it }, label = { Text("Time") }, modifier = Modifier.weight(0.3f))
                OutlinedTextField(value = stop2Name, onValueChange = { stop2Name = it }, label = { Text("Stop 2") }, modifier = Modifier.weight(0.7f))
            }
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = {
                    if (name.isNotBlank() && description.isNotBlank()) {
                        val id = "bus_" + System.currentTimeMillis()
                        db.child("routes").child(id).setValue(RouteInfo(id, name, description, listOf(ScheduleStop(stop1Time, stop1Name), ScheduleStop(stop2Time, stop2Name))))
                            .addOnSuccessListener { navController.popBackStack() }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Text(t("save_route"))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripPlannerScreen(navController: NavController) {
    val db = FirebaseDatabase.getInstance("https://vidyarthibus-5a6c7-default-rtdb.asia-southeast1.firebasedatabase.app").reference
    var from by remember { mutableStateOf("") }
    var to by remember { mutableStateOf("") }
    var suggestions by remember { mutableStateOf<List<TripSuggestion>>(emptyList()) }
    var routes by remember { mutableStateOf<List<RouteInfo>>(emptyList()) }

    LaunchedEffect(Unit) {
        db.child("routes").get().addOnSuccessListener { snapshot ->
            val list = mutableListOf<RouteInfo>()
            snapshot.children.forEach { child -> child.getValue(RouteInfo::class.java)?.let { list.add(it) } }
            routes = list
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(t("plan_trip"), fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp)) {
            Card(elevation = CardDefaults.cardElevation(4.dp), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    OutlinedTextField(value = from, onValueChange = { from = it }, label = { Text(t("from")) }, modifier = Modifier.fillMaxWidth(), leadingIcon = { Icon(Icons.Default.TripOrigin, null, tint = Color.Green) })
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = to, onValueChange = { to = it }, label = { Text(t("to")) }, modifier = Modifier.fillMaxWidth(), leadingIcon = { Icon(Icons.Default.Place, null, tint = Color.Red) })
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            if (from.isNotBlank() && to.isNotBlank()) {
                                // Logic: Filter existing buses and add mock metros
                                val matchedBuses = routes.filter { 
                                    it.description.lowercase().contains(from.lowercase()) || 
                                    it.schedule.any { s -> s.stopName.lowercase().contains(from.lowercase()) } 
                                }.map { TripSuggestion("Bus", it.name, it.description, "45 mins", Color(0xFF4CAF50)) }
                                
                                val metros = if (from.lowercase().contains("majestic") || to.lowercase().contains("majestic")) {
                                    listOf(TripSuggestion("Metro", "Green Line", "Majestic to Banashankari", "20 mins", Color(0xFF2E7D32)))
                                } else emptyList()
                                
                                suggestions = matchedBuses + metros
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(t("find_routes")) }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            if (suggestions.isNotEmpty()) {
                Text("Suggestions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
                    items(suggestions) { item ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(if (item.type == "Bus") Icons.Default.DirectionsBus else Icons.Default.Subway, null, tint = item.color)
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, fontWeight = FontWeight.Bold)
                                    Text(item.detail, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                }
                                Text(item.time, fontWeight = FontWeight.Black, color = item.color)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BusScreen(routeId: String, navController: NavController) {
    val context = LocalContext.current
    val db = FirebaseDatabase.getInstance("https://vidyarthibus-5a6c7-default-rtdb.asia-southeast1.firebasedatabase.app").reference
    var selectedTab by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("Syncing...") }
    var lastUpdated by remember { mutableStateOf<Long?>(null) }
    var progress by remember { mutableFloatStateOf(0f) }
    var statusColor by remember { mutableStateOf(Color.Gray) }
    var isDataFresh by remember { mutableStateOf(true) }
    var busLat by remember { mutableStateOf<Double?>(null) }
    var busLng by remember { mutableStateOf<Double?>(null) }
    var isNotifyEnabled by remember { mutableStateOf(false) }
    var routeInfo by remember { mutableStateOf<RouteInfo?>(null) }

    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    val autoContacts = listOf(AutoContact("Raju Shared Auto", "+91 9876543210"), AutoContact("Village Auto Union", "+91 8765432109"))

    LaunchedEffect(routeId) {
        db.child("routes").child(routeId).get().addOnSuccessListener { routeInfo = it.getValue(RouteInfo::class.java) }
        db.child("bus_status").child(routeId).addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val value = snapshot.child("status").value?.toString()
                val time = snapshot.child("timestamp").value as? Long
                if (value != null && time != null) {
                    val prevStatus = status
                    val currentTime = System.currentTimeMillis()
                    if (currentTime - time > 15 * 60 * 1000) {
                        status = "Data Expired (>15m)"; progress = 0f; statusColor = Color.Gray; isDataFresh = false; lastUpdated = time
                    } else {
                        if (isNotifyEnabled && value == "FULL" && prevStatus != "FULL") {
                            sendLocalNotification(context, "Bus FULL Alert!", "${routeInfo?.name ?: "Bus"} is FULL.")
                        }
                        status = value; lastUpdated = time; isDataFresh = true; busLat = snapshot.child("lat").value as? Double; busLng = snapshot.child("lng").value as? Double
                        when (value) {
                            "EMPTY" -> { statusColor = Color(0xFF4CAF50); progress = 0.2f }
                            "SEATS AVAILABLE" -> { statusColor = Color(0xFF8BC34A); progress = 0.5f }
                            "ALMOST FULL" -> { statusColor = Color(0xFFFFC107); progress = 0.8f }
                            "FULL" -> { statusColor = Color(0xFFF44336); progress = 1.0f }
                            else -> { statusColor = Color.Gray; progress = 0f }
                        }
                    }
                } else {
                    status = "No reports yet"; progress = 0f; statusColor = Color.Gray; isDataFresh = false
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    val animatedProgress by animateFloatAsState(targetValue = progress)
    val animatedColor by animateColorAsState(targetValue = statusColor)
    
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) isNotifyEnabled = true else Toast.makeText(context, "Notifications disabled", Toast.LENGTH_SHORT).show()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
            Text(text = routeInfo?.name ?: "...", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            IconToggleButton(checked = isNotifyEnabled, onCheckedChange = { 
                if (it && Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else { isNotifyEnabled = it }
            }) {
                Icon(if (isNotifyEnabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone, null, tint = if (isNotifyEnabled) MaterialTheme.colorScheme.primary else Color.Gray)
            }
        }

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(t("status")) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(t("schedule")) })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text(t("chat")) })
            Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text(t("trends")) })
        }

        when (selectedTab) {
            0 -> StatusTab(status, animatedProgress, animatedColor, lastUpdated, isDataFresh, busLat, busLng, autoContacts, routeId, db, fusedLocationClient)
            1 -> ScheduleTab(routeInfo?.schedule ?: emptyList())
            2 -> ChatTab(routeId, db)
            3 -> TrendsTab()
        }
    }
}

@Composable
fun StatusTab(status: String, progress: Float, color: Color, lastUpdated: Long?, isDataFresh: Boolean, busLat: Double?, busLng: Double?, autoContacts: List<AutoContact>, routeId: String, db: DatabaseReference, fusedLocationClient: FusedLocationProviderClient) {
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))) {
            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(t("crowd_meter"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(16.dp))
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(20.dp).clip(CircleShape), color = color, trackColor = Color.LightGray.copy(alpha = 0.3f), strokeCap = StrokeCap.Round)
                Spacer(modifier = Modifier.height(16.dp))
                Text(text = status, color = color, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Black)
                lastUpdated?.let {
                    val minutesAgo = (System.currentTimeMillis() - it) / 60000
                    Text(text = "${if (isDataFresh) t("updated") else t("last_seen")} $minutesAgo ${t("min_ago")}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        if (busLat != null && busLng != null && isDataFresh) {
            Card(modifier = Modifier.fillMaxWidth().clickable { context.startActivity(Intent(Intent.ACTION_VIEW, "geo:$busLat,$busLng?q=$busLat,$busLng(Bus)".toUri())) }, shape = RoundedCornerShape(16.dp)) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.MyLocation, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column { Text(t("live_track"), fontWeight = FontWeight.Bold); Text(t("tap_maps"), style = MaterialTheme.typography.bodySmall) }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = { Toast.makeText(context, "SOS Sent to College Security!", Toast.LENGTH_LONG).show() },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Black),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Emergency, null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(t("sos"), fontWeight = FontWeight.ExtraBold)
        }

        Spacer(modifier = Modifier.height(16.dp))
        if (status == "FULL" || status == "ALMOST FULL") AlternativeSection(autoContacts)

        Spacer(modifier = Modifier.weight(1f))
        Text("REPORT CURRENT CROWD", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(12.dp))
        Button(onClick = { report(context, db, routeId, "FULL", fusedLocationClient) }, modifier = Modifier.fillMaxWidth().height(64.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF44336)), shape = RoundedCornerShape(16.dp), elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)) {
            Icon(Icons.Default.PersonOff, null); Spacer(Modifier.width(8.dp)); Text(t("report_full"), fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ReportActionChip(t("report_empty"), Icons.Default.SentimentVerySatisfied, Color(0xFF4CAF50), Modifier.weight(1f)) { report(context, db, routeId, "EMPTY", fusedLocationClient) }
            ReportActionChip(t("report_seats"), Icons.Default.EventSeat, Color(0xFF8BC34A), Modifier.weight(1f)) { report(context, db, routeId, "SEATS AVAILABLE", fusedLocationClient) }
        }
    }
}

fun report(context: Context, db: DatabaseReference, routeId: String, status: String, fusedLocationClient: FusedLocationProviderClient) {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            val data = mutableMapOf<String, Any>("status" to status, "timestamp" to System.currentTimeMillis())
            location?.let { data["lat"] = it.latitude; data["lng"] = it.longitude }
            db.child("bus_status").child(routeId).setValue(data).addOnSuccessListener { Toast.makeText(context, "Reported!", Toast.LENGTH_SHORT).show() }
        }
    } else {
        db.child("bus_status").child(routeId).setValue(mapOf("status" to status, "timestamp" to System.currentTimeMillis())).addOnSuccessListener { Toast.makeText(context, "Reported!", Toast.LENGTH_SHORT).show() }
    }
}

@Composable
fun ChatTab(routeId: String, db: DatabaseReference) {
    var messages by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var text by remember { mutableStateOf("") }
    LaunchedEffect(routeId) {
        db.child("route_chat").child(routeId).addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<ChatMessage>()
                snapshot.children.forEach { child -> child.getValue(ChatMessage::class.java)?.let { list.add(it) } }
                messages = list.sortedBy { it.timestamp }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(messages) { msg ->
                Card(modifier = Modifier.fillMaxWidth().padding(end = 32.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(msg.user, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                        Text(msg.message)
                    }
                }
            }
        }
        Row(modifier = Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = text, onValueChange = { text = it }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(24.dp), placeholder = { Text(t("chat")) })
            IconButton(onClick = { if (text.isNotBlank()) { db.child("route_chat").child(routeId).push().setValue(ChatMessage(message = text)); text = "" } }) {
                Icon(Icons.AutoMirrored.Filled.Send, null, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun ScheduleTab(stops: List<ScheduleStop>) {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(stops) { stop ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stop.time, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(80.dp))
                    VerticalDivider(modifier = Modifier.height(24.dp).padding(horizontal = 12.dp))
                    Text(stop.stopName)
                }
            }
        }
    }
}

@Composable
fun TrendsTab() {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(t("trends"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri"); val levels = listOf(0.85f, 0.7f, 0.95f, 0.6f, 0.8f)
        days.zip(levels).forEach { (day, level) ->
            Row(modifier = Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(day, modifier = Modifier.width(40.dp), fontWeight = FontWeight.Bold)
                LinearProgressIndicator(progress = { level }, modifier = Modifier.weight(1f).height(8.dp).clip(CircleShape), color = if (level > 0.8) Color(0xFFF44336) else if (level > 0.5) Color(0xFFFFC107) else Color(0xFF4CAF50), trackColor = Color.LightGray.copy(alpha = 0.2f))
                Spacer(modifier = Modifier.width(8.dp)); Text("${(level * 100).toInt()}%")
            }
        }
    }
}

@Composable
fun ReportActionChip(label: String, icon: ImageVector, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier.height(56.dp), shape = RoundedCornerShape(12.dp), color = color.copy(alpha = 0.1f), border = BorderStroke(1.dp, color.copy(alpha = 0.5f))) {
        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp)); Text(label, color = color, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        }
    }
}

@Composable
fun AlternativeSection(contacts: List<AutoContact>) {
    val context = LocalContext.current
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)), border = BorderStroke(1.dp, Color(0xFFFFB74D).copy(alpha = 0.5f))) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, null, tint = Color(0xFFE65100))
                Spacer(modifier = Modifier.width(12.dp)); Text("BUS FULL: Local Shared Autos", fontWeight = FontWeight.Bold, color = Color(0xFFE65100))
            }
            Spacer(modifier = Modifier.height(8.dp))
            contacts.forEach { contact ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(contact.name, style = MaterialTheme.typography.bodyLarge)
                    IconButton(onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, "tel:${contact.phone}".toUri())) }) { Icon(Icons.Default.Phone, "Call", tint = Color(0xFFE65100)) }
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
fun sendLocalNotification(context: Context, title: String, message: String) {
    val builder = NotificationCompat.Builder(context, "BUS_ALERTS")
        .setSmallIcon(android.R.drawable.ic_dialog_alert)
        .setContentTitle(title)
        .setContentText(message)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)

    val notificationManager = NotificationManagerCompat.from(context)
    if (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
        notificationManager.notify(System.currentTimeMillis().toInt(), builder.build())
    }
}
