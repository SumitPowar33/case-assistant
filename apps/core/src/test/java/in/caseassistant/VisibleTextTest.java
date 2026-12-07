package in.caseassistant;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class VisibleTextTest {
    @Test
    void aTextNeedsOneCharacterThatCanBeSeen() {
        for (String nothing : new String[] {"", " ", "\t\n", "  ", "　", "​‌‍", "﻿", "⁠", "­", "  ­", "\u0007"})
            assertThat(VisibleTextConfig.hasVisible(nothing)).as("[" + nothing + "]").isFalse();
    }

    @Test
    void ordinaryTextInAnyScriptIsKeptWithItsInnerSpacesAndJoiners() {
        for (String text : new String[] {"Fictional Lab", "x", " Fictional Lab ", "क्ष‍त्र", "माझे नाव", "😀", "​0​"})
            assertThat(VisibleTextConfig.hasVisible(text)).isTrue();
    }
}
