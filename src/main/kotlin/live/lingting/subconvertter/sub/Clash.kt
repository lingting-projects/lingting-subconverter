package live.lingting.subconvertter.sub

import live.lingting.subconvertter.Proxy
import live.lingting.subconvertter.Rules
import live.lingting.subconvertter.Yml
import java.io.File
import java.io.FileWriter
import java.nio.file.Files

/**
 * @author lingting 2024-05-25 15:06
 */
class Clash(proxies: List<Proxy>) {
    private val yml = LinkedHashMap<String, Any>()

    init {
        yml["port"] = 7890
        yml["socks-port"] = 7891
        yml["allow-lan"] = true
        yml["mode"] = "Rule"
        yml["log-level"] = "info"
        yml["external-controller"] = ":9090"
        val ymlProxies = ArrayList<Map<String, Any>>()
        val areaGroups = LinkedHashMap<String, Map<String, Any>>()

        proxies.forEach {
            ymlProxies.add(it.clash())
            // 区域自动选择
            val area = it.area
            if (!area.isEmpty()) {
                val group = areaGroups[area.code] ?: buildGroup("[${area.code}]${area.name}自动").apply {
                    put("proxies", ArrayList<String>())
                    areaGroups[area.code] = this
                }
                val list = group["proxies"] as ArrayList<String>
                list.add(it.name)
            }
        }

        // 自动选择
        val auto = buildGroup("自动选择").apply {
            put("proxies", ArrayList<String>().apply {
                areaGroups.forEach { add(it.value["name"] as String) }
                ymlProxies.forEach { add(it["name"] as String) }
            })
        }
        // 默认选择
        val default = buildGroup("默认选择").apply {
            put("type", "select")
            put("proxies", ArrayList<String>().apply {
                add(auto["name"] as String)
            })
        }

        yml["proxies"] = ymlProxies
        yml["proxy-groups"] = ArrayList<Map<String, Any>>().apply {
            add(auto)
            add(default)
            addAll(areaGroups.values)
        }.onEach {
            val v = (it["proxies"] ?: ArrayList<String>()) as ArrayList<String>
            v.add(0, "DIRECT")
        }

        yml["rules"] = ArrayList<String>().apply {
            addAll(Rules.direct)
            addAll(Rules.reject)
            addAll(Rules.proxy)
        }
    }

    private fun buildGroup(name: String): LinkedHashMap<String, Any> {
        return LinkedHashMap<String, Any>().apply {
            put("name", name)
            put("type", "url-test")
            put("url", "http://cp.cloudflare.com/generate_204")
            put("interval", 300)
            put("tolerance", 50)
        }
    }

    fun write(dir: File, i: Int) {
        val file = File(dir, "${i}_clash")
        Files.deleteIfExists(file.toPath())
        FileWriter(file).use {
            Yml.dump(yml, it)
        }
    }

}