package com.example.scrambot

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.PrintWriter
import java.net.InetSocketAddress
import java.net.Socket

class RobotController(private val ip: String, private val port: Int) {
    private var socket: Socket? = null
    private var out: PrintWriter? = null
    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private var connectionJob: Job? = null

    var isConnected = false
        private set

    fun connect() {
        if (connectionJob?.isActive == true) return
        
        connectionJob = scope.launch {
            while (isActive) {
                if (!isConnected) {
                    try {
                        socket = Socket()
                        socket?.connect(InetSocketAddress(ip, port), 2000) // 2 second timeout
                        out = PrintWriter(socket!!.getOutputStream(), true)
                        isConnected = true
                    } catch (e: Exception) {
                        isConnected = false
                        socket?.close()
                        socket = null
                        out = null
                    }
                } else {
                    // Check if socket is still alive by sending a heartbeat or checking status
                    if (socket?.isClosed == true || !socket!!.isConnected) {
                        isConnected = false
                    }
                }
                delay(3000) // Wait before next check/retry
            }
        }
    }

    fun sendCommand(command: String) {
        scope.launch {
            try {
                if (isConnected && out != null) {
                    out?.println(command)
                }
            } catch (e: Exception) {
                isConnected = false
                socket?.close()
            }
        }
    }

    fun disconnect() {
        connectionJob?.cancel()
        scope.launch {
            out?.close()
            socket?.close()
            isConnected = false
        }
    }
}
