package live.lingting.subconvertter.network

import okhttp3.internal.toImmutableList

/**
 * @author lingting 2024-08-01 17:50
 */
class IpAddress(
    // 原始数据
    val raw: String,
    // 值
    val value: String,
    // 位数
    val digits: Int,
    val isIpv4: Boolean,
    val binary: List<String>
) {

    companion object {

        fun of(raw: String): IpAddress {
            val split = raw.split("/")
            require(!(split.isEmpty() || split.size > 2)) {
                "invalid ip address: $raw"
            }
            val value = split[0]
            val isIpv4 = value.contains(".")
            val digits = split.getOrElse(1) { if (isIpv4) "32" else "128" }.toInt()
            val list = value.split(if (isIpv4) "." else ":")


            val binary = (if (isIpv4) list else {
                // 全内容
                val array = ArrayList<String>(8)
                // 应该有8段, 计算需要补充的 全0段
                val pad = 8 - list.size

                list.forEach {
                    if (it.isEmpty()) {
                        for (i in 0 until pad) {
                            array.add("0000")
                        }
                        return@forEach
                    }
                    array.add(it)
                }
                array
            }).map { toBinary(it, isIpv4) }.toImmutableList()
            return IpAddress(raw, value, digits, isIpv4, binary)
        }

        fun toBinary(value: String, isIpv4: Boolean): String {
            val i = if (isIpv4) {
                value.toInt().and(0xFF)
            } else {
                value.toInt(16)
            }

            return i.toString(2).let {
                if (isIpv4) {
                    it.padStart(8, '0')
                } else {
                    it.padStart(16, '0')
                }
            }
        }

    }

    /**
     * 包含指定的IP(段)
     */
    fun includes(v: String): Boolean {
        try {
            val ip = of(v)

            // 类型不同
            if (isIpv4 != ip.isIpv4) {
                return false
            }
            // 当前位数大于目标位数
            if (digits > ip.digits) {
                return false;
            }

            // 当前位数小于目标位数, 比对当前位数数量
            var index = 0

            for (i in binary.indices) {
                // 够了
                if (index >= digits) {
                    break
                }
                // 当前IP当前段值
                val current = binary[i]
                // 目标IP当前段值
                val target = ip.binary[i]
                if (current != target) {
                    return false
                }
                index += current.length
            }

            return true
        } catch (e: Exception) {
            return false
        }
    }
}