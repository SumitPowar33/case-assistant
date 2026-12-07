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

    static boolean hasVisible(CharSequence text) {
        return text.codePoints().anyMatch(c -> !Character.isWhitespace(c) && !Character.isSpaceChar(c)
                && !Character.isISOControl(c) && Character.getType(c) != Character.FORMAT);
    }

    public static class Visible implements ConstraintValidator<NotBlank, CharSequence> {
        @Override
        public boolean isValid(CharSequence text, ConstraintValidatorContext context) {
            return text != null && hasVisible(text);
        }
    }
}
