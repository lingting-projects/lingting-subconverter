package live.lingting.subconvertter

import org.slf4j.LoggerFactory
import java.io.IOException
import java.net.*
import java.net.Proxy

/**
 * @author lingting 2024-05-28 14:30
 */
class RequestProxySelector : ProxySelector() {
    private val log = LoggerFactory.getLogger(javaClass)
    private val p: Proxy

    init {
        val host = System.getenv("GIST_PROXY_HOST")
        val port = System.getenv("GIST_PROXY_PORT")
        p = if (!host.isNullOrBlank() && !port.isNullOrBlank()) {
            Proxy(Proxy.Type.HTTP, InetSocketAddress(host, port.toInt()))
        } else {
            Proxy.NO_PROXY
        }
    }

    override fun select(uri: URI?): MutableList<Proxy> {
        if (uri?.host != null && uri.host.contains("github")) {
            return mutableListOf(Proxy.NO_PROXY)
        }
        return mutableListOf(p)
    }

    override fun connectFailed(uri: URI?, sa: SocketAddress?, ioe: IOException?) {
        log.error("connect failed! uri: {}; sa: {}", uri, sa, ioe)
    }
}