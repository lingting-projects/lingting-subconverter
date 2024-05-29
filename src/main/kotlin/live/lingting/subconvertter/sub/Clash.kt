package live.lingting.subconvertter.sub

import live.lingting.subconvertter.Proxy
import live.lingting.subconvertter.Yml
import java.time.Duration

/**
 * @author lingting 2024-05-25 15:06
 */
class Clash(proxies: List<Proxy>, private val getGistFile: (String) -> String) {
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

        yml["rule-providers"] = LinkedHashMap<String, Any>().apply {
            put("reject", buildRule("reject"))
            put("direct", buildRule("direct"))
            put("proxy", buildRule("proxy"))
        }

        yml["rules"] = ArrayList<String>().apply {
            add("rule-set, reject , REJECT")
            add("rule-set, direct , DIRECT")
            add("rule-set, proxy , $autoName")
            // 未匹配到规则的走直连
            add("MATCH, $defaultName")
        }
    }

    private fun buildRule(name: String): LinkedHashMap<String, Any> {
        return LinkedHashMap<String, Any>().apply {
            put("type", "http")
            put("url", getGistFile("rules.$name.classical"))
            put("format", "text")
            put("path", "./rules/$name.classical.txt")
            put("behavior", "classical")
            // 更新间隔
            put("interval", Duration.ofDays(1).toSeconds())
        }
    }

    private fun buildGroup(name: String): LinkedHashMap<String, Any> {
        return LinkedHashMap<String, Any>().apply {
            put("name", name)
            put("type", "url-test")
            put("url", "https://cp.cloudflare.com/generate_204")
            // 延迟测试间隔
            put("interval", Duration.ofMinutes(10).toSeconds())
            // 测试后延迟差大于此值才会切换节点
            put("tolerance", 50)
        }
    }

    fun toYml(): String {
        return Yml.dump(yml)
    }

}