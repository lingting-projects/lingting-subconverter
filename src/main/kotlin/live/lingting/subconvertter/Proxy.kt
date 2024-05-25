package live.lingting.subconvertter

import live.lingting.framework.util.StringUtils
import org.slf4j.LoggerFactory
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

/**
 * @author lingting 2024-05-25 12:37
 */
@SuppressWarnings("kotlin:S6611")
class Proxy(val type: String, val name: String, val area: Area, val server: String, val port: Int, val password: String, val attributes: Map<String, Any>) {

    companion object {
        private val log = LoggerFactory.getLogger(Proxy::class.java)

        private fun decodeBase64(source: String): String {
            val base64 = StringUtils.base64(source)
            return String(base64, StandardCharsets.UTF_8)
        }

        fun parse(source: String): List<Proxy> {
            val split = source.replace("\r", "").split("\n")
            if (split.size == 1) {
                return parse(decodeBase64(split[0]))
            }

            val list = try {
                parseYaml(source)
            } catch (e: Exception) {
                parseTxt(split)
            }

            return list
        }

        private fun parseYaml(source: String): List<Proxy> {
            val yml = Yml.load<Map<String, Any>>(source) ?: emptyMap()
            val any = yml["proxies"] ?: return emptyList()
            val proxies = any as List<*>
            return try {
                proxies.filterNotNull().map {
                    val map = it as Map<*, *>
                    val type = map["type"]!!.toString()
                    val name = map.getOrDefault("name", "unknown").toString()
                    val server = map["server"]!!.toString()
                    val port = map["port"]!! as Int
                    val password = map["password"]!!.toString()
                    val attributes = HashMap<String, Any>()

                    map.filter { i -> i.key !in listOf("type", "name", "server", "port", "password") }
                        .forEach { (t, v) ->
                            if (t == null || v == null) {
                                return@forEach
                            }
                            attributes[t as String] = v
                        }

                    val area = Area.find(name)
                    Proxy(type, name, area, server, port, password, attributes)
                }

            } catch (e: Exception) {
                emptyList()
            }
        }

        private fun parseTxt(source: List<String>): List<Proxy> {
            val list = ArrayList<Proxy>()
            source.filter { StringUtils.hasText(it) }.forEach {
                val p = if (it.startsWith("ss://")) {
                    parseTxtSs(it)
                } else {
                    null
                }
                if (p != null) {
                    list.add(p)
                }
            }

            return list
        }

        private fun parseTxtSs(source: String): Proxy {
            val main = source.split("@")
            val secret = decodeBase64(main[0].substring(5)).split(":")
            val cipher = secret[0]
            val password = secret[1]
            val sub1 = main[1].split(":")
            val server = sub1[0]
            val sub2 = sub1[1].split("#")
            val port = sub2[0].toInt()
            val name = URLDecoder.decode(sub2[1], StandardCharsets.UTF_8)
            val area = Area.find(name)
            return Proxy("ss", name, area, server, port, password, buildMap {
                put("cipher", cipher)
                put("udp", true)
            })
        }

    }

    fun clash(): Map<String, Any> {
        return buildMap {
            put("type", type)
            put("name", name)
            put("server", server)
            put("port", port)
            put("password", password)
            putAll(attributes)
        }
    }


}