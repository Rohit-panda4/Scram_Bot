package com.example.scrambot

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.scrambot.ui.theme.ScramBotTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

class MainActivity : ComponentActivity() {
    private val robotController = RobotController("192.168.4.1", 80)
    private lateinit var wifiHelper: WifiHelper

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.all { it.value }) {
            startWifiConnection()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Enable Immersive Fullscreen Mode
        hideSystemUI()
        
        enableEdgeToEdge()
        wifiHelper = WifiHelper(this)
        checkPermissionsAndConnect()

        setContent {
            ScramBotTheme(darkTheme = true) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF0D1117)
                ) {
                    RobotControlScreen(robotController, onReconnect = { startWifiConnection() })
                }
            }
        }
    }

    private fun hideSystemUI() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
        windowInsetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())
        
        // Legacy support for J2 Core (Android 8.1)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_FULLSCREEN)
        }
    }

    // Re-hide UI when focus is regained (e.g. after swiping for bars)
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemUI()
        }
    }

    private fun checkPermissionsAndConnect() {
        val permissions = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.NEARBY_WIFI_DEVICES)
        }
        val missingPermissions = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missingPermissions.isEmpty()) startWifiConnection()
        else requestPermissionLauncher.launch(missingPermissions.toTypedArray())
    }

    private fun startWifiConnection() {
        wifiHelper.connectToRobotWifi("AMR_Connect", "1234123400") {
            robotController.connect()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        robotController.disconnect()
    }
}

@Composable
fun RobotControlScreen(controller: RobotController, onReconnect: () -> Unit) {
    var speed by remember { mutableFloatStateOf(50f) }
    var verticalInput by remember { mutableFloatStateOf(0f) }
    var horizontalInput by remember { mutableFloatStateOf(0f) }
    var isLineFollowMode by remember { mutableStateOf(false) }
    var isStarted by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("SCANNING...") }

    val neonCyan = Color(0xFF00E5FF)
    val neonRed = Color(0xFFFF1744)
    val darkSurface = Color(0xFF161B22)

    LaunchedEffect(isStarted, isLineFollowMode, verticalInput, horizontalInput, speed) {
        while (isActive) {
            statusText = if (controller.isConnected) "SYSTEM ONLINE" else "LINK OFFLINE"
            if (isStarted && controller.isConnected) {
                val command = if (isLineFollowMode) "L:${speed.toInt()}"
                else "M:${verticalInput.toInt()}:${horizontalInput.toInt()}:${speed.toInt()}"
                controller.sendCommand(command)
            }
            delay(100)
        }
    }

    Box(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(32.dp))
                .background(darkSurface)
                .border(2.dp, Brush.linearGradient(listOf(neonCyan, Color.Transparent, neonCyan)), RoundedCornerShape(32.dp))
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = statusText,
                            color = if (controller.isConnected) neonCyan else neonRed,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 2.sp
                        )
                        Text(
                            text = if(isLineFollowMode) "MODE: AUTONOMOUS" else "MODE: MANUAL_CONTROL",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "THRUST: ${speed.toInt()}%",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Slider(
                            value = speed,
                            onValueChange = { speed = it },
                            valueRange = 0f..100f,
                            modifier = Modifier.width(180.dp),
                            colors = SliderDefaults.colors(
                                thumbColor = neonCyan,
                                activeTrackColor = neonCyan,
                                inactiveTrackColor = neonCyan.copy(alpha = 0.2f)
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("POWER", color = neonCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Joystick(
                            size = 180f,
                            thumbSize = 55f,
                            isVerticalOnly = true,
                            onValueChange = { verticalInput = -it.y * 100 }
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        FuturisticButton(
                            text = "START\nSYSTEM",
                            isActive = isStarted,
                            activeColor = Color(0xFF00C853),
                            onClick = { isStarted = !isStarted }
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        FuturisticButton(
                            text = "LINE\nSCAN",
                            isActive = isLineFollowMode,
                            activeColor = neonCyan,
                            onClick = { isLineFollowMode = !isLineFollowMode }
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("VECTOR", color = neonCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Joystick(
                            size = 180f,
                            thumbSize = 55f,
                            isHorizontalOnly = true,
                            onValueChange = { horizontalInput = it.x * 100 }
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onReconnect) {
                        Text("RE-ESTABLISH LINK", color = neonCyan.copy(alpha = 0.7f), fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun FuturisticButton(
    text: String,
    isActive: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .size(width = 130.dp, height = 90.dp)
            .border(
                width = 2.dp,
                color = if (isActive) activeColor else Color.White.copy(alpha = 0.2f),
                shape = RoundedCornerShape(16.dp)
            ),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isActive) activeColor.copy(alpha = 0.2f) else Color.Transparent
        ),
        contentPadding = PaddingValues(0.dp)
    ) {
        Text(
            text = text,
            textAlign = TextAlign.Center,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (isActive) activeColor else Color.White,
            lineHeight = 18.sp
        )
    }
}
