package live.lingting.subconvertter.sub

import live.lingting.framework.util.StringUtils
import live.lingting.subconvertter.Resources

/**
 * @author lingting 2024-05-29 22:18
 */
@SuppressWarnings("kotlin:S6511")
class ClashRules(rules: List<String>) {
    val types: Set<String>
    val process: Set<String>
    val domain: Set<String>
    val other: Set<String>
    val ip: Set<String>

    companion object {
        fun ofResource(resource: String): ClashRules {
            return ClashRules(Resources.string(resource).lines())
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


        this.types = types.toSet()
        this.process = process.toSet()
        this.domain = domain.toSet()
        this.other = other.toSet()
        this.ip = ip.toSet()
    }
}