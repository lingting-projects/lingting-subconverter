package live.lingting.subconverter

import live.lingting.framework.jackson.JacksonUtils
import live.lingting.framework.thread.Async
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.slf4j.LoggerFactory

/**
 * @author lingting 2024-05-24 18:08
 */
class GistTest {

    private val log = LoggerFactory.getLogger(javaClass)

    private lateinit var gistId: String

    private lateinit var gist: Gist

    @BeforeEach
    fun before() {
        val token = System.getenv("GIST_TOKEN")
        gistId = System.getenv("GIST_SOURCE_ID")
        assertNotNull(gistId)
        gist = Gist(token)
    }

    @Test
    fun upsert() {
        val async = Async()

        listOf("reject", "direct", "proxy").forEach {
            async.execute {
                val rules = Rules.ofResource("$it.classical")

                val map = HashMap<String, String>()
                map["clash.$it"] = Yml.dump(rules.clashClassical())
                map["clash.$it.ip"] = Yml.dump(rules.clashClassicalIp())

                if (it == "direct") {
                    map["sing.$it.p"] = JacksonUtils.toJson(rules.singProcessor())
                    map["sing.$it.np"] = JacksonUtils.toJson(rules.singNonProcessor())
                } else {
                    map["sing.$it"] = JacksonUtils.toJson(rules.sing())
                }
                map["sing.$it.ip"] = JacksonUtils.toJson(rules.singIp())

                map[it] = rules.source
                gist.upsertGist(map, gistId)
            }
        }

        async.await()
    }


}