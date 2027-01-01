package com.sentaroh.smbsync2.sync

import jcifs.CIFSContext
import jcifs.SmbTransport
import jcifs.SmbTransportPool
import jcifs.context.CIFSContextWrapper
import java.io.IOException

/**
 * jcifs 2.1.39 constructs a second, portless IPC$ URL for share enumeration.
 * SmbTreeConnection uses this pool overload for both connections. Keep the
 * chosen server and port without changing the signing or pooling arguments.
 */
internal class ShareContext(
    delegate: CIFSContext,
    endpoint: LocalNetworkAddressGuard.Endpoint,
) : CIFSContextWrapper(delegate) {
    private val pool =
        object : SmbTransportPool by delegate.transportPool {
            override fun getSmbTransport(
                context: CIFSContext,
                host: String,
                port: Int,
                exclusive: Boolean,
                forceSigning: Boolean,
            ): SmbTransport {
                // IPv6 interface names are case-sensitive.
                if (endpoint.host != host) throw IOException()
                val selectedPort = if (endpoint.port == 0) port else endpoint.port
                return delegate.transportPool.getSmbTransport(context, host, selectedPort, exclusive, forceSigning)
            }
        }

    override fun getTransportPool(): SmbTransportPool = pool
}
