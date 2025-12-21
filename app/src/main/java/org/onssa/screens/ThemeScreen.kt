package org.onssa.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.onssa.utils.AppTheme
import org.onssa.utils.PersonalizedTheme
import org.onssa.utils.ThemeManager
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val currentThemeName by ThemeManager.currentTheme.collectAsState()
    val personalizedThemes by ThemeManager.personalizedThemes.collectAsState()
    val backgroundImagePath by ThemeManager.backgroundImagePath.collectAsState()
    val scope = rememberCoroutineScope()
    
    var showPersonalizedSection by remember { mutableStateOf(false) }
    var themeName by remember { mutableStateOf("") }
    var primaryColor by remember { mutableStateOf(Color.Blue) }
    var secondaryColor by remember { mutableStateOf(Color.Green) }
    var tertiaryColor by remember { mutableStateOf(Color.Red) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            // Copy image to internal storage to persist access
            scope.launch(Dispatchers.IO) {
                try {
                    val inputStream = context.contentResolver.openInputStream(uri)
                    val file = File(context.filesDir, "background_image.jpg")
                    val outputStream = FileOutputStream(file)
                    inputStream?.use { input ->
                        outputStream.use { output ->
                            input.copyTo(output)
                        }
                    }
                    withContext(Dispatchers.Main) {
                        ThemeManager.saveBackgroundImage(context, file.absolutePath)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Select Theme") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            if (showPersonalizedSection) {
                PersonalizedThemeCreator(
                    themeName = themeName,
                    onThemeNameChange = { themeName = it },
                    primaryColor = primaryColor,
                    onPrimaryColorChange = { primaryColor = it },
                    secondaryColor = secondaryColor,
                    onSecondaryColorChange = { secondaryColor = it },
                    tertiaryColor = tertiaryColor,
                    onTertiaryColorChange = { tertiaryColor = it },
                    onSave = {
                        val newTheme = PersonalizedTheme(
                            name = themeName,
                            primary = primaryColor.toArgb(),
                            secondary = secondaryColor.toArgb(),
                            tertiary = tertiaryColor.toArgb()
                        )
                        ThemeManager.savePersonalizedTheme(context, newTheme)
                        ThemeManager.saveTheme(context, newTheme.name)
                        showPersonalizedSection = false
                    },
                    onCancel = { showPersonalizedSection = false }
                )
            } else {
                // Theme Selection
                Text(
                    text = "App Theme",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(16.dp)
                )
                
                AppTheme.values().forEach { theme ->
                    ThemeNameItem(name = theme.name, isSelected = currentThemeName == theme.name) {
                        ThemeManager.saveTheme(context, theme.name)
                    }
                }

                personalizedThemes.forEach { theme ->
                    ThemeNameItem(name = theme.name, isSelected = currentThemeName == theme.name) {
                        ThemeManager.saveTheme(context, theme.name)
                    }
                }
                
                ThemeNameItem(name = "Personalized", isSelected = false) {
                    showPersonalizedSection = true
                }
                
                HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
                
                Text(
                    text = "Conversation List Background",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(16.dp)
                )
                
                Button(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                ) {
                    Text("Select Background Image")
                }
                
                if (backgroundImagePath != null) {
                    Button(
                        onClick = {
                            ThemeManager.saveBackgroundImage(context, null)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text("Clear Background")
                    }
                    Text(
                        text = "Background Set",
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ThemeNameItem(name: String, isSelected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = isSelected,
            onClick = onClick
        )
        Text(
            text = name.lowercase(Locale.getDefault()).replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
            },
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = 16.dp)
        )
    }
}

@Composable
fun PersonalizedThemeCreator(
    themeName: String,
    onThemeNameChange: (String) -> Unit,
    primaryColor: Color,
    onPrimaryColorChange: (Color) -> Unit,
    secondaryColor: Color,
    onSecondaryColorChange: (Color) -> Unit,
    tertiaryColor: Color,
    onTertiaryColorChange: (Color) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text("Create a new theme", style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(16.dp))
        
        OutlinedTextField(
            value = themeName,
            onValueChange = onThemeNameChange,
            label = { Text("Theme Name") },
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        ColorPicker(label = "Primary", color = primaryColor, onColorChange = onPrimaryColorChange)
        ColorPicker(label = "Secondary", color = secondaryColor, onColorChange = onSecondaryColorChange)
        ColorPicker(label = "Tertiary", color = tertiaryColor, onColorChange = onTertiaryColorChange)
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Row {
            Button(onClick = onSave, enabled = themeName.isNotBlank()) {
                Text("Save")
            }
            Spacer(modifier = Modifier.width(8.dp))
            TextButton(onClick = onCancel) {
                Text("Cancel")
            }
        }
    }
}

@Composable
fun ColorPicker(label: String, color: Color, onColorChange: (Color) -> Unit) {
    val colors = listOf(Color.Red, Color.Green, Color.Blue, Color.Yellow, Color.Cyan, Color.Magenta, Color.Black, Color.White, Color.Gray)
    
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Text(label, style = MaterialTheme.typography.titleMedium)
        LazyRow(contentPadding = PaddingValues(top = 8.dp)) {
            items(colors) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .padding(4.dp)
                        .clip(CircleShape)
                        .background(it)
                        .clickable { onColorChange(it) }
                        .then(
                            if (it == color) {
                                Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                            } else Modifier
                        )
                )
            }
        }
    }
}
