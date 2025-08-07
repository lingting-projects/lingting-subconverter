package live.lingting.subconverter

import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.slf4j.LoggerFactory
import java.time.Duration
import kotlin.random.Random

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

    val random = Random(5)

    fun sleep() {
        val i = random.nextDouble(5.0)
        val millis = (i * 1000).toLong()
        Thread.sleep(millis)
    }

    fun upsert(key: String, value: String): Thread? = Thread.ofVirtual().start {
        try {
            sleep()
            gist.upsert(gistId, key, value)
        } catch (t: Throwable) {
            log.error("[{}] 任务处理异常!", key, t)
        }
    }


    fun upsert(map: Map<String, String>): Thread? = Thread.ofVirtual().start {
        try {
            sleep()
            gist.upsert(gistId, map)
        } catch (t: Throwable) {
            log.error("[{}] 任务处理异常!", map.keys.joinToString(","), t)
        }
    }


    @Test
    fun upsert() {
        val threads = listOf("reject", "direct", "proxy").map {
            buildList {
                val rules = Rules.ofResource("rules.$it.classical")
                add(upsert(buildMap {
                    put("clash.$it", Yml.dump(rules.clashClassical()))
                    put("clash.$it.ip", Yml.dump(rules.clashClassicalIp()))
                }))

                add(upsert(buildMap {
                    if (it == "direct") {
                        put("sing.$it.p", gist.toJson(rules.singProcessor()))
                        put("sing.$it.np", gist.toJson(rules.singNonProcessor()))
                    } else {
                        put("sing.$it", gist.toJson(rules.sing()))
                    }
                    put("sing.$it.ip", gist.toJson(rules.singIp()))
                }))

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