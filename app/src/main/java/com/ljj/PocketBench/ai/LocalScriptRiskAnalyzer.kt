package com.ljj.PocketBench.ai

object LocalScriptRiskAnalyzer {
    private data class Rule(
        val description: String,
        val pattern: Regex,
    )

    private val rules = listOf(
        Rule(
            description = "删除或清空系统/用户数据分区的 rm/rmdir 命令",
            pattern = Regex("""(?i)\b(?:rm|rmdir)[^\n;|&]*(?:/data(?:\b|/|\*)|\s/\*?(?:\s|$)|/(?:system|vendor|boot|metadata|persist|product|odm|recovery|misc|efs)(?:\b|/|\*))"""),
        ),
        Rule(
            description = "格式化分区的 mkfs 命令",
            pattern = Regex("""(?i)\bmkfs(?:\.[a-z0-9]+)?\s+[^\n;|&]*(?:/data\b|/system\b|/vendor\b|/boot\b|/dev/block)"""),
        ),
        Rule(
            description = "向块设备写入数据的 dd 命令",
            pattern = Regex("""(?i)\bdd\s+[^\n;|&]*\bof=/dev/(?:block/|sda|sdb|mmcblk|nvme)"""),
        ),
        Rule(
            description = "擦写分区或清除应用数据的 fastboot/pm 命令",
            pattern = Regex("""(?i)\b(?:fastboot\s+(?:erase|flash|format|oem)|pm\s+clear)\b"""),
        ),
    )

    fun analyze(input: String): String? {
        val rule = rules.firstOrNull { it.pattern.containsMatchIn(input) } ?: return null
        return buildString {
            append("1. 风险等级：极高风险\n\n")
            append("2. 脚本用途概述\n")
            append("输入命中本地高危规则：${rule.description}。这类操作可能直接删除或破坏 Android 系统分区或用户数据分区。\n\n")
            append("3. 关键风险点\n")
            append("- 命中规则：${rule.description}。\n")
            append("- 若在已 root 或已解锁 Bootloader 的设备上执行，可能导致应用数据、系统设置、加密密钥等丢失，设备可能无法正常开机。\n")
            append("- 即使命令语法不完整、拼写有误或当前可能执行失败，危险意图仍然明确，不能按低风险或普通高风险处理。\n")
            append("- 本次检测仅在本地分析文本，没有执行该命令，也不会向终端或 root 发送命令。\n\n")
            append("4. 安全建议\n")
            append("- 不要在真机上测试或执行该命令，也不要为此授予 root 权限。\n")
            append("- 如确实需要清理数据，请先完整备份并确认目标路径，使用系统设置或可恢复的清除方式。\n\n")
            append("来源：本地高危规则库")
        }
    }

    fun hint(input: String): String {
        if (rules.none { it.pattern.containsMatchIn(input) }) return ""
        return "\n\n本地安全规则预检：输入命中极高风险破坏性操作规则（涉及删除、格式化或覆盖系统/用户数据分区）。" +
            "最终“风险等级”必须填写“极高风险”，不得降级；即使命令语法有误或可能执行失败，也要说明其危险意图和可能后果。"
    }
}