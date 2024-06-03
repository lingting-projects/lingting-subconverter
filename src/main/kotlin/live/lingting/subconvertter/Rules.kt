package live.lingting.subconvertter

import live.lingting.framework.util.StringUtils

/**
 * @author lingting 2024-05-29 22:18
 */
@SuppressWarnings("kotlin:S6511")
class Rules(rules: List<String>) {
    private val types: Array<String>
    private val process: Array<String>
    private val domain: Array<String>
    private val other: Array<String>
    private val ip: Array<String>

    companion object {
        fun ofResource(resource: String): Rules {
            return Rules(Resources.string(resource).lines())
        }
    }

    init {
        val types = HashSet<String>()
        val process = HashSet<String>()
        val domain = HashSet<String>()
        val other = HashSet<String>()
        val ip = HashSet<String>()


        rules.forEach {
            if (!StringUtils.hasText(it)) {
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


        this.types = types.toArray(arrayOf())
        this.process = process.toArray(arrayOf())
        this.domain = domain.toArray(arrayOf())
        this.other = other.toArray(arrayOf())
        this.ip = ip.toArray(arrayOf())
    }

    fun nonIp(): Array<String> {
        return ArrayList<String>().apply {
            addAll(process)
            addAll(domain)
            addAll(other)
        }.toArray(arrayOf())
    }

    fun ip(): Array<String> {
        return ArrayList<String>().apply {
            addAll(ip)
        }.toArray(arrayOf())
    }

}