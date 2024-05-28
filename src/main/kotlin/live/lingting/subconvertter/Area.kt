package live.lingting.subconvertter

import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.core.type.TypeReference
import live.lingting.framework.jackson.JacksonUtils
import live.lingting.framework.util.StreamUtils

/**
 * @author lingting 2024-05-25 14:01
 */
class Area(@JsonProperty("code") val code: String, @JsonProperty("name") val name: String) {

    companion object {
        private val empty = Area("", "")
        private val codes = ArrayList<String>()
        private val map = HashMap<String, Area>()

        init {
            val json = Companion::class.java.getResourceAsStream("/area_codes.json").use {
                StreamUtils.toString(it)
            }

            class T : TypeReference<Map<String, Area>>() {}
            JacksonUtils.toObj(json, T()).forEach {
                codes.add(it.key)
                map[it.key] = it.value
            }
        }

        fun find(source: String): Area {
            for (code in codes) {
                val upRegex = """[^a-zA-Z]${code.uppercase()}[^a-zA-Z]""".toRegex()
                val lowerRegex = """[^a-zA-Z]${code.lowercase()}[^a-zA-Z]""".toRegex()

                if (upRegex.containsMatchIn(source) || lowerRegex.containsMatchIn(source)) {
                    return map[code] ?: empty
                }
            }
            return empty
        }
    }

    fun isEmpty() = code.isEmpty()

    fun isCn(): Boolean {
        return code == "CN" || code == "HK" || code == "MO" || code == "TW"
    }
}