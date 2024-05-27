package live.lingting.subconvertter

import org.yaml.snakeyaml.DumperOptions
import org.yaml.snakeyaml.Yaml
import java.io.Writer

/**
 * @author lingting 2024-05-26 00:30
 */
object Yml {
    private fun yaml() = Yaml(DumperOptions().apply {
        isAllowUnicode = true
        defaultFlowStyle = DumperOptions.FlowStyle.BLOCK
        // 控制缩进空格数量
        indent = 2
        // 子级缩进配置
        indicatorIndent = 2
        indentWithIndicator = true
    })


    fun dump(obj: Any): String {
        return yaml().dump(obj)
    }

    fun dump(obj: Any, writer: Writer) {
        yaml().dump(obj, writer)
    }

    fun <T> load(source: String): T? {
        return yaml().load(source)
    }
}