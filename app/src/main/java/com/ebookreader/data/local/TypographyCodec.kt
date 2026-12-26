package com.ebookreader.data.local

import com.ebookreader.domain.model.ReaderFont
import com.ebookreader.domain.model.ReaderTypography
import org.json.JSONObject

/** JSON versionado para guardar los ajustes de lectura (globales en DataStore, por libro en Room). */
object TypographyCodec {
    private const val VERSION = 1

    fun encode(t: ReaderTypography): String = JSONObject()
        .put("v", VERSION)
        .put("fontScale", t.fontScale)
        .put("font", t.font.name)
        .put("lineHeight", t.lineHeight)
        .put("pageMargins", t.pageMargins)
        .put("paragraphSpacing", t.paragraphSpacing)
        .put("justify", t.justify)
        .put("scroll", t.scroll)
        .put("useBookStyles", t.useBookStyles)
        .toString()

    fun decode(json: String?): ReaderTypography? {
        if (json.isNullOrBlank()) return null
        return runCatching {
            val o = JSONObject(json)
            val d = ReaderTypography()
            ReaderTypography(
                fontScale = o.optDouble("fontScale", d.fontScale).coerceIn(0.5, 3.0),
                font = ReaderFont.entries.firstOrNull { it.name == o.optString("font") } ?: d.font,
                lineHeight = o.optDouble("lineHeight", d.lineHeight).coerceIn(1.0, 2.5),
                pageMargins = o.optDouble("pageMargins", d.pageMargins).coerceIn(0.0, 4.0),
                paragraphSpacing = o.optDouble("paragraphSpacing", d.paragraphSpacing).coerceIn(0.0, 3.0),
                justify = o.optBoolean("justify", d.justify),
                scroll = o.optBoolean("scroll", d.scroll),
                useBookStyles = o.optBoolean("useBookStyles", d.useBookStyles),
            )
        }.getOrNull()
    }
}
