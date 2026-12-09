package nl.vpro.domain.media.update;

import org.junit.jupiter.api.Test;

import nl.vpro.test.util.jackson3.Jackson3TestUtil;

class TitleUpdateTest {

    @Test
    void json() {
        TitleUpdate up = TitleUpdate.main("hoi");
        up.isEmpty();
        Jackson3TestUtil.roundTripAndSimilar(
            TitleUpdate.main("hoi"),
            """
                {
                  "value" : "hoi",
                  "type" : "MAIN"
                }"""
        );
    }

}
