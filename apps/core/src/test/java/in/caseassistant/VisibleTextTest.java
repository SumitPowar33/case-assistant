package in.caseassistant;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class VisibleTextTest {
    @Test
    void aTextNeedsOneCharacterThatCanBeSeen() {
        for (String nothing : new String[] {"", " ", "\t\n", "  ", "　", "​‌‍", "﻿", "⁠", "­", "  ­", "\u0007"})
            assertThat(VisibleTextConfig.hasVisible(nothing)).as("[" + nothing + "]").isFalse();
    }

    /** Fillers that draw nothing but are letters, symbols or marks, not white space or format characters: the Hangul fillers, the blank Braille cell, the Khmer inherent vowels, the combining grapheme joiner, the Mongolian vowel separator. */
    @Test
    void fillersThatDrawNothingAreNoText() {
        for (String nothing : new String[] {"\u3164", "\u115F\u1160", "\uFFA0", "\u2800", "\u17B4\u17B5", "\u034F", "\u180E", " \u3164\u2800 ", "\u200B\u3164\u034F", "\uDB40\uDC20"})
            assertThat(VisibleTextConfig.hasVisible(nothing)).as("[" + nothing + "]").isFalse();
        assertThat(VisibleTextConfig.hasVisible("\u3164A\u2800")).isTrue();
    }

    /** The rest of Unicode's default-ignorable marks: variation selectors (a lone emoji selector), and the fourth Mongolian one. */
    @Test
    void variationSelectorsAloneAreNoText() {
        for (String nothing : new String[] {"\uFE00", "\uFE0F", "\uFE0F\uFE0F ", "\u180F", "\uDB40\uDD00", "\uDB40\uDDEF"})
            assertThat(VisibleTextConfig.hasVisible(nothing)).as("[" + nothing + "]").isFalse();
        assertThat(VisibleTextConfig.hasVisible("\u2764\uFE0F")).isTrue();
    }

    @Test
    void ordinaryTextInAnyScriptIsKeptWithItsInnerSpacesAndJoiners() {
        for (String text : new String[] {"Fictional Lab", "x", " Fictional Lab ", "क्ष‍त्र", "माझे नाव", "😀", "​0​"})
            assertThat(VisibleTextConfig.hasVisible(text)).isTrue();
    }

    @Test
    void anOptionalTextIsKeptTrimmedOrNotAtAll() {
        assertThat(VisibleTextConfig.optional(null)).isNull();
        assertThat(VisibleTextConfig.optional(" \u00A0\u200B ")).isNull();
        assertThat(VisibleTextConfig.optional("  Fictional note  ")).isEqualTo("Fictional note");
    }
}
