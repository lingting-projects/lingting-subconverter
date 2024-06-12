package live.lingting.subconvertter.sub

import live.lingting.framework.util.LocalDateTimeUtils
import live.lingting.subconvertter.Proxy
import live.lingting.subconvertter.Yml
import java.time.Duration
import java.time.LocalDateTime

/**
 * @author lingting 2024-05-25 15:06
 */
@SuppressWarnings("kotlin:S125")
class Clash(proxies: List<Proxy>, time: LocalDateTime?, private val getGistFile: (String) -> String) {
    private val yml = LinkedHashMap<String, Any>()

    private val cnNameservers = listOf(
        // 阿里云公共DNS
        "https://dns.alidns.com/dns-query",
        // 腾讯DNSPod
        "https://doh.pub/dns-query",
        // 360安全DNS
        "https://doh.360.cn/dns-query",
    )
    private val otherNameservers = listOf(
        // Cloudflare(主)
        "https://1.1.1.1/dns-query",
        // Cloudflare(备)
        "https://1.0.0.1/dns-query",
        // Google
        "https://8.8.8.8/dns-query",
        // OpenDNS(主)
        "https://208.67.222.222/dns-query",
        // OpenDNS(备)
        "https://208.67.220.220/dns-query",
        // Mullvad(主)
        "https://194.242.2.2/dns-query",
        // Mullvad(备)
        "https://194.242.2.3/dns-query",
    )

    init {
        yml["port"] = 7890
        yml["socks-port"] = 7891
        yml["allow-lan"] = true
        yml["bind-address"] = "*"
        yml["mode"] = "rule"
        yml["log-level"] = "info"
        yml["external-controller"] = ":9090"
        // 统一测量延迟
        yml["unified-delay"] = true
        // 支持tcp并发
        yml["tcp-concurrent"] = true
        yml["profile"] = LinkedHashMap<String, Any>().apply {
            // 缓存之前选择的节点
            put("store-selected", true)
            // 存储假IP
            put("store-fake-ip", true)
        }
        // geo配置
        yml["geodata-mode"] = true
        yml["geox-url"] = LinkedHashMap<String, Any>().apply {
            put("geoip", "https://fastgh.lainbo.com/https://github.com/MetaCubeX/meta-rules-dat/releases/download/latest/geoip-lite.dat")
            put("geosite", "https://fastgh.lainbo.com/https://github.com/MetaCubeX/meta-rules-dat/releases/download/latest/geosite.dat")
            put("mmdb", "https://fastgh.lainbo.com/https://github.com/MetaCubeX/meta-rules-dat/releases/download/latest/country-lite.mmdb")
        }
        yml["dns"] = LinkedHashMap<String, Any>().apply {
            put("enable", true)
            put("listen", "0.0.0.0:1053")
            put("ipv6", true)
            put("cache-algorithm", "arc")

            put("enhanced-mode", "fake-ip")
            put("fake-ip-range", "198.18.0.1/16")
            put("fake-ip-filter", ArrayList<String>().apply {
                // 本地主机/设备
                add("+.lan")
                add("+.local")
                // Windows网络出现小地球图标
                add("+.msftconnecttest.com")
                add("+.msftncsi.com")
                // QQ快速登录检测失败
                add("localhost.ptlogin2.qq.com")
                add("localhost.sec.qq.com")
                // 微信快速登录检测失败
                add("localhost.work.weixin.qq.com")
            })

            put("default-nameserver", listOf("https://223.5.5.5/dns-query", "114.114.114.114", "https://1.1.1.1/dns-query"))
            put("nameserver", listOf<String>() + cnNameservers + otherNameservers)
            put("proxy-server-nameserver", otherNameservers)
            put("nameserver-policy", LinkedHashMap<String, Any>().apply {
                put("geosite:private,cn,geolocation-cn", cnNameservers)
                put("geosite:google,youtube,telegram,gfw,geolocation-!cn", otherNameservers)
            })
        }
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

        // 如果指定了时间
        time?.let {
            val timeProxies = LinkedHashMap<String, Any>(ymlProxies[0])
            timeProxies["name"] = "更新时间: ${LocalDateTimeUtils.format(it)}"
            ymlProxies.add(0, timeProxies)
        }

        // 自动选择
        val autoName = "自动选择"
        val auto = buildGroup(autoName).apply {
            put("proxies", ArrayList<String>().apply {
                areaGroups.forEach { add(it.value["name"] as String) }
            })
        }

        // 节点选择
        val selectName = "节点选择"
        val select = buildGroup(selectName).apply {
            put("type", "select")
            put("proxies", ArrayList<String>().apply {
                add("DIRECT")
                add(autoName)
                areaGroups.forEach { add(it.value["name"] as String) }
                ymlProxies.forEach { add(it["name"] as String) }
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
            put("reject.ip", buildRule("reject.ip"))
            put("direct", buildRule("direct"))
            put("direct.ip", buildRule("direct.ip"))
            put("proxy", buildRule("proxy"))
            put("proxy.ip", buildRule("proxy.ip"))
        }

        yml["rules"] = ArrayList<String>().apply {
            add("rule-set, reject , REJECT")
            add("rule-set, direct , DIRECT")
            add("rule-set, proxy , $selectName")
            add("rule-set, reject.ip , REJECT")
            add("rule-set, direct.ip , DIRECT")
            add("GEOIP, CN, DIRECT")
            add("rule-set, proxy.ip , $selectName")
            // 未匹配到规则的走直连
            add("MATCH, $defaultName")
        }
    }

    private fun buildRule(name: String): LinkedHashMap<String, Any> {
        return LinkedHashMap<String, Any>().apply {
            put("type", "http")
            put("url", getGistFile("rules.$name.classical"))
            put("format", "yaml")
            put("path", "./rules/$name.classical.yml")
            put("behavior", "classical")
            // 更新间隔
            put("interval", Duration.ofHours(24).toSeconds())
        }
    }

    private fun buildGroup(name: String): LinkedHashMap<String, Any> {
        return LinkedHashMap<String, Any>().apply {
            put("name", name)
            put("type", "url-test")
            // 单次请求 2.3kb + 1.32kb
            // put("url", "https://cp.cloudflare.com/generate_204")
            // 单次请求  127b + 0b
            put("url", "http://www.gstatic.com/generate_204")
            // 延迟测试间隔 - 不能太短. 可以根据节点数量计算一下单纯测试节点的流量消耗
            put("interval", Duration.ofMinutes(10).toSeconds())
            // 测试后延迟时间差(毫秒)大于此值才会切换节点
            put("tolerance", 150)
        }
    }

    fun toYml(): String {
        return Yml.dump(yml)
    }

}