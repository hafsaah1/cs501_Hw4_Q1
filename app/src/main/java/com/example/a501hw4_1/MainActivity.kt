package com.example.a501hw4_1

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import java.text.SimpleDateFormat
import java.util.*

// Data class for events
data class EventLog(
    val eventType: String,
    val time: String,
    val currentState: Lifecycle.State,
    val id: String = UUID.randomUUID().toString()
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AppTheme {
                MainScreen()
            }
        }
    }
}

// ViewModel - simple and clean
class EventViewModel : ViewModel() {
    var eventList by mutableStateOf(emptyList<EventLog>())
    var currentLifecycleState by mutableStateOf(Lifecycle.State.INITIALIZED)
    var snackbarEnabled by mutableStateOf(true)
    var snackbarText by mutableStateOf<String?>(null)

    fun addEvent(event: Lifecycle.Event) {
        val formatter = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault())
        val state = mapEventToState(event)

        eventList = eventList + EventLog(
            eventType = event.name,
            time = formatter.format(Date()),
            currentState = state
        )
        currentLifecycleState = state
    }

    fun toggleSnackbar() {
        snackbarEnabled = !snackbarEnabled
    }

    fun showSnackbar(text: String) {
        snackbarText = text
    }

    fun clearSnackbar() {
        snackbarText = null
    }

    fun clearAll() {
        eventList = emptyList()
    }

    fun mapEventToState(event: Lifecycle.Event): Lifecycle.State {
        return when (event) {
            Lifecycle.Event.ON_CREATE -> Lifecycle.State.CREATED
            Lifecycle.Event.ON_START -> Lifecycle.State.STARTED
            Lifecycle.Event.ON_RESUME -> Lifecycle.State.RESUMED
            Lifecycle.Event.ON_PAUSE -> Lifecycle.State.STARTED
            Lifecycle.Event.ON_STOP -> Lifecycle.State.CREATED
            Lifecycle.Event.ON_DESTROY -> Lifecycle.State.DESTROYED
            else -> Lifecycle.State.INITIALIZED
        }
    }
}

@Composable
fun MainScreen(viewModel: EventViewModel = remember { EventViewModel() }) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHost = remember { SnackbarHostState() }
    var showSettings by remember { mutableStateOf(false) }

    // Observe lifecycle
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            viewModel.addEvent(event)
            if (viewModel.snackbarEnabled) {
                viewModel.showSnackbar(event.name)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Show snackbar
    LaunchedEffect(viewModel.snackbarText) {
        viewModel.snackbarText?.let {
            snackbarHost.showSnackbar(it)
            viewModel.clearSnackbar()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHost) },
        topBar = {
            TopBar(
                onClear = { viewModel.clearAll() },
                onSettings = { showSettings = true }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            StateDisplay(state = viewModel.currentLifecycleState)
            EventsList(events = viewModel.eventList)
        }
    }

    if (showSettings) {
        SettingsScreen(
            enabled = viewModel.snackbarEnabled,
            onToggle = { viewModel.toggleSnackbar() },
            onDismiss = { showSettings = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBar(onClear: () -> Unit, onSettings: () -> Unit) {
    TopAppBar(
        title = { Text("LifeTracker") },
        actions = {
            IconButton(onClick = onClear) {
                Icon(Icons.Default.Delete, "Clear")
            }
            IconButton(onClick = onSettings) {
                Icon(Icons.Default.Settings, "Settings")
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = MaterialTheme.colorScheme.onPrimary,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimary
        )
    )
}

@Composable
fun StateDisplay(state: Lifecycle.State) {
    val color = getStateColor(state)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        color = color.copy(alpha = 0.15f),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "CURRENT STATE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = state.name,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(color, RoundedCornerShape(20.dp))
            )
        }
    }
}

@Composable
fun EventsList(events: List<EventLog>) {
    if (events.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text("No events logged yet", style = MaterialTheme.typography.bodyLarge)
        }
    } else {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(
                text = "Event Log (${events.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(events.size) { index ->
                    EventCard(event = events[index])
                }
            }
        }
    }
}

@Composable
fun EventCard(event: EventLog) {
    val color = getStateColor(event.currentState)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(color, RoundedCornerShape(5.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = event.eventType,
                        fontWeight = FontWeight.Bold,
                        color = color
                    )
                    Text(
                        text = event.currentState.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = event.time,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SettingsScreen(
    enabled: Boolean,
    onToggle: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Settings") },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Snackbar notifications")
                Switch(checked = enabled, onCheckedChange = { onToggle() })
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}

fun getStateColor(state: Lifecycle.State): Color {
    return when (state) {
        Lifecycle.State.INITIALIZED -> Color(0xFF757575)
        Lifecycle.State.CREATED -> Color(0xFF1976D2)
        Lifecycle.State.STARTED -> Color(0xFF388E3C)
        Lifecycle.State.RESUMED -> Color(0xFF689F38)
        Lifecycle.State.DESTROYED -> Color(0xFFD32F2F)
    }
}

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(content = content)
}