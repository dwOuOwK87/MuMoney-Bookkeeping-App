package com.mumoney.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryIconTest {

    @Test
    fun emptyEmoji_usesFirstCharacterOfChineseName() {
        assertEquals("宠", category(name = "宠物", emoji = "").displayIcon)
    }

    @Test
    fun emptyEmoji_usesFirstCodePointOfLatinName() {
        assertEquals("C", category(name = "Coffee", emoji = "   ").displayIcon)
    }

    @Test
    fun chosenEmoji_takesPrecedenceOverName() {
        assertEquals("🐶", category(name = "宠物", emoji = "🐶").displayIcon)
        assertEquals("🧋", category(name = "饮料", emoji = "🧋").displayIcon)
    }

    @Test
    fun firstIconCharacter_handlesSupplementaryCodePointAndEmptyName() {
        assertEquals("😀", category(name = "😀笑脸", emoji = "").displayIcon)
        assertEquals("?", category(name = "   ", emoji = "").displayIcon)
    }

    private fun category(name: String, emoji: String) = Category(
        id = 1L,
        name = name,
        type = EntryType.EXPENSE,
        emoji = emoji,
        tintIndex = 0,
        isSystem = false,
        sortOrder = 20,
    )
}
