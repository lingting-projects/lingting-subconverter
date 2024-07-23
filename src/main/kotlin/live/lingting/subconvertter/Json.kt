package live.lingting.subconvertter

import com.fasterxml.jackson.databind.SerializationFeature
import live.lingting.framework.jackson.JacksonUtils

/**
 * @author lingting 2024-07-23 15:22
 */
object Json {
    private val mapper = JacksonUtils.getMapper().copy()

    init {
        // 美化json
        mapper.enable(SerializationFeature.INDENT_OUTPUT)
    }

    fun json(obj: Any): String {
        return mapper.writeValueAsString(obj)
    }
}