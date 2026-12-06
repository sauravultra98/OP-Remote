package com.opremote.tv.wifi

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.view.KeyEvent
import com.opremote.tv.BuildConfig
import com.opremote.tv.util.AppLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.math.BigInteger
import java.net.InetSocketAddress
import java.net.Socket
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.security.interfaces.RSAPublicKey
import java.util.Date
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

data class DiscoveredTv(
    val name: String,
    val hostIp: String
)

enum class WifiConnectionState {
    DISCONNECTED,
    CONNECTING,
    AWAITING_PIN,
    CONNECTED
}

class AndroidTvRemoteManager(private val context: Context) {

    private companion object {
        const val KEY_ALIAS = "op_remote_tv_v3"
        const val PREFS_NAME = "op_remote_wifi"
        const val PREF_TV_IP = "paired_tv_ip"
        const val PREF_TV_NAME = "paired_tv_name"
        const val SERVICE_TYPE = "_androidtvremote2._tcp."
        const val PAIRING_PORT = 6467
        const val REMOTE_PORT = 6466
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _connectionState = MutableStateFlow(WifiConnectionState.DISCONNECTED)
    val connectionState: StateFlow<WifiConnectionState> = _connectionState.asStateFlow()

    private val _discoveredTvs = MutableStateFlow<List<DiscoveredTv>>(emptyList())
    val discoveredTvs: StateFlow<List<DiscoveredTv>> = _discoveredTvs.asStateFlow()

    private val _pairedTvName = MutableStateFlow(prefs.getString(PREF_TV_NAME, null))
    val pairedTvName: StateFlow<String?> = _pairedTvName.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _tvVolumeLevel = MutableStateFlow<Int?>(null)
    val tvVolumeLevel: StateFlow<Int?> = _tvVolumeLevel.asStateFlow()

    private val _tvVolumeMax = MutableStateFlow(100)
    val tvVolumeMax: StateFlow<Int> = _tvVolumeMax.asStateFlow()

    private val _tvMuted = MutableStateFlow<Boolean?>(null)
    val tvMuted: StateFlow<Boolean?> = _tvMuted.asStateFlow()

    private var remoteSocket: SSLSocket? = null
    private var remoteOut: OutputStream? = null
    private var readerJob: Job? = null
    private val sendMutex = Mutex()

    private var pairingSocket: SSLSocket? = null
    private var pairingOut: OutputStream? = null
    private var pairingIn: InputStream? = null
    private var pairingClientCert: X509Certificate? = null
    private var pairingServerCert: X509Certificate? = null
    private var pairingTargetIp: String? = null
    private var pairingTargetName: String? = null

    private var imeCounter = 0
    private var fieldCounter = 0
    private var imeSessionActive = false

    private var nsdManager: NsdManager? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null

    init {
        registerWifiAutoReconnect()
    }

    private fun registerWifiAutoReconnect() {
        try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return
            val request = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .build()
            cm.registerNetworkCallback(request, object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    autoConnectIfPaired()
                }
            })
        } catch (_: Exception) {
            // Fallback to ON_RESUME autoConnectIfPaired
        }
    }

    val isConnected: Boolean
        get() = _connectionState.value == WifiConnectionState.CONNECTED

    val savedTvIp: String?
        get() = prefs.getString(PREF_TV_IP, null)

    @Synchronized
    fun autoConnectIfPaired() {
        val ip = savedTvIp ?: return
        if (_connectionState.value == WifiConnectionState.CONNECTED ||
            _connectionState.value == WifiConnectionState.CONNECTING
        ) return
        _connectionState.value = WifiConnectionState.CONNECTING
        scope.launch {
            connectRemote(ip)
        }
    }

    fun startDiscovery() {
        stopDiscovery()
        _discoveredTvs.value = emptyList()
        try {
            val manager = context.getSystemService(Context.NSD_SERVICE) as NsdManager
            nsdManager = manager
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) {}
                override fun onServiceFound(service: NsdServiceInfo) {
                    if (service.serviceType.contains("androidtvremote2")) {
                        @Suppress("DEPRECATION")
                        manager.resolveService(service, object : NsdManager.ResolveListener {
                            override fun onResolveFailed(si: NsdServiceInfo, errorCode: Int) {}
                            override fun onServiceResolved(resolved: NsdServiceInfo) {
                                @Suppress("DEPRECATION")
                                val host = resolved.host?.hostAddress ?: return
                                val tv = DiscoveredTv(
                                    name = resolved.serviceName.ifBlank { "OnePlus TV" },
                                    hostIp = host
                                )
                                val current = _discoveredTvs.value
                                if (current.none { it.hostIp == tv.hostIp }) {
                                    _discoveredTvs.value = current + tv
                                }
                            }
                        })
                    }
                }
                override fun onServiceLost(service: NsdServiceInfo) {}
                override fun onDiscoveryStopped(serviceType: String) {}
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
            }
            discoveryListener = listener
            manager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        } catch (_: Exception) {
            // Manual IP entry remains available
        }
    }

    fun stopDiscovery() {
        try {
            discoveryListener?.let { nsdManager?.stopServiceDiscovery(it) }
        } catch (_: Exception) {
        } finally {
            discoveryListener = null
        }
    }

    fun startPairing(ip: String, tvName: String = "OnePlus TV") {
        scope.launch {
            closePairingSocket()
            _connectionState.value = WifiConnectionState.CONNECTING
            _statusMessage.value = "Connecting to $ip..."
            try {
                val sslCtx = createSslContext()
                val socket = sslCtx.socketFactory.createSocket(ip, PAIRING_PORT) as SSLSocket
                socket.soTimeout = 15000
                socket.startHandshake()

                val serverCert = socket.session.peerCertificates.firstOrNull() as? X509Certificate
                    ?: throw IllegalStateException("No TV certificate")
                val clientCert = getOrCreateClientCertificate()

                val out = socket.outputStream
                val input = socket.inputStream

                // 1. PairingRequest
                val req = ProtoWire.buildMessage {
                    ProtoWire.fieldVarint(this, 1, 2)
                    ProtoWire.fieldVarint(this, 2, 200)
                    ProtoWire.fieldBytes(this, 10, ProtoWire.buildMessage {
                        ProtoWire.fieldString(this, 1, "opremote")
                        ProtoWire.fieldString(this, 2, "OP Remote")
                    })
                }
                ProtoWire.writeLengthDelimitedFrame(out, req)
                ProtoWire.readLengthDelimitedFrame(input) // PairingRequestAck

                // 2. PairingOption
                val opt = ProtoWire.buildMessage {
                    ProtoWire.fieldVarint(this, 1, 2)
                    ProtoWire.fieldVarint(this, 2, 200)
                    ProtoWire.fieldBytes(this, 20, ProtoWire.buildMessage {
                        ProtoWire.fieldBytes(this, 1, ProtoWire.buildMessage {
                            ProtoWire.fieldVarint(this, 1, 3) // HEXADECIMAL
                            ProtoWire.fieldVarint(this, 2, 6)
                        })
                        ProtoWire.fieldVarint(this, 3, 1) // ROLE_TYPE_INPUT
                    })
                }
                ProtoWire.writeLengthDelimitedFrame(out, opt)
                ProtoWire.readLengthDelimitedFrame(input) // PairingOption

                // 3. PairingConfiguration
                val cfg = ProtoWire.buildMessage {
                    ProtoWire.fieldVarint(this, 1, 2)
                    ProtoWire.fieldVarint(this, 2, 200)
                    ProtoWire.fieldBytes(this, 30, ProtoWire.buildMessage {
                        ProtoWire.fieldBytes(this, 1, ProtoWire.buildMessage {
                            ProtoWire.fieldVarint(this, 1, 3)
                            ProtoWire.fieldVarint(this, 2, 6)
                        })
                        ProtoWire.fieldVarint(this, 2, 1)
                    })
                }
                ProtoWire.writeLengthDelimitedFrame(out, cfg)
                ProtoWire.readLengthDelimitedFrame(input) // PairingConfigurationAck

                pairingSocket = socket
                pairingOut = out
                pairingIn = input
                pairingClientCert = clientCert
                pairingServerCert = serverCert
                pairingTargetIp = ip
                pairingTargetName = tvName

                _connectionState.value = WifiConnectionState.AWAITING_PIN
                _statusMessage.value = "Enter the 6-character code shown on your TV"
            } catch (e: Exception) {
                closePairingSocket()
                _connectionState.value = WifiConnectionState.DISCONNECTED
                _statusMessage.value = "Pairing failed: ${e.message ?: "Check TV IP & Wi-Fi"}"
            }
        }
    }

    fun submitPairingPin(pin: String) {
        val cleanPin = pin.trim().uppercase()
        if (cleanPin.length < 6) {
            _statusMessage.value = "Enter all 6 characters shown on your TV"
            return
        }
        scope.launch {
            try {
                val out = pairingOut ?: throw IllegalStateException("Pairing session closed")
                val input = pairingIn ?: throw IllegalStateException("Pairing session closed")
                val clientPub = pairingClientCert?.publicKey as? RSAPublicKey
                    ?: throw IllegalStateException("Missing client key")
                val serverPub = pairingServerCert?.publicKey as? RSAPublicKey
                    ?: throw IllegalStateException("Missing TV key")

                val nonceBytes = hexToBytes(cleanPin.substring(2, 6))
                val digest = MessageDigest.getInstance("SHA-256").apply {
                    update(stripLeadingZero(clientPub.modulus))
                    update(stripLeadingZero(clientPub.publicExponent))
                    update(stripLeadingZero(serverPub.modulus))
                    update(stripLeadingZero(serverPub.publicExponent))
                    update(nonceBytes)
                }.digest()

                val secretMsg = ProtoWire.buildMessage {
                    ProtoWire.fieldVarint(this, 1, 2)
                    ProtoWire.fieldVarint(this, 2, 200)
                    ProtoWire.fieldBytes(this, 40, ProtoWire.buildMessage {
                        ProtoWire.fieldBytes(this, 1, digest)
                    })
                }
                ProtoWire.writeLengthDelimitedFrame(out, secretMsg)
                val ackFrame = ProtoWire.readLengthDelimitedFrame(input)
                val fields = ProtoWire.parseFields(ackFrame)
                val status = (fields[2]?.firstOrNull() as? Long) ?: 0L

                val ip = pairingTargetIp ?: ""
                val name = pairingTargetName ?: "OnePlus TV"
                closePairingSocket()

                if (status == 200L && ip.isNotBlank()) {
                    prefs.edit()
                        .putString(PREF_TV_IP, ip)
                        .putString(PREF_TV_NAME, name)
                        .apply()
                    _pairedTvName.value = name
                    _statusMessage.value = "Paired with $name!"
                    connectRemote(ip)
                } else {
                    _connectionState.value = WifiConnectionState.DISCONNECTED
                    _statusMessage.value = "Incorrect PIN. Please try pairing again."
                }
            } catch (e: Exception) {
                closePairingSocket()
                _connectionState.value = WifiConnectionState.DISCONNECTED
                _statusMessage.value = "PIN verification failed: ${e.message ?: "Retry"}"
            }
        }
    }

    private suspend fun connectRemote(ip: String) = withContext(Dispatchers.IO) {
        disconnectRemote()
        _connectionState.value = WifiConnectionState.CONNECTING
        try {
            val sslCtx = createSslContext()
            val plain = Socket().apply {
                keepAlive = true
                tcpNoDelay = true
                connect(InetSocketAddress(ip, REMOTE_PORT), 3500)
            }
            val socket = sslCtx.socketFactory.createSocket(plain, ip, REMOTE_PORT, true) as SSLSocket
            socket.soTimeout = 0
            socket.startHandshake()

            val out = socket.outputStream
            val input = socket.inputStream

            // Read TV RemoteConfigure
            ProtoWire.readLengthDelimitedFrame(input)

            // Send Client RemoteConfigure
            val clientCfg = ProtoWire.buildMessage {
                ProtoWire.fieldBytes(this, 1, ProtoWire.buildMessage {
                    ProtoWire.fieldVarint(this, 1, 622)
                    ProtoWire.fieldBytes(this, 2, ProtoWire.buildMessage {
                        ProtoWire.fieldString(this, 1, Build.MODEL)
                        ProtoWire.fieldString(this, 2, Build.MANUFACTURER)
                        ProtoWire.fieldVarint(this, 3, 1)
                        ProtoWire.fieldString(this, 4, "1")
                        ProtoWire.fieldString(this, 5, BuildConfig.APPLICATION_ID)
                        ProtoWire.fieldString(this, 6, BuildConfig.VERSION_NAME)
                    })
                })
            }
            ProtoWire.writeLengthDelimitedFrame(out, clientCfg)

            // Read RemoteSetActive
            ProtoWire.readLengthDelimitedFrame(input)

            // Send RemoteSetActive
            val setActive = ProtoWire.buildMessage {
                ProtoWire.fieldBytes(this, 2, ProtoWire.buildMessage {
                    ProtoWire.fieldVarint(this, 1, 622)
                })
            }
            ProtoWire.writeLengthDelimitedFrame(out, setActive)

            remoteSocket = socket
            remoteOut = out
            _connectionState.value = WifiConnectionState.CONNECTED
            _statusMessage.value = "Connected via Wi-Fi"
            AppLogger.log("WIFI", "Connected remote session to $ip:$REMOTE_PORT")

            readerJob = scope.launch {
                try {
                    while (true) {
                        val frame = ProtoWire.readLengthDelimitedFrame(input)
                        val fields = ProtoWire.parseFields(frame)
                        // Reply to RemotePingRequest (field 8) with RemotePingResponse (field 9)
                        val pingBytes = fields[8]?.firstOrNull() as? ByteArray
                        if (pingBytes != null) {
                            val pingFields = ProtoWire.parseFields(pingBytes)
                            val val1 = (pingFields[1]?.firstOrNull() as? Long) ?: 0L
                            val pong = ProtoWire.buildMessage {
                                ProtoWire.fieldBytes(this, 9, ProtoWire.buildMessage {
                                    ProtoWire.fieldVarint(this, 1, val1)
                                })
                            }
                            synchronized(this@AndroidTvRemoteManager) {
                                ProtoWire.writeLengthDelimitedFrame(out, pong)
                            }
                        }
                        val nonPingKeys = fields.keys.filter { it != 8 && it != 9 && it != 50 }
                        if (nonPingKeys.isNotEmpty()) {
                            AppLogger.log("WIFI", "TV msg fields=$nonPingKeys")
                        }
                        // Track IME counter from RemoteImeKeyInject (field 20)
                        val imeKeyBytes = fields[20]?.firstOrNull() as? ByteArray
                        if (imeKeyBytes != null) {
                            val f20 = ProtoWire.parseFields(imeKeyBytes)
                            val appInfoBytes = f20[1]?.firstOrNull() as? ByteArray
                            if (appInfoBytes != null) {
                                val af = ProtoWire.parseFields(appInfoBytes)
                                (af[1]?.firstOrNull() as? Long)?.let { imeCounter = it.toInt() }
                            }
                            val statusBytes = f20[2]?.firstOrNull() as? ByteArray
                            if (statusBytes != null) {
                                val sf = ProtoWire.parseFields(statusBytes)
                                (sf[1]?.firstOrNull() as? Long)?.let { fieldCounter = it.toInt() }
                            }
                            imeSessionActive = true
                            AppLogger.log("WIFI", "TV IME f20 (ime=$imeCounter field=$fieldCounter)")
                        }
                        // Track IME counter from RemoteImeBatchEdit (field 21)
                        val imeBatchBytes = fields[21]?.firstOrNull() as? ByteArray
                        if (imeBatchBytes != null) {
                            val bf = ProtoWire.parseFields(imeBatchBytes)
                            (bf[1]?.firstOrNull() as? Long)?.let { imeCounter = it.toInt() }
                            (bf[2]?.firstOrNull() as? Long)?.let { fieldCounter = it.toInt() }
                            imeSessionActive = true
                            AppLogger.log("WIFI", "TV IME f21 (ime=$imeCounter field=$fieldCounter)")
                        }
                        // Track IME counter from RemoteImeShowRequest (field 22 -> field 2 is RemoteTextFieldStatus)
                        val imeShowBytes = fields[22]?.firstOrNull() as? ByteArray
                        if (imeShowBytes != null) {
                            val imeFields = ProtoWire.parseFields(imeShowBytes)
                            val statusBytes = imeFields[2]?.firstOrNull() as? ByteArray
                            if (statusBytes != null) {
                                val sf = ProtoWire.parseFields(statusBytes)
                                (sf[1]?.firstOrNull() as? Long)?.let { fieldCounter = it.toInt() }
                            }
                            imeSessionActive = true
                            AppLogger.log("WIFI", "TV IME f22 (ime=$imeCounter field=$fieldCounter)")
                        }
                        // Parse RemoteSetVolumeLevel (field 50)
                        val volBytes = fields[50]?.firstOrNull() as? ByteArray
                        if (volBytes != null) {
                            val vf = ProtoWire.parseFields(volBytes)
                            val maxVol = (vf[6]?.firstOrNull() as? Long)?.toInt()?.takeIf { it > 0 }
                            val level = (vf[7]?.firstOrNull() as? Long)?.toInt()
                            val muted = (vf[8]?.firstOrNull() as? Long)?.let { it != 0L }
                            if (maxVol != null) _tvVolumeMax.value = maxVol
                            if (level != null) _tvVolumeLevel.value = level
                            if (muted != null) _tvMuted.value = muted
                            AppLogger.log("WIFI", "TV volume=${level ?: "?"}/${maxVol ?: _tvVolumeMax.value} muted=${muted ?: "?"}")
                        }
                    }
                } catch (e: Exception) {
                    AppLogger.log("WIFI", "Reader disconnected: ${e.message}")
                    _connectionState.value = WifiConnectionState.DISCONNECTED
                    if (prefs.getString(PREF_TV_IP, null) != null) {
                        scope.launch {
                            delay(1500)
                            autoConnectIfPaired()
                        }
                    }
                }
            }
        } catch (e: Exception) {
            AppLogger.log("WIFI", "Connect failed ($ip): ${e.message}")
            disconnectRemote()
            _connectionState.value = WifiConnectionState.DISCONNECTED
            rediscoverPairedTvAndConnect(ip)
        }
    }

    private fun rediscoverPairedTvAndConnect(failedIp: String) {
        val targetName = prefs.getString(PREF_TV_NAME, null) ?: return
        try {
            val manager = context.getSystemService(Context.NSD_SERVICE) as NsdManager
            var resolvedOnce = false
            var outerListener: NsdManager.DiscoveryListener? = null
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) {}
                override fun onServiceFound(service: NsdServiceInfo) {
                    if (resolvedOnce || !service.serviceType.contains("androidtvremote2")) return
                    @Suppress("DEPRECATION")
                    manager.resolveService(service, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(si: NsdServiceInfo, errorCode: Int) {}
                        override fun onServiceResolved(resolved: NsdServiceInfo) {
                            if (resolvedOnce) return
                            @Suppress("DEPRECATION")
                            val newIp = resolved.host?.hostAddress ?: return
                            val name = resolved.serviceName.ifBlank { "OnePlus TV" }
                            if (name.equals(targetName, ignoreCase = true) && newIp != failedIp) {
                                resolvedOnce = true
                                prefs.edit().putString(PREF_TV_IP, newIp).apply()
                                AppLogger.log("WIFI", "Rediscovered $name at new IP $newIp")
                                try {
                                    outerListener?.let { manager.stopServiceDiscovery(it) }
                                } catch (_: Exception) {}
                                autoConnectIfPaired()
                            }
                        }
                    })
                }
                override fun onServiceLost(service: NsdServiceInfo) {}
                override fun onDiscoveryStopped(serviceType: String) {}
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
            }
            outerListener = listener
            manager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
            scope.launch {
                kotlinx.coroutines.delay(5000)
                try {
                    manager.stopServiceDiscovery(listener)
                } catch (_: Exception) {}
            }
        } catch (_: Exception) {
            // Ignore mDNS rediscovery errors
        }
    }

    fun sendKeyCode(keyCode: Int): Boolean {
        val out = remoteOut ?: run {
            AppLogger.log("WIFI", "Skipped keyCode=$keyCode (reconnecting)")
            autoConnectIfPaired()
            return false
        }
        scope.launch {
            sendMutex.withLock {
                sendKeyCodeLocked(out, keyCode)
            }
        }
        return true
    }

    fun sendKeyCodeFast(keyCode: Int): Boolean {
        val out = remoteOut ?: run {
            autoConnectIfPaired()
            return false
        }
        scope.launch {
            sendMutex.withLock {
                try {
                    val shortPress = ProtoWire.buildMessage {
                        ProtoWire.fieldBytes(this, 10, ProtoWire.buildMessage {
                            ProtoWire.fieldVarint(this, 1, keyCode.toLong())
                            ProtoWire.fieldVarint(this, 2, 3) // SHORT press (1 frame)
                        })
                    }
                    synchronized(this@AndroidTvRemoteManager) {
                        ProtoWire.writeLengthDelimitedFrame(out, shortPress)
                    }
                } catch (e: Exception) {
                    AppLogger.log("WIFI", "Fast keyCode=$keyCode failed: ${e.message}")
                    _connectionState.value = WifiConnectionState.DISCONNECTED
                }
            }
        }
        return true
    }

    fun sendText(text: String): Boolean {
        val out = remoteOut ?: run {
            AppLogger.log("WIFI", "Skipped text (reconnecting)")
            autoConnectIfPaired()
            return false
        }
        if (text.isEmpty()) return false
        scope.launch {
            sendMutex.withLock {
                try {
                    val batch = ProtoWire.buildMessage {
                        ProtoWire.fieldBytes(this, 21, ProtoWire.buildMessage {
                            ProtoWire.fieldVarint(this, 1, imeCounter.toLong())
                            ProtoWire.fieldVarint(this, 2, fieldCounter.toLong())
                            ProtoWire.fieldBytes(this, 3, ProtoWire.buildMessage {
                                ProtoWire.fieldVarint(this, 1, 1) // insert
                                ProtoWire.fieldBytes(this, 2, ProtoWire.buildMessage {
                                    ProtoWire.fieldVarint(this, 1, text.length.toLong())
                                    ProtoWire.fieldVarint(this, 2, text.length.toLong())
                                    ProtoWire.fieldString(this, 3, text)
                                })
                            })
                        })
                    }
                    synchronized(this@AndroidTvRemoteManager) {
                        ProtoWire.writeLengthDelimitedFrame(out, batch)
                    }
                    AppLogger.log("WIFI", "Sent IME text='$text' (ime=$imeCounter field=$fieldCounter)")
                } catch (e: Exception) {
                    AppLogger.log("WIFI", "IME text failed: ${e.message}")
                    _connectionState.value = WifiConnectionState.DISCONNECTED
                }
            }
        }
        return true
    }

    private suspend fun sendKeyCodeLocked(out: OutputStream, keyCode: Int) {
        try {
            val down = ProtoWire.buildMessage {
                ProtoWire.fieldBytes(this, 10, ProtoWire.buildMessage {
                    ProtoWire.fieldVarint(this, 1, keyCode.toLong())
                    ProtoWire.fieldVarint(this, 2, 1) // START_LONG (key down)
                })
            }
            val up = ProtoWire.buildMessage {
                ProtoWire.fieldBytes(this, 10, ProtoWire.buildMessage {
                    ProtoWire.fieldVarint(this, 1, keyCode.toLong())
                    ProtoWire.fieldVarint(this, 2, 2) // END_LONG (key up)
                })
            }
            synchronized(this@AndroidTvRemoteManager) {
                ProtoWire.writeLengthDelimitedFrame(out, down)
            }
            kotlinx.coroutines.delay(25)
            synchronized(this@AndroidTvRemoteManager) {
                ProtoWire.writeLengthDelimitedFrame(out, up)
            }
            AppLogger.log("WIFI", "Sent keyCode=$keyCode")
        } catch (e: Exception) {
            AppLogger.log("WIFI", "Send keyCode=$keyCode failed: ${e.message}")
            _connectionState.value = WifiConnectionState.DISCONNECTED
        }
    }

    private fun keyCodeForChar(ch: Char): Int? {
        val lower = ch.lowercaseChar()
        return when {
            lower in 'a'..'z' -> KeyEvent.KEYCODE_A + (lower - 'a')
            lower in '0'..'9' -> KeyEvent.KEYCODE_0 + (lower - '0')
            lower == ' ' -> KeyEvent.KEYCODE_SPACE
            lower == '.' -> KeyEvent.KEYCODE_PERIOD
            lower == ',' -> KeyEvent.KEYCODE_COMMA
            lower == '-' -> KeyEvent.KEYCODE_MINUS
            lower == '/' -> KeyEvent.KEYCODE_SLASH
            lower == '@' -> KeyEvent.KEYCODE_AT
            lower == '\n' -> KeyEvent.KEYCODE_ENTER
            else -> null
        }
    }

    fun unpair() {
        prefs.edit().clear().apply()
        _pairedTvName.value = null
        disconnectRemote()
    }

    private fun disconnectRemote() {
        readerJob?.cancel()
        readerJob = null
        try {
            remoteSocket?.close()
        } catch (_: Exception) {
        } finally {
            remoteSocket = null
            remoteOut = null
        }
    }

    private fun closePairingSocket() {
        try {
            pairingSocket?.close()
        } catch (_: Exception) {
        } finally {
            pairingSocket = null
            pairingOut = null
            pairingIn = null
        }
    }

    private fun loadOrCreateKeyStore(): KeyStore {
        val ksFile = File(context.filesDir, "op_remote_tv.p12")
        val pass = "opremote".toCharArray()
        val ks = KeyStore.getInstance("PKCS12")

        if (ksFile.exists()) {
            try {
                FileInputStream(ksFile).use { ks.load(it, pass) }
                if (ks.getCertificate(KEY_ALIAS) is X509Certificate) {
                    return ks
                }
            } catch (_: Exception) {
                ksFile.delete()
            }
        }

        ks.load(null, pass)
        val kpg = KeyPairGenerator.getInstance("RSA")
        kpg.initialize(2048, SecureRandom())
        val keyPair = kpg.generateKeyPair()

        val subject = X500Name("CN=OP Remote, O=OPRemote, C=US")
        val now = System.currentTimeMillis()
        val notBefore = Date(now - 86_400_000L)
        val notAfter = Date(now + 10L * 365 * 86_400_000L)
        val serial = BigInteger.valueOf(now)

        val certBuilder = JcaX509v3CertificateBuilder(
            subject,
            serial,
            notBefore,
            notAfter,
            subject,
            keyPair.public
        )
        val signer = JcaContentSignerBuilder("SHA256WithRSA").build(keyPair.private)
        val cert = JcaX509CertificateConverter().getCertificate(certBuilder.build(signer))

        ks.setKeyEntry(KEY_ALIAS, keyPair.private, pass, arrayOf(cert))
        FileOutputStream(ksFile).use { ks.store(it, pass) }
        return ks
    }

    private fun getOrCreateClientCertificate(): X509Certificate {
        val ks = loadOrCreateKeyStore()
        return ks.getCertificate(KEY_ALIAS) as X509Certificate
    }

    private fun createSslContext(): SSLContext {
        val ks = loadOrCreateKeyStore()
        val pass = "opremote".toCharArray()
        val kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm()).apply {
            init(ks, pass)
        }
        val trustAll = arrayOf<TrustManager>(object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) {}
            override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {}
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        })
        return SSLContext.getInstance("TLS").apply {
            init(kmf.keyManagers, trustAll, SecureRandom())
        }
    }

    private fun stripLeadingZero(value: BigInteger): ByteArray {
        val bytes = value.toByteArray()
        return if (bytes.size > 1 && bytes[0] == 0.toByte()) {
            bytes.copyOfRange(1, bytes.size)
        } else {
            bytes
        }
    }

    private fun hexToBytes(hex: String): ByteArray {
        val len = hex.length
        val out = ByteArray(len / 2)
        var i = 0
        while (i < len) {
            out[i / 2] = ((Character.digit(hex[i], 16) shl 4) + Character.digit(hex[i + 1], 16)).toByte()
            i += 2
        }
        return out
    }

    object KeyCodes {
        const val HOME = KeyEvent.KEYCODE_HOME
        const val BACK = KeyEvent.KEYCODE_BACK
        const val DPAD_UP = KeyEvent.KEYCODE_DPAD_UP
        const val DPAD_DOWN = KeyEvent.KEYCODE_DPAD_DOWN
        const val DPAD_LEFT = KeyEvent.KEYCODE_DPAD_LEFT
        const val DPAD_RIGHT = KeyEvent.KEYCODE_DPAD_RIGHT
        const val DPAD_CENTER = KeyEvent.KEYCODE_DPAD_CENTER
        const val VOLUME_UP = KeyEvent.KEYCODE_VOLUME_UP
        const val VOLUME_DOWN = KeyEvent.KEYCODE_VOLUME_DOWN
        const val POWER = KeyEvent.KEYCODE_POWER
        const val MUTE = KeyEvent.KEYCODE_VOLUME_MUTE
        const val SETTINGS = KeyEvent.KEYCODE_SETTINGS
        const val SEARCH = KeyEvent.KEYCODE_SEARCH
        const val SLASH = KeyEvent.KEYCODE_SLASH
        const val ENTER = KeyEvent.KEYCODE_ENTER
        const val DEL = KeyEvent.KEYCODE_DEL
    }
}
