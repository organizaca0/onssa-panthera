package org.onssa.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.onssa.model.Message
import org.onssa.model.MessageStatus
import org.onssa.utils.MessageStorage
import org.onssa.utils.ThemeManager
import org.onssa.utils.getContactsFromStorage
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationScreen(
    contactId: String?,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    if (contactId == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Invalid Contact ID")
        }
        return
    }
    
    // Background Image
    val backgroundImagePath by ThemeManager.backgroundImagePath.collectAsState()
    var backgroundBitmap by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }

    LaunchedEffect(backgroundImagePath) {
        if (backgroundImagePath != null) {
            withContext(Dispatchers.IO) {
                try {
                    val file = File(backgroundImagePath!!)
                    if (file.exists()) {
                        val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                        if (bitmap != null) {
                            backgroundBitmap = bitmap.asImageBitmap()
                        }
                    } else {
                        backgroundBitmap = null
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    backgroundBitmap = null
                }
            }
        } else {
            backgroundBitmap = null
        }
    }
    
    // Fetch contact from storage
    val contact = remember(contactId) {
        try {
            getContactsFromStorage(context).find { it.id == contactId }
        } catch (e: Exception) {
            null
        }
    }
    val contactName = contact?.name ?: "Unknown"

    // State for messages
    val messages = remember { mutableStateListOf<Message>() }
    
    // Load messages from storage
    LaunchedEffect(contactId) {
        try {
            messages.clear()
            messages.addAll(MessageStorage.getMessages(context, contactId))
        } catch (e: Exception) {
            // Log or handle error safely
        }
    }
    
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    // Auto-scroll to bottom when new message is added
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Background Image
        if (backgroundBitmap != null) {
            Image(
                bitmap = backgroundBitmap!!,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Column(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = if (backgroundBitmap != null) Color.Transparent else MaterialTheme.colorScheme.background,
                topBar = {
                    TopAppBar(
                        title = { Text(contactName) },
                        colors = if (backgroundBitmap != null) {
                            TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f))
                        } else {
                            TopAppBarDefaults.topAppBarColors()
                        },
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        }
                    )
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize()
                ) {
                    if (messages.isEmpty()) {
                        // Empty state with Jaguar icon
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.Pets, // Using Pets as a placeholder for Jaguar
                                    contentDescription = "Jaguar",
                                    modifier = Modifier.size(100.dp),
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Start a conversation",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = if (backgroundBitmap != null) Color.White else Color.Gray
                                )
                            }
                        }
                    } else {
                        // Messages List
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 16.dp)
                        ) {
                            items(messages) { message ->
                                MessageBubble(message = message)
                            }
                        }
                    }
                }
            }
            
            // Input Area
            Surface(
                shadowElevation = 4.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().imePadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("Type a message") },
                        modifier = Modifier.weight(1f),
                        maxLines = 3,
                        shape = RoundedCornerShape(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (inputText.isNotBlank()) {
                                val currentTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                                val newMessage = Message(
                                    text = inputText,
                                    isFromMe = true,
                                    timestamp = currentTime,
                                    status = MessageStatus.Inflight
                                )
                                messages.add(newMessage)
                                MessageStorage.saveMessage(context, contactId, newMessage)
                                inputText = ""
                            }
                        },
                        colors = IconButtonDefaults.iconButtonColors(
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                    }
                }
            }
        }
    }
}

@Composable
fun MessageBubble(message: Message) {
    val backgroundColor = if (message.isFromMe) {
        Color(0xFFFFF9C4) // Light Yellow for sender
    } else {
        Color(0xFFDCF8C6) // Light Green for receiver (WhatsApp style)
    }

    val alignment = if (message.isFromMe) Alignment.End else Alignment.Start
    
    val shape = if (message.isFromMe) {
        RoundedCornerShape(topStart = 16.dp, topEnd = 0.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
    } else {
        RoundedCornerShape(topStart = 0.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Box(
            modifier = Modifier
                .background(color = backgroundColor, shape = shape)
                .padding(8.dp)
                .widthIn(max = 280.dp)
        ) {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = message.text,
                    color = Color.Black,
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(modifier = Modifier.height(2.dp))
                
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = message.timestamp,
                        color = Color.Black.copy(alpha = 0.6f),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp
                    )
                    
                    // Show status icon only for messages from me
                    if (message.isFromMe) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = when (message.status) {
                                MessageStatus.Inflight -> Icons.Default.Flight // Bird wing representation
                                MessageStatus.Sent -> Icons.Default.Check
                                MessageStatus.Read -> Icons.Default.DoneAll
                            },
                            contentDescription = message.status.name,
                            modifier = Modifier.size(14.dp),
                            tint = if (message.status == MessageStatus.Read) Color.Blue else Color.Black.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }
    }
}
