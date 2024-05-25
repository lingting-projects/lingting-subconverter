package live.lingting.subconvertter

import live.lingting.framework.util.StreamUtils

/**
 * @author lingting 2024-05-25 15:52
 */
object Rules {
    val direct: List<String>
    val reject: List<String>
    val proxy: List<String>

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
}
