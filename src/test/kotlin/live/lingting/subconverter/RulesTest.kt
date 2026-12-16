package live.lingting.subconverter

import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.slf4j.LoggerFactory
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import kotlin.random.Random

/**
 * @author lingting 2024-05-24 18:08
 */
class RulesTest {

    private val log = LoggerFactory.getLogger(javaClass)

    private val root: Path = Path.of("").toAbsolutePath()

    private val generated: Path = root.resolve("generated")

    private val random = Random(5)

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
    fun sync() {
        val files = LinkedHashMap<String, String>()
        val tasks = mutableListOf<Map<String, String>>()

        for (type in listOf("reject", "direct", "proxy")) {
            val rules = Rules.ofResource("rules.$type.classical")

            val clash = buildMap {
                put("clash.$type", Yml.dump(rules.clashClassical()))
                put("clash.$type.ip", Yml.dump(rules.clashClassicalIp()))
            }
            val sing = buildMap {
                if (type == "direct") {
                    put("sing.$type.p", gist.toJson(rules.singProcessor()))
                    put("sing.$type.np", gist.toJson(rules.singNonProcessor()))
                } else {
                    put("sing.$type", gist.toJson(rules.sing()))
                }
                put("sing.$type.ip", gist.toJson(rules.singIp()))
            }
            val source = mapOf(type to rules.source)

            tasks.add(clash)
            tasks.add(sing)
            tasks.add(source)
            files.putAll(clash)
            files.putAll(sing)
            files.putAll(source)
        }

        stepOne(files)
        stepTwo(tasks)
    }

    /**
     * 写入 generated 目录并提交推送
     */
    private fun stepOne(files: Map<String, String>) {
        log.info("第一步: 写入 generated 目录并提交推送")
        Files.createDirectories(generated)

        val existing = Files.list(generated).use { stream ->
            stream.filter { Files.isRegularFile(it) }
                .map { it.fileName.toString() }
                .toList()
        }
        for (name in existing) {
            if (!files.containsKey(name)) {
                Files.writeString(generated.resolve(name), "", StandardCharsets.UTF_8)
            }
        }
        for ((name, content) in files) {
            Files.writeString(generated.resolve(name), content, StandardCharsets.UTF_8)
        }

        runGit("add", "generated")
        val diff = runProcess("git", "diff", "--cached", "--quiet")
        if (diff == 0) {
            log.info("generated 无变更, 跳过提交与推送")
            return
        }
        if (diff != 1) {
            throw IllegalStateException("git diff 执行失败, exit=$diff")
        }
        runGit(
            "-c", "user.name=lingting",
            "-c", "user.email=sunlisten.gzm@foxmail.com",
            "commit", "-m", "chore: 更新生成规则"
        )
        runGit("push")
    }

    /**
     * 上传 gist
     */
    private fun stepTwo(tasks: List<Map<String, String>>) {
        log.info("第二步: 上传 gist")
        for (task in tasks) {
            try {
                sleep()
                gist.upsert(gistId, task)
            } catch (t: Throwable) {
                log.error("[{}] 任务处理异常!", task.keys.joinToString(","), t)
            }
        }
    }

    private fun sleep() {
        val millis = random.nextLong(10_000L, 15_001L)
        Thread.sleep(millis)
    }

    private fun runProcess(vararg command: String): Int {
        val process = ProcessBuilder(*command)
            .directory(root.toFile())
            .redirectErrorStream(true)
            .start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        val code = process.waitFor()
        if (output.isNotBlank()) {
            log.info("{}: {}", command.joinToString(" "), output.trim())
        }
        return code
    }

    private fun runGit(vararg args: String) {
        val code = runProcess("git", *args)
        if (code != 0) {
            throw IllegalStateException("git ${args.joinToString(" ")} 执行失败, exit=$code")
        }
    }

}
