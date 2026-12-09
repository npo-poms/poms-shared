package nl.vpro.domain.api.jackson;

import org.junit.jupiter.api.Test;

import nl.vpro.domain.api.ExtendedTextMatcher;
import nl.vpro.domain.api.ExtendedTextMatcherList;
import nl.vpro.jackson3.Jackson3Mapper;
import nl.vpro.test.util.jackson3.Jackson3TestUtil;

import java.io.StringWriter;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * @author Michiel Meeuwissen
 * @since 4.6
 */
class ExtendedTextMatcherListJsonTest {

    @Test
    void getValueJson() throws Exception {
        ExtendedTextMatcherList in = new ExtendedTextMatcherList(new ExtendedTextMatcher("title"));

        StringWriter writer = new StringWriter();
        Jackson3Mapper.getInstance().mapper().writeValue(writer, in);

        assertThat(writer.toString()).isEqualTo("\"title\"");
    }

    @Test
    void getValueJsonIgnoreCase() {
        ExtendedTextMatcherList in = new ExtendedTextMatcherList(new ExtendedTextMatcher("title", false));

        ExtendedTextMatcherList out = Jackson3TestUtil.roundTripAndSimilar(in, """
            {
              "value" : "title",
              "caseSensitive" : false
            }""");

        assertThat(out.get(0).isCaseSensitive()).isFalse();
    }

}
