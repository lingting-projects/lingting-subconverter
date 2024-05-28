package live.lingting.subconvertter.sub

import live.lingting.subconvertter.Proxy
import live.lingting.subconvertter.Rules
import live.lingting.subconvertter.Yml

/**
 * @author lingting 2024-05-25 15:06
 */
class Clash(proxies: List<Proxy>) {
    private val yml = LinkedHashMap<String, Any>()

    init {
        yml["port"] = 7890
        yml["socks-port"] = 7891
        yml["allow-lan"] = true
        yml["bind-address"] = "*"
        yml["mode"] = "rule"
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

        // 节点选择
        val selectName = "节点选择"
        val select = buildGroup(selectName).apply {
            put("type", "select")
            put("proxies", ArrayList<String>().apply {
                add("DIRECT")
                ymlProxies.forEach { add(it["name"] as String) }
                add("REJECT")
            })
        }

        // 自动选择
        val autoName = "自动选择"
        val auto = buildGroup(autoName).apply {
            put("proxies", ArrayList<String>().apply {
                add("DIRECT")
                add(selectName)
                areaGroups.forEach { add(it.value["name"] as String) }
                add("REJECT")
            })
        }
        // 默认选择
        val defaultName = "默认选择"
        val default = buildGroup(defaultName).apply {
            put("type", "select")
            put("proxies", ArrayList<String>().apply {
                add("DIRECT")
                add(autoName)
                add("REJECT")
            })
        }

        yml["proxies"] = ymlProxies
        yml["proxy-groups"] = ArrayList<Map<String, Any>>().apply {
            add(select)
            add(auto)
            add(default)
            addAll(areaGroups.values)
        }
        yml["rules"] = ArrayList<String>().apply {
            addAll(Rules.getDirect("DIRECT"))
            addAll(Rules.getReject("REJECT"))
            addAll(Rules.getProxy(autoName))
            // 未匹配到规则的走直连
            add("MATCH, $defaultName")
        }
    }

    private fun buildGroup(name: String): LinkedHashMap<String, Any> {
        return LinkedHashMap<String, Any>().apply {
            put("name", name)
            put("type", "url-test")
            put("url", "https://cp.cloudflare.com/generate_204")
            put("interval", 300)
            put("tolerance", 50)
        }
    }

    fun toYml(): String {
        return Yml.dump(yml)
    }

}