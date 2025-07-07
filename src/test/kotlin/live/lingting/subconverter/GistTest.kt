package live.lingting.subconverter

import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.slf4j.LoggerFactory
import java.time.Duration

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

    fun upsert(key: String, value: String): Thread? = Thread.ofVirtual().start {
        try {
            gist.upsert(gistId, key, value)
        } catch (t: Throwable) {
            log.error("[{}] 任务处理异常!", key, t)
        }
    }

    @Test
    fun upsert() {
        val threads = listOf("reject", "direct", "proxy").map {
            val rules = Rules.ofResource("rules.$it.classical")
            buildList {
                add(upsert("clash.$it", Yml.dump(rules.clashClassical())))
                add(upsert("clash.$it.ip", Yml.dump(rules.clashClassicalIp())))

                if (it == "direct") {
                    add(upsert("sing.$it.p", gist.toJson(rules.singProcessor())))
                    add(upsert("sing.$it.np", gist.toJson(rules.singNonProcessor())))
                } else {
                    add(upsert("sing.$it", gist.toJson(rules.sing())))
                }
                add(upsert("sing.$it.ip", gist.toJson(rules.singIp())))

                add(upsert(it, rules.source))
            }
        }.flatten()

        for (t in threads) {
            val join = t?.join(Duration.ofSeconds(15))
            if (t != null && join != true) {
                log.error("存在任务未完成被中止!")
                t.interrupt()
            }
        }
    }


}