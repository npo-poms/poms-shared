package nl.vpro.domain.api;

import org.junit.jupiter.api.Test;

import nl.vpro.domain.page.Page;
import nl.vpro.domain.page.PageType;
import nl.vpro.test.util.jackson3.Jackson3TestUtil;

/**
 * @author Michiel Meeuwissen
 * @since 5.5
 */
class MultiplePageEntryTest {


    @Test
    void json() {
        MultiplePageEntry entry = new MultiplePageEntry("bla", Page.builder().type(PageType.HOME).url("http://www.vpro.nl/bla").build());

        Jackson3TestUtil.roundTripAndSimilar(entry, """
            {
              "id" : "bla",
              "result" : {
                "objectType" : "page",
                "type" : "HOME",
                "url" : "http://www.vpro.nl/bla"
              }
            }""");
    }

}
