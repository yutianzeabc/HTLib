package hungteen.htlib.client.gui.screen.codec;

import net.minecraft.client.resources.language.I18n;
import net.minecraft.locale.Language;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class SchemaTooltipTest {

    @BeforeAll
    static void initializeClientTranslations() throws ReflectiveOperationException {
        var setLanguage = I18n.class.getDeclaredMethod("setLanguage", Language.class);
        setLanguage.setAccessible(true);
        setLanguage.invoke(null, Language.getInstance());
    }

    @Test
    void formatsAndChecksValidConstraintsIncludingRegexWithBrackets() {
        assertEquals("∈ [0, 10]", SchemaTooltip.formatConstraint("Range[min=0.0, max=10.0]"));
        assertEquals("≥ 1", SchemaTooltip.formatConstraint("Min[value=1.0]"));
        assertEquals("≤ 99.5", SchemaTooltip.formatConstraint("Max[value=99.5]"));
        assertNotNull(SchemaTooltip.checkConstraint("Range[min=1, max=5]", SchemaTooltip.Kind.NUMBER, "6", 0));
        assertNull(SchemaTooltip.checkConstraint("Range[min=1, max=5]", SchemaTooltip.Kind.NUMBER, "3", 0));
        assertNotNull(SchemaTooltip.checkConstraint("Min[value=1]", SchemaTooltip.Kind.NUMBER, "0", 0));
        assertNotNull(SchemaTooltip.checkConstraint("Max[value=5]", SchemaTooltip.Kind.NUMBER, "6", 0));

        // Pattern constraints legitimately contain character classes with ']'.
        String patternFormatted = SchemaTooltip.formatConstraint("Pattern[regex=^[a-z0-9_.-]+$]");
        assertFalse(patternFormatted.startsWith("Pattern["));
    }

    @Test
    void rejectsMalformedRangeWithoutQuadraticBacktracking() {
        String adversarial = "Range[min=" + ", max=".repeat(10000);
        assertTimeout(Duration.ofMillis(500), () -> {
            assertEquals(adversarial, SchemaTooltip.formatConstraint(adversarial));
            assertNull(SchemaTooltip.checkConstraint(adversarial, SchemaTooltip.Kind.NUMBER, "1", 0));
        });
    }
}
