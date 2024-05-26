package live.lingting.subconvertter

import live.lingting.framework.util.StreamUtils

/**
 * @author lingting 2024-05-25 15:52
 */
object Rules {
    private val direct: List<String>
    private val reject: List<String>
    private val proxy: List<String>

    init {
        val yml = Area.javaClass.getResourceAsStream("/rules.yml").use {
            StreamUtils.toString(it)
        }
        val map = Yml.load<Map<String, Any>>(yml)!!
        val rules = map["rules"] as Map<String, List<String>>
        direct = rules["direct"]!!
        reject = rules["reject"]!!
        proxy = rules["proxy"]!!
    }

    private fun addServer(server: String, raw: String) = raw.let {
        val list = it.split(",").toMutableList()
        list.add(2, server)
        list.joinToString { i -> i }
    }

    fun getDirect(server: String) = direct.map { addServer(server, it) }
    fun getReject(server: String) = reject.map { addServer(server, it) }
    fun getProxy(server: String) = proxy.map { addServer(server, it) }
}
