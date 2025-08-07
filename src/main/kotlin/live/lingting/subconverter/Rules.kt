package live.lingting.subconverter

import org.slf4j.LoggerFactory
import java.util.function.BiConsumer

/**
 * @author lingting 2024-05-29 22:18
 */
@SuppressWarnings("kotlin:S6511")
class Rules(
    val source: String,
    rules: List<String> = source.lines()
) {
    private val log = LoggerFactory.getLogger(javaClass)

    private val types: Array<String>
    private val process: Array<String>
    private val domain: Array<String>
    private val other: Array<String>
    private val ip: Array<String>
    private val nonIp: Array<String>

    companion object {

        fun ofResource(resource: String): Rules {
            val path = if (resource.startsWith("/")) resource else "/$resource"
            val string = Rules::class.java.getResource(path)?.readText() ?: ""
            val source = string.lines().toSet().sorted().joinToString("\n")
            return Rules(source)
        }

    }

    init {
        val types = HashSet<String>()
        val process = HashSet<String>()
        val domain = HashSet<String>()
        val other = HashSet<String>()
        val ip = HashSet<String>()

        rules.forEach {
            if (it.isBlank()) {
                return@forEach
            }
            val type = it.split(",")[0]
            types.add(type)
            if (type.startsWith("IP")) {
                ip.add(it)
            } else if (type.startsWith("PROCESS")) {
                process.add(it)
            } else if (type.startsWith("DOMAIN")) {
                domain.add(it)
            } else {
                other.add(it)
            }
        }

        this.types = types.sorted().toTypedArray()
        this.process = process.sorted().toTypedArray()
        this.domain = domain.sorted().toTypedArray()
        this.other = other.sorted().toTypedArray()
        this.ip = ip.sorted().toTypedArray()

        nonIp = ArrayList<String>().apply {
            addAll(process)
            addAll(domain)
            addAll(other)
        }.sorted().toTypedArray()
    }

    fun clashClassical(): Map<String, Array<String>> {
        return buildMap { put("payload", nonIp.clone()) }
    }

    fun clashClassicalIp(): Map<String, Array<String>> {
        return buildMap {
            put("payload", ip.clone())
        }
    }

    private fun json(values: Array<String>): List<Map<String, Any>> {
        val rules = HashMap<String, HashSet<Any>>()

        val add = BiConsumer<String, Any> { t, u ->
            val absent = rules.computeIfAbsent(t) { HashSet() }
            if (!absent.contains(u)) {
                absent.add(u)
            }
        }

        values.forEach {
            val split = it.split(",")
            val rawType = split[0]
            val rawValue = split[1]

            if (rawType.isEmpty() || rawValue.isEmpty()) {
                log.warn("$rawType, $rawValue")
                return@forEach
            }
            val value = rawValue.trim()
            if (rawType == "DST-PORT") {
                add.accept("port", value.toInt())
                return@forEach
            } else if (rawType.startsWith("IP-CIDR")) {
                add.accept("ip_cidr", value)
                return@forEach
            }
            val type = rawType.trim().lowercase().replace("-", "_")
            add.accept(type, value)
        }

        return rules.entries.map {
            buildMap {
                put(it.key, it.value)
            }
        }
    }

    fun sing(): Map<String, Any> {
        return buildMap {
            put("version", 2)
            put("rules", json(nonIp))
        }
    }

    fun singProcessor(): Map<String, Any> {
        return buildMap {
            put("version", 2)
            put("rules", json(process))
        }
    }

    fun singNonProcessor(): Map<String, Any> {
        return buildMap {
            put("version", 2)
            put("rules", json(domain + other))
        }
    }

    fun singIp(): Map<String, Any> {
        return buildMap {
            put("version", 2)
            put("rules", json(ip))
        }
    }

}