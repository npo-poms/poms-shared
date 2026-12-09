package nl.vpro.nep.domain;

import org.junit.jupiter.api.Test;

import nl.vpro.jackson2.Jackson2Mapper;
import nl.vpro.test.util.jackson3.Jackson3TestUtil;

/**
 * @author Michiel Meeuwissen
 * @since ...
 */
class NEPItemizeRequestTest {


    @Test
    void json() {
        NEPItemizeRequest request = NEPItemizeRequest.builder()
            .starttime("2018-05-09T16:03:01.121")
            .endtime("2018-05-09T16:53:01.122")
            .identifier("npo-1dvr")
            .build();

        Jackson3TestUtil.roundTripAndSimilar(Jackson2Mapper.getLenientInstance(), request, """
            {
              "identifier" : "npo-1dvr",
              "starttime" : "2018-05-09T16:03:01.121",
              "endtime" : "2018-05-09T16:53:01.122"
            }""");

        // {"starttime":"2018-05-09T14:59:25.405","endtime":"2018-05-09T14:59:31.548","identifier":"npo-1dvr"}
    }


    @Test
    void jsonTruncated() {
        NEPItemizeRequest request = NEPItemizeRequest.builder()
            .starttime("2018-05-09T16:00:00.000")
            .endtime("2018-05-09T16:00:00.000")
            .identifier("npo-1dvr")
            .build();

        Jackson3TestUtil.roundTripAndSimilar(Jackson2Mapper.getLenientInstance(), request, """
            {
              "identifier" : "npo-1dvr",
              "starttime" : "2018-05-09T16:00:00.000",
              "endtime" : "2018-05-09T16:00:00.000"
            }""");

        // {"starttime":"2018-05-09T14:59:25.405","endtime":"2018-05-09T14:59:31.548","identifier":"npo-1dvr"}
    }

}
