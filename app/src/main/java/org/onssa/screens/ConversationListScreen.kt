package org.onssa.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.onssa.R
import org.onssa.model.Contact
import org.onssa.utils.deleteContact
import org.onssa.utils.getContactsFromStorage
import org.onssa.utils.MessageStorage
import org.onssa.utils.orderConversations
import org.onssa.utils.togglePinContact

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationListScreen(
    onNavigateToConversation: (String) -> Unit,
    onNavigateToMyProfile: () -> Unit,
    onNavigateToTheme: () -> Unit,
    onScanResult: (String) -> Unit // Callback when QR is scanned
) {
    var showMenu by remember { mutableStateOf(false) }
    var showCamera by remember { mutableStateOf(false) }
    
    val context = LocalContext.current
    var contacts by remember { mutableStateOf(emptyList<Contact>()) }
    
    // State for dropdown menu on list items
    var itemMenuExpanded by remember { mutableStateOf<String?>(null) }

    // Helper to load and order contacts
    fun loadContacts() {
        val loaded = getContactsFromStorage(context)
        contacts = orderConversations(loaded)
    }

    // Load contacts from storage when the screen launches
    LaunchedEffect(Unit) {
        loadContacts()
    }
    
    // Reload contacts when not showing camera (e.g. coming back from Add Contact)
    LaunchedEffect(showCamera) {
        if (!showCamera) {
             loadContacts()
        }
    }
    
    if (showCamera) {
        BackHandler {
            showCamera = false
        }
        QRCodeScannerScreen(
            onQrCodeScanned = { result ->
                showCamera = false
                onScanResult(result)
            },
            onClose = { showCamera = false }
        )
    } else {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { 
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.onssa),
                                contentDescription = "Onssa Logo",
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Onssa") 
                        }
                    },
                    actions = {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Menu")
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("My Contact") },
                                onClick = {
                                    showMenu = false
                                    onNavigateToMyProfile()
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Person, contentDescription = null)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Configuration") },
                                onClick = {
                                    showMenu = false
                                    onNavigateToTheme()
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Settings, contentDescription = null)
                                }
                            )
                        }
                    }
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showCamera = true },
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan QR")
                }
            }
        ) { innerPadding ->
            if (contacts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No contacts found", color = Color.Gray)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize()
                ) {
                    items(contacts) { contact ->
                        Box {
                            ContactItem(
                                contact = contact,
                                onClick = { onNavigateToConversation(contact.id) },
                                onLongClick = { itemMenuExpanded = contact.id }
                            )
                            
                            DropdownMenu(
                                expanded = itemMenuExpanded == contact.id,
                                onDismissRequest = { itemMenuExpanded = null }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (contact.isPinned) "Unpin conversation" else "Pin conversation") },
                                    onClick = {
                                        itemMenuExpanded = null
                                        val success = togglePinContact(context, contact.id)
                                        if (success) {
                                            loadContacts()
                                        } else {
                                            Toast.makeText(context, "Cannot pin more than 3 conversations", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete this conversation") },
                                    onClick = {
                                        itemMenuExpanded = null
                                        deleteContact(context, contact.id)
                                        MessageStorage.deleteMessages(context, contact.id)
                                        loadContacts()
                                    }
                                )
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ContactItem(contact: Contact, onClick: () -> Unit, onLongClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .background(if (contact.isPinned) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f) else Color.Transparent) // Slight highlight for pinned
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Profile Pic Placeholder
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = contact.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (contact.timestamp != null) {
                    Text(
                        text = contact.timestamp,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (contact.unreadCount > 0) MaterialTheme.colorScheme.primary else Color.Gray
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = contact.lastMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = Color.Gray,
                    modifier = Modifier.weight(1f)
                )
                
                if (contact.unreadCount > 0) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = contact.unreadCount.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }
}
