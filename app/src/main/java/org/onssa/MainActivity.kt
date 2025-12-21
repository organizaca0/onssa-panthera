package org.onssa

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import org.onssa.model.ConnectedDevice
import org.onssa.screens.AddNewContactScreen
import org.onssa.screens.ConversationListScreen
import org.onssa.screens.ConversationScreen
import org.onssa.screens.MyProfileScreen
import org.onssa.screens.ThemeScreen
import org.onssa.ui.theme.MyApplicationTheme
import org.onssa.utils.ThemeManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.UUID

// UUID for Serial Port Profile (SPP) which is commonly used by ESP32
private val SPP_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

// ViewModel to hold the selected device ID globally and manage Bluetooth connection
class AppViewModel : ViewModel() {
    private val _selectedDeviceId = MutableStateFlow<String?>(null)
    val selectedDeviceId = _selectedDeviceId.asStateFlow()

    private val _bluetoothDevices = MutableStateFlow<List<ConnectedDevice>>(emptyList())
    val bluetoothDevices = _bluetoothDevices.asStateFlow()

    private val _connectionStatus = MutableStateFlow("Disconnected")
    val connectionStatus = _connectionStatus.asStateFlow()

    private val _receivedPublicKey = MutableStateFlow<String?>(
        "8qT3yQzy0l6Zf0Z3q4Q7tZz8o8F4p1z3lH3v2cZTt1E="
    )
    val receivedPublicKey = _receivedPublicKey.asStateFlow()
    
    // Connection State
    private var bluetoothSocket: BluetoothSocket? = null
    private var inputStream: InputStream? = null
    private var outputStream: OutputStream? = null
    private var connectedDeviceMac: String? = null

    fun setDevices(devices: List<ConnectedDevice>) {
        _bluetoothDevices.value = devices
    }

    fun selectDevice(context: Context, deviceId: String, macAddress: String) {
        _selectedDeviceId.value = deviceId
        saveDefaultDevice(context, deviceId, macAddress)
        connectToDevice(macAddress)
    }

    private fun saveDefaultDevice(context: Context, deviceId: String, macAddress: String) {
        val prefs: SharedPreferences = context.getSharedPreferences("MyPrefs", Context.MODE_PRIVATE)
        with(prefs.edit()) {
            putString("DEFAULT_DEVICE_ID", deviceId)
            putString("DEFAULT_DEVICE_MAC", macAddress)
            apply()
        }
    }

    fun loadDefaultDevice(context: Context) {
        val prefs: SharedPreferences = context.getSharedPreferences("MyPrefs", Context.MODE_PRIVATE)
        val savedId = prefs.getString("DEFAULT_DEVICE_ID", null)
        val savedMac = prefs.getString("DEFAULT_DEVICE_MAC", null)
        if (savedId != null && savedMac != null) {
            _selectedDeviceId.value = savedId
            // Attempt auto-connect
             connectToDevice(savedMac)
        }
    }

    private fun connectToDevice(macAddress: String) {
        // Don't reconnect if already connected to the same device
        if (connectedDeviceMac == macAddress && bluetoothSocket?.isConnected == true) return

        // Disconnect previous
        disconnect()

        connectedDeviceMac = macAddress
        _connectionStatus.value = "Connecting to $macAddress..."

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val adapter = BluetoothAdapter.getDefaultAdapter()
                if (adapter == null) {
                     _connectionStatus.value = "Bluetooth not supported"
                     return@launch
                }
                
                val device: BluetoothDevice = adapter.getRemoteDevice(macAddress)
                
                try {
                    bluetoothSocket = device.createRfcommSocketToServiceRecord(SPP_UUID)
                    bluetoothSocket?.connect()
                    
                    inputStream = bluetoothSocket?.inputStream
                    outputStream = bluetoothSocket?.outputStream
                    
                    _connectionStatus.value = "Connected"
                    Log.d("Bluetooth", "Connected to $macAddress")
                    
                    // Start listening for messages
                    listenForMessages()
                    
                } catch (e: SecurityException) {
                    _connectionStatus.value = "Permission missing"
                    Log.e("Bluetooth", "Permission missing", e)
                } catch (e: IOException) {
                    _connectionStatus.value = "Connection failed"
                    Log.e("Bluetooth", "Connection failed", e)
                    try {
                        bluetoothSocket?.close()
                    } catch (e2: IOException) {
                        Log.e("Bluetooth", "unable to close socket", e2)
                    }
                    bluetoothSocket = null
                }
            } catch (e: Exception) {
                 _connectionStatus.value = "Error: ${e.message}"
            }
        }
    }
    
    private fun listenForMessages() {
        viewModelScope.launch(Dispatchers.IO) {
            val buffer = ByteArray(1024)
            var bytes: Int

            while (bluetoothSocket?.isConnected == true) {
                try {
                    val stream = inputStream ?: break
                    bytes = stream.read(buffer)
                    val incomingMessage = String(buffer, 0, bytes)
                    Log.d("BluetoothReceiver", "Received: $incomingMessage")
                    
                    // Treat the incoming message as the public key for now
                    _receivedPublicKey.value = incomingMessage
                    
                } catch (e: IOException) {
                    Log.d("Bluetooth", "Input stream was disconnected", e)
                    _connectionStatus.value = "Disconnected"
                    break
                }
            }
        }
    }

    fun disconnect() {
        try {
            bluetoothSocket?.close()
            bluetoothSocket = null
            _connectionStatus.value = "Disconnected"
        } catch (e: IOException) {
            Log.e("Bluetooth", "Could not close connection", e)
        }
    }

    fun sendData(message: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                outputStream?.write(message.toByteArray())
                Log.d("BluetoothSender", "Sent: $message")
            } catch (e: IOException) {
                Log.e("BluetoothSender", "Error sending data", e)
                _connectionStatus.value = "Send Failed"
            } catch (e: Exception) {
                 Log.e("BluetoothSender", "Error sending data (generic)", e)
            }
        }
    }
}

class MainActivity : ComponentActivity() {
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        // Check permissions on start
        checkPermissions()

        // Load Theme
        ThemeManager.loadThemes(this)

        setContent {
            MyApplicationTheme {
                val viewModel: AppViewModel = viewModel()
                
                // Load default device on start
                LaunchedEffect(Unit) {
                    viewModel.loadDefaultDevice(this@MainActivity)
                    loadPairedDevices(viewModel)
                }
                
                AppNavigation(viewModel)
            }
        }
    }

    private fun checkPermissions() {
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT
            )
        } else {
            arrayOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }

        val missingPermissions = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (missingPermissions.isNotEmpty()) {
            registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
                // Handle result
                if (result.all { it.value }) {
                    // Permissions granted, maybe reload devices
                }
            }.launch(missingPermissions.toTypedArray())
        }
    }
    
    private fun loadPairedDevices(viewModel: AppViewModel) {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED 
            && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return
        }
        
        val bluetoothManager = getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = bluetoothManager?.adapter ?: BluetoothAdapter.getDefaultAdapter()
        
        if (adapter != null && adapter.isEnabled) {
            val pairedDevices: Set<BluetoothDevice>? = adapter.bondedDevices
            val connectedDevicesList = pairedDevices?.map { device ->
                ConnectedDevice(
                    id = device.address, // Use MAC as ID for simplicity
                    name = device.name ?: "Unknown Device",
                    status = "Paired",
                    macAddress = device.address
                )
            } ?: emptyList()

            viewModel.setDevices(connectedDevicesList)
        } else {
             // Bluetooth off or unavailable
             viewModel.setDevices(emptyList()) // Provide an empty list
        }
    }
}

@Composable
fun AppNavigation(appViewModel: AppViewModel = viewModel()) {
    val navController = rememberNavController()
    val selectedDeviceId by appViewModel.selectedDeviceId.collectAsState()
    val devices by appViewModel.bluetoothDevices.collectAsState()
    val connectionStatus by appViewModel.connectionStatus.collectAsState()
    val receivedPublicKey by appViewModel.receivedPublicKey.collectAsState()
    
    // Context for saving preferences
    val context = LocalContext.current

    NavHost(navController = navController, startDestination = "conversations") {
        composable("conversations") {
            ConversationListScreen(
                onNavigateToConversation = { contactId ->
                    val encodedId = URLEncoder.encode(contactId, StandardCharsets.UTF_8.toString())
                    navController.navigate("conversation/$encodedId")
                },
                onNavigateToMyProfile = {
                    navController.navigate("profile")
                },
                onNavigateToTheme = {
                    navController.navigate("theme")
                },
                onScanResult = { result ->
                    val encodedResult = URLEncoder.encode(result, StandardCharsets.UTF_8.toString())
                    navController.navigate("scannedResult/$encodedResult")
                }
            )
        }
        composable(
            "conversation/{contactId}",
            arguments = listOf(navArgument("contactId") { type = NavType.StringType })
        ) { backStackEntry ->
            val contactId = backStackEntry.arguments?.getString("contactId") ?: ""
            ConversationScreen(
                contactId = contactId,
                onBack = { navController.popBackStack() }
            )
        }
        composable("profile") {
            MyProfileScreen(
                onBack = { navController.popBackStack() },
                selectedDeviceId = selectedDeviceId,
                onDeviceSelected = { id -> 
                    val device = devices.find { it.id == id }
                    if (device != null) {
                        appViewModel.selectDevice(context, device.id, device.macAddress)
                    }
                },
                devicesList = devices,
                connectionStatus = connectionStatus,
                publicKey = receivedPublicKey
            )
        }
        composable("theme") {
            ThemeScreen(onBack = { navController.popBackStack() })
        }
        composable(
            "scannedResult/{value}",
            arguments = listOf(navArgument("value") { type = NavType.StringType })
        ) { backStackEntry ->
             val value = backStackEntry.arguments?.getString("value") ?: ""
             AddNewContactScreen(
                 scannedValue = value, 
                 onBack = { navController.popBackStack() }
             )
        }
    }
}
