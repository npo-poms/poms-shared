package nl.vpro.domain.api.media;

import org.junit.jupiter.api.Test;

import nl.vpro.domain.api.TextMatcher;
import nl.vpro.domain.api.TextMatcherList;
import nl.vpro.test.util.jackson3.Jackson3TestUtil;

/**
 * @author Michiel Meeuwissen
 * @since 4.9
 */
class RelationSearchTest {


    @Test
    void json() {
        RelationSearch search = new RelationSearch();
        search.setBroadcasters(TextMatcherList.must(TextMatcher.not("VPRO")));
        Jackson3TestUtil.roundTripAndSimilarAndEquals(search, """
            {
              "broadcasters" : {
                "value" : "VPRO",
                "match" : "NOT"
              }
            }""");
    }

}
