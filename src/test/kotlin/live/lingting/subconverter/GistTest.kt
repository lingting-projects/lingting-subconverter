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

    private lateinit var rulesId: String
    private lateinit var sourceId: String

    private lateinit var gist: Gist

    @BeforeEach
    fun before() {
        val token = System.getenv("GIST_TOKEN")
        rulesId = System.getenv("GIST_RULES_ID")
        assertNotNull(rulesId)
        sourceId = System.getenv("GIST_SOURCE_ID")
        assertNotNull(sourceId)
        gist = Gist(token)
    }

    @Test
    fun upsert() {

        val async = Async()

        listOf("reject", "direct", "proxy").forEach {
            async.execute {

                val rulesPrefix = "rules.$it"
                val rules = Rules.ofResource("$rulesPrefix.classical")

                val ruleMap = HashMap<String, String>()
                ruleMap["$rulesPrefix.clash"] = Yml.dump(rules.clashClassical())
                ruleMap["$rulesPrefix.ip.clash"] = Yml.dump(rules.clashClassicalIp())
                ruleMap["$rulesPrefix.sing"] = JacksonUtils.toJson(rules.sing())
                ruleMap["$rulesPrefix.np.sing"] = JacksonUtils.toJson(rules.singNp())
                ruleMap["$rulesPrefix.ip.sing"] = JacksonUtils.toJson(rules.singIp())
                gist.upsertGist(ruleMap, rulesId)

                val sourceMap = HashMap<String, String>()
                sourceMap[it] = rules.source
                gist.upsertGist(sourceMap, sourceId)
            }
        }

        async.await()
    }


}