package com.techvisiondz.notey.domain.richtext

/**
 * Lightweight rich-text format used by the note editor.
 *
 * The existing `notes.content` column stores this markup directly, so no
 * database migration is required and every plain-text Phase 2/3 note stays
 * valid: plain text simply parses as unstyled paragraphs.
 *
 * Supported syntax (a deliberately small Markdown subset):
 * - `**bold**`
 * - `*italic*`
 * - `__underline__`
 * - `- bullet item`
 * - `1. numbered item`
 * - `- [ ] checklist item` / `- [x] checklist item`
 */
enum class InlineStyle {
    BOLD,
    ITALIC,
    UNDERLINE
}

enum class BlockType {
    PARAGRAPH,
    BULLET,
    NUMBERED,
    CHECKLIST
}

/** A styled range inside [InlineText.text], with end-exclusive offsets. */
data class InlineSpan(
    val start: Int,
    val end: Int,
    val style: InlineStyle
)

/** Visible text plus the styles that apply to it. */
data class InlineText(
    val text: String,
    val spans: List<InlineSpan> = emptyList()
)

/** One rendered line of a document. */
data class RichTextBlock(
    val type: BlockType = BlockType.PARAGRAPH,
    val text: String = "",
    val number: Int? = null,
    val checked: Boolean = false
)

/** Normalized text selection used by formatting commands. */
data class RichTextSelection(
    val start: Int,
    val end: Int
) {
    val normalizedStart: Int
        get() = minOf(start, end)

    val normalizedEnd: Int
        get() = maxOf(start, end)

    val isCollapsed: Boolean
        get() = normalizedStart == normalizedEnd

    companion object {
        val Zero = RichTextSelection(0, 0)

        fun at(offset: Int) = RichTextSelection(offset, offset)
    }
}

/** Result of a formatting command: new text plus the selection to restore. */
data class RichTextEdit(
    val text: String,
    val selection: RichTextSelection
)

/** Represents an inline image reference `![altText](target)` inside note content. */
data class InlineImageRef(
    val rawMatch: String,
    val altText: String,
    val target: String,
    val startIndex: Int,
    val endIndex: Int
)

object RichText {

    private const val BOLD_MARKER = "**"
    private const val ITALIC_MARKER = "*"
    private const val UNDERLINE_MARKER = "__"

    private const val BOLD_MASK = 1
    private const val ITALIC_MASK = 2
    private const val UNDERLINE_MASK = 4

    private val checklistRegex = Regex("""^\s*-\s+\[([ xX])]\s?(.*)$""")
    private val bulletRegex = Regex("""^\s*-\s+(.*)$""")
    private val numberedRegex = Regex("""^\s*(\d+)\.\s+(.*)$""")
    private val checkboxMarkerRegex = Regex("""\[([ xX])]""")

    /**
     * Splits [content] into renderable blocks. A plain-text note with no
     * markup produces one [BlockType.PARAGRAPH] block per line.
     */
    fun parseBlocks(content: String): List<RichTextBlock> =
        content.split('\n').map { line -> parseBlock(line) }

    /** Parses inline markers and returns the visible text with styled spans. */
    fun parseInline(raw: String): InlineText {
        val visible = StringBuilder(raw.length)
        val masks = ArrayList<Int>(raw.length)
        var index = 0
        var mask = 0

        while (index < raw.length) {
            when {
                raw.startsWith(BOLD_MARKER, index) && hasClosing(raw, BOLD_MARKER, index + 2) -> {
                    mask = mask xor BOLD_MASK
                    index += BOLD_MARKER.length
                }

                raw.startsWith(UNDERLINE_MARKER, index) &&
                    hasClosing(raw, UNDERLINE_MARKER, index + 2) -> {
                    mask = mask xor UNDERLINE_MASK
                    index += UNDERLINE_MARKER.length
                }

                raw[index] == '*' && (index + 1 >= raw.length || raw[index + 1] != '*') && hasClosing(raw, ITALIC_MARKER, index + 1) -> {
                    mask = mask xor ITALIC_MASK
                    index += 1
                }

                else -> {
                    visible.append(raw[index])
                    masks.add(mask)
                    index += 1
                }
            }
        }

        return InlineText(
            text = visible.toString(),
            spans = masksToSpans(masks)
        )
    }

    private val inlineImageRegex = Regex("""!\[([^]]*)]\(([^)]+)\)""")

    /**
     * Extracts all inline image references from [content].
     */
    fun parseInlineImages(content: String): List<InlineImageRef> {
        return inlineImageRegex.findAll(content).map { match ->
            InlineImageRef(
                rawMatch = match.value,
                altText = match.groupValues[1].ifBlank { "Image" },
                target = match.groupValues[2].trim(),
                startIndex = match.range.first,
                endIndex = match.range.last + 1
            )
        }.toList()
    }

    /**
     * Resolves [target] against the list of [attachments] associated with the note.
     * Supports stable IDs (`attachment:ID`), filenames, and file paths for backward compatibility.
     */
    fun resolveAttachment(target: String, attachments: List<com.techvisiondz.notey.domain.model.Attachment>): com.techvisiondz.notey.domain.model.Attachment? {
        val cleanTarget = target.removePrefix("attachment:").removePrefix("//").removePrefix("file://")
        return attachments.firstOrNull { att ->
            att.id == cleanTarget ||
            att.id == target ||
            att.uri == cleanTarget ||
            att.uri == target ||
            att.name.equals(cleanTarget, ignoreCase = true)
        }
    }

    /**
     * Replaces inline image references to a deleted attachment with a placeholder [replacement].
     */
    fun removeInlineImageReference(
        content: String,
        attachmentId: String,
        attachmentUri: String,
        replacement: String? = null
    ): String {
        return inlineImageRegex.replace(content) { match ->
            val alt = match.groupValues[1].ifBlank { "Image" }
            val target = match.groupValues[2].trim()
            val cleanTarget = target.removePrefix("attachment:").removePrefix("//")
            val cleanUri = target.removePrefix("file://")

            if (target == attachmentId || cleanTarget == attachmentId || target == attachmentUri || cleanUri == attachmentUri) {
                replacement ?: "[Deleted image: $alt]"
            } else {
                match.value
            }
        }
    }

    /**
     * Converts stored markup into readable text for previews (for example the
     * home note cards). List markers are kept as compact symbols.
     */
    fun toPlainText(content: String): String =
        parseBlocks(content).joinToString("\n") { block ->
            val textWithImages = inlineImageRegex.replace(block.text) { match ->
                val alt = match.groupValues[1].ifBlank { "Image" }
                "[Image: $alt]"
            }
            val visible = parseInline(textWithImages).text
            when (block.type) {
                BlockType.PARAGRAPH -> visible
                BlockType.BULLET -> "• $visible"
                BlockType.NUMBERED -> "${block.number ?: 1}. $visible"
                BlockType.CHECKLIST -> if (block.checked) "☑ $visible" else "☐ $visible"
            }
        }

    /** Toggles bold, italic, or underline around the current selection. */
    fun toggleInline(
        content: String,
        selection: RichTextSelection,
        style: InlineStyle
    ): RichTextEdit {
        val start = selection.normalizedStart.coerceIn(0, content.length)
        val end = selection.normalizedEnd.coerceIn(0, content.length)
        val marker = when (style) {
            InlineStyle.BOLD -> BOLD_MARKER
            InlineStyle.ITALIC -> ITALIC_MARKER
            InlineStyle.UNDERLINE -> UNDERLINE_MARKER
        }

        if (start == end) {
            val text = content.substring(0, start) + marker + marker +
                content.substring(start)
            val caret = start + marker.length
            return RichTextEdit(text, RichTextSelection.at(caret))
        }

        val before = content.substring(0, start)
        val selected = content.substring(start, end)
        val after = content.substring(end)

        // Markers sitting immediately outside the selection are removed.
        if (before.endsWith(marker) && after.startsWith(marker)) {
            val text = before.dropLast(marker.length) +
                selected +
                after.drop(marker.length)
            return RichTextEdit(
                text,
                RichTextSelection(
                    start - marker.length,
                    end - marker.length
                )
            )
        }

        // Selection that already contains the markers is unwrapped.
        if (selected.length >= marker.length * 2 &&
            selected.startsWith(marker) &&
            selected.endsWith(marker)
        ) {
            val inner = selected.substring(marker.length, selected.length - marker.length)
            return RichTextEdit(
                before + inner + after,
                RichTextSelection(start, start + inner.length)
            )
        }

        val text = before + marker + selected + marker + after
        return RichTextEdit(
            text,
            RichTextSelection(start + marker.length, end + marker.length)
        )
    }

    /** Applies or removes a bullet list on every non-blank selected line. */
    fun toggleBulletList(content: String, selection: RichTextSelection): RichTextEdit =
        toggleList(content, selection, BlockType.BULLET)

    /** Applies or removes numbered list prefixes, numbering sequentially. */
    fun toggleNumberedList(content: String, selection: RichTextSelection): RichTextEdit =
        toggleList(content, selection, BlockType.NUMBERED)

    /** Applies or removes checklist prefixes on the selected lines. */
    fun toggleChecklist(content: String, selection: RichTextSelection): RichTextEdit =
        toggleList(content, selection, BlockType.CHECKLIST)

    /**
     * Flips the checkbox on [lineIndex] when that line is a checklist item.
     * Returns [content] unchanged for any other line or an out-of-range index.
     */
    fun toggleChecklistItem(content: String, lineIndex: Int): String {
        val lines = content.split('\n').toMutableList()
        if (lineIndex !in lines.indices) return content
        if (checklistRegex.matchEntire(lines[lineIndex]) == null) return content

        val match = checkboxMarkerRegex.find(lines[lineIndex])
        if (match != null) {
            val replacement = if (match.groupValues[1].equals("x", ignoreCase = true)) "[ ]" else "[x]"
            lines[lineIndex] = lines[lineIndex].replaceRange(match.range, replacement)
        }
        return lines.joinToString("\n")
    }

    /** True when [lineIndex] points at a checklist item. */
    fun isChecklistLine(content: String, lineIndex: Int): Boolean {
        val lines = content.split('\n')
        if (lineIndex !in lines.indices) return false
        return checklistRegex.matchEntire(lines[lineIndex]) != null
    }

    private fun parseBlock(line: String): RichTextBlock {
        checklistRegex.matchEntire(line)?.let { match ->
            return RichTextBlock(
                type = BlockType.CHECKLIST,
                text = match.groupValues[2],
                checked = match.groupValues[1].equals("x", ignoreCase = true)
            )
        }
        numberedRegex.matchEntire(line)?.let { match ->
            return RichTextBlock(
                type = BlockType.NUMBERED,
                text = match.groupValues[2],
                number = match.groupValues[1].toIntOrNull()
            )
        }
        bulletRegex.matchEntire(line)?.let { match ->
            return RichTextBlock(type = BlockType.BULLET, text = match.groupValues[1])
        }
        return RichTextBlock(type = BlockType.PARAGRAPH, text = line)
    }

    private fun toggleList(
        content: String,
        selection: RichTextSelection,
        type: BlockType
    ): RichTextEdit {
        val lines = content.split('\n').toMutableList()
        val start = selection.normalizedStart.coerceIn(0, content.length)
        val end = selection.normalizedEnd.coerceIn(0, content.length)
        val firstLine = content.take(start).count { it == '\n' }
        val lastLine = content.take(end).count { it == '\n' }
        val lineIndexes = (firstLine..lastLine)
            .filter { lines[it].isNotBlank() }
            .ifEmpty { listOf(firstLine) }

        if (lineIndexes.isEmpty()) return RichTextEdit(content, selection)

        val allAlreadyFormatted = lineIndexes.all { index ->
            prefixTypeOf(lines[index]) == type
        }

        lineIndexes.forEachIndexed { position, index ->
            val base = stripPrefix(lines[index])
            lines[index] = if (allAlreadyFormatted) {
                base
            } else {
                prefixFor(type, position + 1) + base
            }
        }

        val text = lines.joinToString("\n")
        val endOffset = lines.take(lastLine).sumOf { it.length + 1 } +
            lines[lastLine].length
        return RichTextEdit(text, RichTextSelection.at(endOffset))
    }

    private fun prefixFor(type: BlockType, position: Int): String = when (type) {
        BlockType.BULLET -> "- "
        BlockType.NUMBERED -> "$position. "
        BlockType.CHECKLIST -> "- [ ] "
        BlockType.PARAGRAPH -> ""
    }

    private fun prefixTypeOf(line: String): BlockType? = when {
        checklistRegex.matchEntire(line) != null -> BlockType.CHECKLIST
        numberedRegex.matchEntire(line) != null -> BlockType.NUMBERED
        bulletRegex.matchEntire(line) != null -> BlockType.BULLET
        else -> null
    }

    private fun stripPrefix(line: String): String {
        checklistRegex.matchEntire(line)?.let { return it.groupValues[2] }
        numberedRegex.matchEntire(line)?.let { return it.groupValues[2] }
        bulletRegex.matchEntire(line)?.let { return it.groupValues[1] }
        return line
    }

    private fun hasClosing(raw: String, marker: String, from: Int): Boolean =
        raw.indexOf(marker, from) >= 0

    /**
     * Handles automatic list/checklist continuation when the user presses Enter (inserts a newline).
     */
    fun handleListContinuation(oldContent: String, newContent: String, cursorPosition: Int): RichTextEdit {
        if (newContent.length > oldContent.length && cursorPosition in 1..newContent.length && newContent[cursorPosition - 1] == '\n') {
            val lines = newContent.split('\n').toMutableList()
            val caretLineIndex = newContent.take(cursorPosition).count { it == '\n' }
            if (caretLineIndex in 1..lines.indices.last) {
                val previousLine = lines[caretLineIndex - 1]
                val currentLine = lines[caretLineIndex]

                when {
                    checklistRegex.matchEntire(previousLine) != null -> {
                        val match = checklistRegex.matchEntire(previousLine)!!
                        val text = match.groupValues[2]
                        if (text.isBlank()) {
                            lines[caretLineIndex - 1] = ""
                            val textNew = lines.joinToString("\n")
                            return RichTextEdit(textNew, RichTextSelection.at(cursorPosition - previousLine.length - 1))
                        } else {
                            val prefix = "- [ ] "
                            lines[caretLineIndex] = prefix + currentLine
                            val textNew = lines.joinToString("\n")
                            return RichTextEdit(textNew, RichTextSelection.at(cursorPosition + prefix.length))
                        }
                    }
                    numberedRegex.matchEntire(previousLine) != null -> {
                        val match = numberedRegex.matchEntire(previousLine)!!
                        val number = match.groupValues[1].toIntOrNull() ?: 1
                        val text = match.groupValues[2]
                        if (text.isBlank()) {
                            lines[caretLineIndex - 1] = ""
                            val textNew = lines.joinToString("\n")
                            return RichTextEdit(textNew, RichTextSelection.at(cursorPosition - previousLine.length - 1))
                        } else {
                            val prefix = "${number + 1}. "
                            lines[caretLineIndex] = prefix + currentLine
                            val textNew = lines.joinToString("\n")
                            return RichTextEdit(textNew, RichTextSelection.at(cursorPosition + prefix.length))
                        }
                    }
                    bulletRegex.matchEntire(previousLine) != null -> {
                        val match = bulletRegex.matchEntire(previousLine)!!
                        val text = match.groupValues[1]
                        if (text.isBlank()) {
                            lines[caretLineIndex - 1] = ""
                            val textNew = lines.joinToString("\n")
                            return RichTextEdit(textNew, RichTextSelection.at(cursorPosition - previousLine.length - 1))
                        } else {
                            val prefix = "- "
                            lines[caretLineIndex] = prefix + currentLine
                            val textNew = lines.joinToString("\n")
                            return RichTextEdit(textNew, RichTextSelection.at(cursorPosition + prefix.length))
                        }
                    }
                }
            }
        }
        return RichTextEdit(newContent, RichTextSelection.at(cursorPosition))
    }

    private fun masksToSpans(masks: List<Int>): List<InlineSpan> {
        if (masks.isEmpty()) return emptyList()

        val spans = mutableListOf<InlineSpan>()
        var runStart = 0

        for (index in 1..masks.size) {
            val previous = masks[index - 1]
            if (index == masks.size || masks[index] != previous) {
                if (previous != 0) {
                    if (previous and BOLD_MASK != 0) {
                        spans += InlineSpan(runStart, index, InlineStyle.BOLD)
                    }
                    if (previous and ITALIC_MASK != 0) {
                        spans += InlineSpan(runStart, index, InlineStyle.ITALIC)
                    }
                    if (previous and UNDERLINE_MASK != 0) {
                        spans += InlineSpan(runStart, index, InlineStyle.UNDERLINE)
                    }
                }
                runStart = index
            }
        }
        return spans
    }
}
