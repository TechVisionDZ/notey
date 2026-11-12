package com.techvisiondz.notey.domain.richtext

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RichTextTest {

    @Test
    fun `parseBlocks parses paragraphs, bullets, numbered and checklists`() {
        val content = "Plain paragraph\n- Bullet item\n1. Numbered item\n- [ ] Unchecked checklist\n- [x] Checked checklist"
        val blocks = RichText.parseBlocks(content)

        assertEquals(5, blocks.size)
        assertEquals(BlockType.PARAGRAPH, blocks[0].type)
        assertEquals("Plain paragraph", blocks[0].text)

        assertEquals(BlockType.BULLET, blocks[1].type)
        assertEquals("Bullet item", blocks[1].text)

        assertEquals(BlockType.NUMBERED, blocks[2].type)
        assertEquals("Numbered item", blocks[2].text)
        assertEquals(1, blocks[2].number)

        assertEquals(BlockType.CHECKLIST, blocks[3].type)
        assertEquals("Unchecked checklist", blocks[3].text)
        assertFalse(blocks[3].checked)

        assertEquals(BlockType.CHECKLIST, blocks[4].type)
        assertEquals("Checked checklist", blocks[4].text)
        assertTrue(blocks[4].checked)
    }

    @Test
    fun `toPlainText formats blocks correctly`() {
        val content = "Title\n- Bullet\n1. First\n- [ ] Todo\n- [x] Done"
        val plain = RichText.toPlainText(content)

        val expected = "Title\n• Bullet\n1. First\n☐ Todo\n☑ Done"
        assertEquals(expected, plain)
    }

    @Test
    fun `toggleInline toggles bold style`() {
        val content = "Hello world"
        val selection = RichTextSelection(6, 11) // "world"

        val edit = RichText.toggleInline(content, selection, InlineStyle.BOLD)
        assertEquals("Hello **world**", edit.text)
    }

    @Test
    fun `toggleBulletList adds and removes bullets`() {
        val content = "First line\nSecond line"
        val selection = RichTextSelection(0, content.length)

        val edit = RichText.toggleBulletList(content, selection)
        assertEquals("- First line\n- Second line", edit.text)

        val editToggleBack = RichText.toggleBulletList(edit.text, RichTextSelection(0, edit.text.length))
        assertEquals("First line\nSecond line", editToggleBack.text)
    }

    @Test
    fun `toggleChecklistItem flips checkbox state`() {
        val content = "- [ ] Task one\n- [x] Task two"

        val updated1 = RichText.toggleChecklistItem(content, 0)
        assertTrue(updated1.contains("- [x] Task one"))

        val updated2 = RichText.toggleChecklistItem(updated1, 0)
        assertTrue(updated2.contains("- [ ] Task one"))
    }

    @Test
    fun `plain text notes compatibility`() {
        val plainTextContent = "Hello from legacy plain text note\nLine two"
        val blocks = RichText.parseBlocks(plainTextContent)
        assertEquals(2, blocks.size)
        assertEquals(BlockType.PARAGRAPH, blocks[0].type)
        assertEquals("Hello from legacy plain text note", blocks[0].text)
        assertEquals("Line two", blocks[1].text)

        val converted = RichText.toPlainText(plainTextContent)
        assertEquals(plainTextContent, converted)
    }

    @Test
    fun `handleListContinuation continues bullets and exits on empty line`() {
        val old = "- Item 1"
        val newContent = "- Item 1\n"
        val edit = RichText.handleListContinuation(old, newContent, newContent.length)
        assertEquals("- Item 1\n- ", edit.text)

        val oldEmpty = "- "
        val newEmpty = "- \n"
        val editEmpty = RichText.handleListContinuation(oldEmpty, newEmpty, newEmpty.length)
        assertEquals("\n", editEmpty.text)
    }

    @Test
    fun `malformed markup does not crash and parses safely`() {
        val malformed = "**Unclosed bold"
        val inline = RichText.parseInline(malformed)
        assertEquals(malformed, inline.text)
    }

    @Test
    fun `toPlainText strips inline image markdown for previews`() {
        val content = "Here is an image: ![photo.jpg](/path/to/photo.jpg)"
        val plain = RichText.toPlainText(content)
        assertEquals("Here is an image: [Image: photo.jpg]", plain)
    }
}
