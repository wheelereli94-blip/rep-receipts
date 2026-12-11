package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.RepAlignmentResult
import com.example.data.model.ResolvedLocation
import com.example.data.model.SpotlightMismatch
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

object ScorecardGenerator {

    private const val SIZE = 1080

    // Editorial Civic Ledger palette (matches Color.kt)
    private const val BG_CHARCOAL = 0xFF111214.toInt()
    private const val SURFACE_CARD = 0xFF191B1F.toInt()
    private const val SURFACE_INSET = 0xFF22252A.toInt()
    private const val RULE_SUBTLE = 0xFF262930.toInt()
    private const val RULE_CRISP = 0xFF383C44.toInt()
    private const val INK_PRIMARY = 0xFFF3EFE6.toInt()
    private const val INK_SECONDARY = 0xFFB5B0A6.toInt()
    private const val INK_TERTIARY = 0xFF938F86.toInt()
    private const val ACCENT_VERMILION = 0xFFE35A2B.toInt()
    private const val ACCENT_VERMILION_BG = 0x24E35A2B
    private const val ACCENT_EMERALD = 0xFF38B274.toInt()
    private const val ACCENT_EMERALD_BG = 0x2038B274
    private const val ACCENT_CRIMSON = 0xFFDF5454.toInt()
    private const val ACCENT_CRIMSON_BG = 0x20DF5454

    /**
     * Computes a single headline match percentage across the user's scored delegation.
     */
    fun computeOverallMatchPercent(results: List<RepAlignmentResult>): Int? {
        val scored = results.mapNotNull { it.alignmentPercent }
        if (scored.isEmpty()) return null
        return scored.average().roundToInt()
    }

    /**
     * Renders a crisp 1080x1080 square social scorecard in the Editorial Civic Ledger theme.
     * Strictly nonpartisan: displays zero party labels anywhere on the image.
     */
    fun render1080x1080Bitmap(
        context: Context,
        location: ResolvedLocation,
        results: List<RepAlignmentResult>,
        spotlight: SpotlightMismatch?,
        votedCount: Int
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val displayFont = runCatching { ResourcesCompat.getFont(context, R.font.newsreader) }.getOrNull()
            ?: Typeface.SERIF
        val bodyFont = runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) }.getOrNull()
            ?: Typeface.SANS_SERIF
        val monoFont = runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull()
            ?: Typeface.MONOSPACE

        // 1. Warm deep charcoal background + editorial border frame
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BG_CHARCOAL }
        canvas.drawRect(0f, 0f, SIZE.toFloat(), SIZE.toFloat(), bgPaint)

        // Vermilion top editorial stripe
        val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ACCENT_VERMILION }
        canvas.drawRect(0f, 0f, SIZE.toFloat(), 12f, stripePaint)

        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = RULE_CRISP
            strokeWidth = 2.5f
        }
        canvas.drawRoundRect(RectF(36f, 40f, SIZE - 36f, SIZE - 36f), 20f, 20f, framePaint)

        // 2. Editorial Masthead: App name + "Vote blind. Check the receipts." + District tag
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_PRIMARY
            typeface = Typeface.create(displayFont, Typeface.BOLD)
            textSize = 54f
        }
        canvas.drawText("RepReceipts", 76f, 118f, brandPaint)

        val taglinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_SECONDARY
            typeface = Typeface.create(bodyFont, Typeface.NORMAL)
            textSize = 24f
        }
        canvas.drawText("Vote blind. Check the receipts.", 76f, 154f, taglinePaint)

        // District pill (top right)
        val districtText = location.districtTag
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ACCENT_VERMILION
            typeface = Typeface.create(monoFont, Typeface.BOLD)
            textSize = 24f
        }
        val pillWidth = pillTextPaint.measureText(districtText) + 44f
        val pillRect = RectF(SIZE - 76f - pillWidth, 74f, SIZE - 76f, 124f)
        val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ACCENT_VERMILION_BG }
        val pillStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = ACCENT_VERMILION
            strokeWidth = 2f
        }
        canvas.drawRoundRect(pillRect, 10f, 10f, pillBgPaint)
        canvas.drawRoundRect(pillRect, 10f, 10f, pillStrokePaint)
        canvas.drawText(districtText, pillRect.left + 22f, pillRect.top + 34f, pillTextPaint)

        val stateMetaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_TERTIARY
            typeface = monoFont
            textSize = 19f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(
            "${location.stateName.uppercase()} · $votedCount BILLS",
            SIZE - 76f,
            154f,
            stateMetaPaint
        )

        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = RULE_SUBTLE
            strokeWidth = 2f
        }
        canvas.drawLine(76f, 182f, SIZE - 76f, 182f, rulePaint)

        // 3. BIG HERO MATCH PERCENTAGE BLOCK
        val overallPct = computeOverallMatchPercent(results)
        val heroColor = when {
            overallPct == null -> INK_TERTIARY
            overallPct >= 70 -> ACCENT_EMERALD
            overallPct >= 40 -> ACCENT_VERMILION
            else -> ACCENT_CRIMSON
        }

        val heroCardRect = RectF(76f, 206f, SIZE - 76f, 412f)
        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SURFACE_CARD }
        val cardStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = RULE_SUBTLE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(heroCardRect, 18f, 18f, cardFillPaint)
        canvas.drawRoundRect(heroCardRect, 18f, 18f, cardStrokePaint)

        // Left vermilion/status accent bar inside hero card
        val heroAccentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = heroColor }
        canvas.drawRoundRect(RectF(76f, 206f, 88f, 412f), 4f, 4f, heroAccentPaint)

        val heroKickerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_TERTIARY
            typeface = Typeface.create(monoFont, Typeface.BOLD)
            textSize = 21f
        }
        canvas.drawText("BLIND BALLOT MATCH", 118f, 254f, heroKickerPaint)

        val heroLeadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_PRIMARY
            typeface = Typeface.create(displayFont, Typeface.BOLD)
            textSize = 40f
        }
        drawWrappedText(
            canvas = canvas,
            text = "How often my reps voted with me",
            x = 118f,
            startY = 308f,
            maxWidth = 560f,
            paint = heroLeadPaint,
            lineHeight = 46f,
            maxLines = 2
        )

        val heroSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_SECONDARY
            typeface = bodyFont
            textSize = 22f
        }
        canvas.drawText("No party labels · Real Congressional roll calls", 118f, 388f, heroSubPaint)

        val bigPctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = heroColor
            typeface = Typeface.create(displayFont, Typeface.BOLD)
            textSize = 136f
            textAlign = Paint.Align.RIGHT
        }
        val bigPctText = overallPct?.let { "$it%" } ?: "—"
        canvas.drawText(bigPctText, SIZE - 110f, 354f, bigPctPaint)

        // 4. Delegation Breakdown Rows (NO party labels anywhere)
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_PRIMARY
            typeface = Typeface.create(bodyFont, Typeface.BOLD)
            textSize = 31f
        }
        val rolePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_SECONDARY
            typeface = monoFont
            textSize = 20f
        }
        val pctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(displayFont, Typeface.BOLD)
            textSize = 42f
            textAlign = Paint.Align.RIGHT
        }
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SURFACE_INSET }
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        var currentY = 436f
        val rowHeight = 112f
        val rowGap = 14f

        results.take(3).forEach { res ->
            val cardRect = RectF(76f, currentY, SIZE - 76f, currentY + rowHeight)
            canvas.drawRoundRect(cardRect, 14f, 14f, cardFillPaint)
            canvas.drawRoundRect(cardRect, 14f, 14f, cardStrokePaint)

            val pct = res.alignmentPercent ?: 0
            val barColor = when {
                res.alignmentPercent == null -> INK_TERTIARY
                pct >= 70 -> ACCENT_EMERALD
                pct >= 40 -> ACCENT_VERMILION
                else -> ACCENT_CRIMSON
            }

            canvas.drawText(res.rep.fullName, 108f, currentY + 42f, namePaint)
            // Strictly nonpartisan: chamber & match/split record only, no party codes
            val subtitle = if (res.alignmentPercent != null) {
                "${res.rep.chamber.label} · ${res.matchedCount} match / ${res.mismatchedCount} split"
            } else {
                "${res.rep.chamber.label} · No recorded vote"
            }
            canvas.drawText(subtitle, 108f, currentY + 70f, rolePaint)

            pctPaint.color = barColor
            val pctLabel = res.alignmentPercent?.let { "$it%" } ?: "—"
            canvas.drawText(pctLabel, SIZE - 108f, currentY + 56f, pctPaint)

            val barLeft = 108f
            val barRight = SIZE - 108f
            val barTop = currentY + 86f
            val barBottom = barTop + 11f
            canvas.drawRoundRect(RectF(barLeft, barTop, barRight, barBottom), 6f, 6f, trackPaint)

            if (res.alignmentPercent != null) {
                val fillFraction = (pct / 100f).coerceIn(0.03f, 1f)
                barPaint.color = barColor
                canvas.drawRoundRect(
                    RectF(barLeft, barTop, barLeft + (barRight - barLeft) * fillFraction, barBottom),
                    6f, 6f, barPaint
                )
            }

            currentY += rowHeight + rowGap
        }

        // 5. Biggest Split Callout Strip (editorial left-ruled, no party labels)
        val spotlightTop = 824f
        val spotlightBottom = 944f
        val spotlightRect = RectF(76f, spotlightTop, SIZE - 76f, spotlightBottom)
        val hasMismatch = spotlight != null

        val spotFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (hasMismatch) ACCENT_CRIMSON_BG else ACCENT_EMERALD_BG
        }
        val spotStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = if (hasMismatch) ACCENT_CRIMSON else ACCENT_EMERALD
            strokeWidth = 2f
        }
        canvas.drawRoundRect(spotlightRect, 14f, 14f, spotFillPaint)
        canvas.drawRoundRect(spotlightRect, 14f, 14f, spotStrokePaint)

        val spotTagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (hasMismatch) ACCENT_CRIMSON else ACCENT_EMERALD
            typeface = Typeface.create(monoFont, Typeface.BOLD)
            textSize = 19f
        }
        val spotHeading = if (hasMismatch) {
            if (spotlight.comparison.isHighPriority) "BIGGEST SPLIT · 2X PRIORITY" else "BIGGEST SPLIT"
        } else {
            "FULL ALIGNMENT ON AUDITED BILLS"
        }
        canvas.drawText(spotHeading, 108f, spotlightTop + 36f, spotTagPaint)

        val spotHeadlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_PRIMARY
            typeface = Typeface.create(bodyFont, Typeface.BOLD)
            textSize = 25f
        }
        val spotSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_SECONDARY
            typeface = bodyFont
            textSize = 20f
        }

        if (spotlight != null) {
            val comp = spotlight.comparison
            val splitLine = "${comp.bill.billNumber}: I voted ${comp.userChoice.name}, ${spotlight.rep.shortTitleName} voted ${comp.repPosition.label}"
            drawWrappedText(canvas, splitLine, 108f, spotlightTop + 72f, SIZE - 216f, spotHeadlinePaint, 30f, 1)
            drawWrappedText(canvas, comp.bill.shortTitle, 108f, spotlightTop + 104f, SIZE - 216f, spotSubPaint, 24f, 1)
        } else {
            drawWrappedText(
                canvas,
                "Every audited vote matched your delegation.",
                108f,
                spotlightTop + 74f,
                SIZE - 216f,
                spotHeadlinePaint,
                30f,
                1
            )
            drawWrappedText(
                canvas,
                "Keep voting on more floor bills to deepen your receipt.",
                108f,
                spotlightTop + 104f,
                SIZE - 216f,
                spotSubPaint,
                24f,
                1
            )
        }

        // 6. Short Footer Download Line
        val footerLeftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_SECONDARY
            typeface = Typeface.create(bodyFont, Typeface.NORMAL)
            textSize = 22f
        }
        canvas.drawText("Free · No login · Votes stay on device", 76f, 1004f, footerLeftPaint)

        val footerRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ACCENT_VERMILION
            typeface = Typeface.create(monoFont, Typeface.BOLD)
            textSize = 20f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("github.com/wheelereli94-blip/rep-receipts", SIZE - 76f, 1004f, footerRightPaint)

        return bitmap
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        paint: Paint,
        lineHeight: Float,
        maxLines: Int
    ) {
        val words = text.split(" ")
        var line = ""
        var y = startY
        var lineCount = 0

        for (word in words) {
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(candidate) <= maxWidth) {
                line = candidate
            } else {
                lineCount++
                if (lineCount >= maxLines) {
                    val trimmed = trimWithEllipsis(line, maxWidth, paint)
                    canvas.drawText(trimmed, x, y, paint)
                    return
                }
                canvas.drawText(line, x, y, paint)
                y += lineHeight
                line = word
            }
        }
        if (line.isNotEmpty()) {
            canvas.drawText(trimWithEllipsis(line, maxWidth, paint), x, y, paint)
        }
    }

    private fun trimWithEllipsis(text: String, maxWidth: Float, paint: Paint): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }

    /**
     * Prefilled social share text — strictly nonpartisan (no party labels) with big hook line.
     */
    fun buildTextSummary(
        location: ResolvedLocation,
        results: List<RepAlignmentResult>,
        spotlight: SpotlightMismatch?,
        votedCount: Int
    ): String {
        val overallPct = computeOverallMatchPercent(results)
        val hook = if (overallPct != null) {
            "My reps matched my blind ballot $overallPct%. What's yours?"
        } else {
            "I just audited my reps on RepReceipts. How often do yours match you?"
        }

        return buildString {
            appendLine(hook)
            appendLine()
            appendLine("RepReceipts · ${location.districtTag} ($votedCount bills audited):")
            results.forEach { res ->
                if (res.alignmentPercent != null) {
                    appendLine("• ${res.rep.fullName} (${res.rep.chamber.label}): ${res.alignmentPercent}% (${res.matchedCount} match / ${res.mismatchedCount} split)")
                } else {
                    appendLine("• ${res.rep.fullName} (${res.rep.chamber.label}): No recorded vote")
                }
            }
            if (spotlight != null) {
                val c = spotlight.comparison
                appendLine()
                appendLine("Biggest split: ${c.bill.billNumber} (${c.bill.shortTitle}) — I voted ${c.userChoice.name}, ${spotlight.rep.shortTitleName} voted ${c.repPosition.label}.")
            }
            appendLine()
            appendLine("Vote blind. Check the receipts. Free, open-source, no login:")
            append(ChallengeCodeCodec.DOWNLOAD_URL)
        }
    }

    fun savePngToGallery(context: Context, bitmap: Bitmap, districtTag: String): Result<String> {
        return runCatching {
            val fileName = "RepReceipts_${districtTag.replace("-", "_")}_${System.currentTimeMillis()}.png"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/RepReceipts")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create MediaStore entry.")
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: error("Could not open output stream.")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Saved to Pictures/RepReceipts/$fileName"
            } else {
                val file = writeTempScorecardFile(context, bitmap, fileName)
                "Saved scorecard PNG (${file.name})"
            }
        }
    }

    fun createSharePngIntent(context: Context, bitmap: Bitmap, districtTag: String, summaryText: String): Intent {
        val fileName = "RepReceipts_${districtTag.replace("-", "_")}.png"
        val file = writeTempScorecardFile(context, bitmap, fileName)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, summaryText)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun writeTempScorecardFile(context: Context, bitmap: Bitmap, fileName: String): File {
        val dir = File(context.cacheDir, "scorecards").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return file
    }
}
