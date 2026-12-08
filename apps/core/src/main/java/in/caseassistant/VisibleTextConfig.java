package in.caseassistant;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.constraints.NotBlank;
import org.hibernate.validator.HibernateValidatorConfiguration;
import org.springframework.boot.autoconfigure.validation.ValidationConfigurationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * {@code @NotBlank} refuses only the ordinary white space, so "  " (no-break spaces) or zero-width spaces
 * were saved as a lab, a witness or a reason that shows as nothing. One shared check for all of the fields: a text
 * must hold at least one character that can be seen (not white space, a space separator, a control or a format
 * character such as a zero-width space, the byte order mark, the word joiner or a soft hyphen).
 */
@Configuration
class VisibleTextConfig {
    @Bean
    ValidationConfigurationCustomizer notBlankMeansVisible() {
        return configuration -> {
            var hibernate = (HibernateValidatorConfiguration) configuration;
            var mapping = hibernate.createConstraintMapping();
            mapping.constraintDefinition(NotBlank.class).includeExistingValidators(false).validatedBy(Visible.class);
            hibernate.addMapping(mapping);
        };
    }

    /** Draw nothing, yet are letters, symbols or marks: Hangul fillers, Hangul choseong/jungseong fillers, blank Braille cell, Khmer inherent vowels, combining grapheme joiner. */
    private static final java.util.Set<Integer> FILLERS = java.util.Set.of(0x3164, 0x115F, 0x1160, 0xFFA0, 0x2800, 0x17B4, 0x17B5, 0x034F, 0x180B, 0x180C, 0x180D);

    private static boolean variationSelector(int c) {
        return c >= 0xFE00 && c <= 0xFE0F || c == 0x180F || c >= 0xE0100 && c <= 0xE01EF;
    }

    static boolean hasVisible(CharSequence text) {
        return text.codePoints().anyMatch(c -> !Character.isWhitespace(c) && !Character.isSpaceChar(c)
                && !Character.isISOControl(c) && Character.getType(c) != Character.FORMAT && !FILLERS.contains(c) && !variationSelector(c));
    }

    /** An optional text as it is kept: trimmed, and nothing at all when it holds nothing that can be seen. */
    static String optional(String text) {
        return text == null || !hasVisible(text) ? null : text.trim();
    }

    public static class Visible implements ConstraintValidator<NotBlank, CharSequence> {
        @Override
        public boolean isValid(CharSequence text, ConstraintValidatorContext context) {
            return text != null && hasVisible(text);
        }
    }
}
