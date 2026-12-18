package com.example.fluffy

import android.content.Context
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsClient
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import java.util.concurrent.CopyOnWriteArrayList

class Net(ctx: Context, private val cb: Callback) {

    interface Callback {
        fun onStatus(text: String)
        fun onRoomFound(id: String, name: String)
        fun onRoomLost(id: String)
        fun onClientJoined(id: String)
        fun onClientLeft(id: String)
        fun onConnectedToHost(hostId: String)
        fun onDisconnectedFromHost()
        fun onMessage(from: String, msg: String)
    }

    private val client: ConnectionsClient = Nearby.getConnectionsClient(ctx)
    private val serviceId = "com.example.fluffy.room"
    private val connected = CopyOnWriteArrayList<String>()
    private var asHost = false

    private val payloadCb = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            val b = payload.asBytes() ?: return
            cb.onMessage(endpointId, String(b, Charsets.UTF_8))
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {}
    }

    private val lifecycle = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            if (asHost && connected.size >= 3) {
                client.rejectConnection(endpointId)
                return
            }
            client.acceptConnection(endpointId, payloadCb)
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            if (!result.status.isSuccess) {
                cb.onStatus("Не удалось подключиться")
                return
            }
            if (asHost) {
                if (connected.size >= 3) {
                    client.disconnectFromEndpoint(endpointId)
                    return
                }
                connected.add(endpointId)
                cb.onClientJoined(endpointId)
            } else {
                connected.add(endpointId)
                client.stopDiscovery()
                cb.onConnectedToHost(endpointId)
            }
        }

        override fun onDisconnected(endpointId: String) {
            connected.remove(endpointId)
            if (asHost) cb.onClientLeft(endpointId) else cb.onDisconnectedFromHost()
        }
    }

    private val discoveryCb = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            cb.onRoomFound(endpointId, info.endpointName)
        }

        override fun onEndpointLost(endpointId: String) {
            cb.onRoomLost(endpointId)
        }
    }

    fun startHost(name: String) {
        stopAll()
        asHost = true
        val o = AdvertisingOptions.Builder().setStrategy(Strategy.P2P_STAR).build()
        client.startAdvertising(name, serviceId, lifecycle, o)
            .addOnFailureListener { cb.onStatus("Не удалось создать комнату: ${it.message}") }
    }

    fun startJoin() {
        stopAll()
        asHost = false
        val o = DiscoveryOptions.Builder().setStrategy(Strategy.P2P_STAR).build()
        client.startDiscovery(serviceId, discoveryCb, o)
            .addOnFailureListener { cb.onStatus("Не удалось искать комнаты: ${it.message}") }
    }

    fun connectTo(id: String, myName: String) {
        client.requestConnection(myName, id, lifecycle)
            .addOnFailureListener { cb.onStatus("Ошибка подключения: ${it.message}") }
    }

    fun send(id: String, msg: String) {
        client.sendPayload(id, Payload.fromBytes(msg.toByteArray(Charsets.UTF_8)))
    }

    fun sendAll(msg: String) {
        if (connected.isEmpty()) return
        client.sendPayload(ArrayList(connected), Payload.fromBytes(msg.toByteArray(Charsets.UTF_8)))
    }

    fun stopAll() {
        client.stopAdvertising()
        client.stopDiscovery()
        client.stopAllEndpoints()
        connected.clear()
    }
}
