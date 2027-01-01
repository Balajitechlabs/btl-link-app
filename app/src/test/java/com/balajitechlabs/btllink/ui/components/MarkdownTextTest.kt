package com.balajitechlabs.btllink.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownTextTest {

    @Test
    fun parsesHeadingsBulletsNumberedListsDividersAndParagraphs() {
        val sample = """
            ## What's New
            ### Added
            - Support **is.gd** and `v.gd`
            * Local quota counter
            1. First step
            ---
            Line one
            line two
        """.trimIndent()

        val blocks = parseMarkdownBlocks(sample)
        assertEquals(7, blocks.size)
        assertEquals(MarkdownBlock.Heading(2, "What's New"), blocks[0])
        assertEquals(MarkdownBlock.Heading(3, "Added"), blocks[1])
        assertEquals(MarkdownBlock.Bullet("•", "Support **is.gd** and `v.gd`"), blocks[2])
        assertEquals(MarkdownBlock.Bullet("•", "Local quota counter"), blocks[3])
        assertEquals(MarkdownBlock.Bullet("1.", "First step"), blocks[4])
        assertTrue(blocks[5] is MarkdownBlock.Divider)
        assertEquals(MarkdownBlock.Paragraph("Line one line two"), blocks[6])
    }
}
