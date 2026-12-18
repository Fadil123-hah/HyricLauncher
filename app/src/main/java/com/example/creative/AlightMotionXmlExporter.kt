package com.example.creative

import com.example.domain.model.BeatProject

object AlightMotionXmlExporter {

    fun toAlightMotionXml(project: BeatProject): String {
        val title = xmlEscape(project.trackTitle.ifBlank { "Hyrify Beat Project" })
        val durationMs = (project.cropEndMs - project.cropStartMs).coerceAtLeast(1000L)
        val sb = StringBuilder()
        sb.appendLine("""<?xml version="1.0" encoding="utf-8"?>""")
        sb.appendLine(
            """<scene title="$title" width="1080" height="1920" fps="60" totalTime="$durationMs" bgcolor="#ff101b1c" amVersion="5.0" exportSource="Hyrify">"""
        )
        sb.appendLine("""  <markers bpm="${project.estimatedBpm}">""")
        project.markers.sortedBy { it.timestampMs }.forEachIndexed { idx, marker ->
            val relativeTime = (marker.timestampMs - project.cropStartMs).coerceAtLeast(0L)
            val label = xmlEscape(marker.label.ifBlank { "Beat ${idx + 1}" })
            val color = if (marker.isManual) "#ff8de3da" else "#ff20b8b0"
            sb.appendLine(
                """    <bookmark t="$relativeTime" absoluteMs="${marker.timestampMs}" label="$label" strength="${String.format(java.util.Locale.US, "%.2f", marker.strength)}" color="$color" />"""
            )
        }
        sb.appendLine("""  </markers>""")
        sb.appendLine(
            """  <shape id="1001" label="Hyrify Beat Guide" startTime="0" endTime="$durationMs" s=".rect" fillType="color" fillColor="#ff20b8b0" />"""
        )
        sb.appendLine("""</scene>""")
        return sb.toString()
    }

    fun toCsv(project: BeatProject): String {
        val sb = StringBuilder()
        sb.appendLine("index,timestamp_ms,relative_ms,label,strength,manual")
        project.markers.sortedBy { it.timestampMs }.forEachIndexed { idx, m ->
            val rel = (m.timestampMs - project.cropStartMs).coerceAtLeast(0L)
            sb.appendLine("${idx + 1},${m.timestampMs},$rel,\"${m.label.replace("\"", "\"\"")}\",${String.format(java.util.Locale.US, "%.2f", m.strength)},${m.isManual}")
        }
        return sb.toString()
    }

    fun toJson(project: BeatProject): String {
        val sb = StringBuilder()
        sb.appendLine("{")
        sb.appendLine("""  "title": "${jsonEscape(project.trackTitle.ifBlank { "Hyrify Beat Project" })}", """)
        sb.appendLine("""  "bpm": ${project.estimatedBpm},""")
        sb.appendLine("""  "cropStartMs": ${project.cropStartMs},""")
        sb.appendLine("""  "cropEndMs": ${project.cropEndMs},""")
        sb.appendLine("""  "markers": [""")
        val sorted = project.markers.sortedBy { it.timestampMs }
        sorted.forEachIndexed { idx, m ->
            val comma = if (idx < sorted.lastIndex) "," else ""
            sb.appendLine("""    {"id": "${jsonEscape(m.id)}", "timestampMs": ${m.timestampMs}, "label": "${jsonEscape(m.label)}", "strength": ${String.format(java.util.Locale.US, "%.2f", m.strength)}, "manual": ${m.isManual}}$comma""")
        }
        sb.appendLine("""  ]""")
        sb.appendLine("}")
        return sb.toString()
    }

    private fun xmlEscape(s: String): String = s
        .replace("&", "&amp;")
        .replace("\"", "&quot;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")

    private fun jsonEscape(s: String): String = s
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
}
