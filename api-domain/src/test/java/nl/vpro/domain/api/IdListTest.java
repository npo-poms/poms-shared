package nl.vpro.domain.api;

import java.io.IOException;
import java.io.StringReader;
import java.util.Arrays;

import jakarta.xml.bind.JAXB;

import org.junit.jupiter.api.Test;

import nl.vpro.jackson3.Jackson3Mapper;
import nl.vpro.test.util.jackson3.Jackson3TestUtil;
import nl.vpro.test.util.jaxb.JAXBTestUtil;

import static org.assertj.core.api.Assertions.assertThat;

class IdListTest {

    @Test
    void toxml() {
        IdList list = new IdList("a", "b");
        JAXB.marshal(list, System.out);

    }
    @Test
    void fromXml() {
        IdList list = JAXB.unmarshal(new StringReader("""
            <idList xmlns="urn:vpro:api:2013" xmlns:media="urn:vpro:media:2009">
                <id>a</id>
                <id>b</id>
            </idList>"""), IdList.class);
        assertThat(list).isEqualTo(Arrays.asList("a", "b"));
    }

    @Test
    void json() {
        IdList list = new IdList("a", "b");
        Jackson3TestUtil.roundTripAndSimilar(list, "[\"a\",\"b\"]");

    }

    @Test
    void xml() {
        IdList list = new IdList("a", "b");
        JAXBTestUtil.roundTripAndSimilar(list, """
            <api:idList xmlns:api="urn:vpro:api:2013" >
                <api:id>a</api:id>
                <api:id>b</api:id>
            </api:idList>""");

    }

    @Test
    void fromJson() throws IOException {
        IdList list = Jackson3Mapper.getInstance().mapper().readValue(new StringReader("""
            ["a","b"]    <id>a</id>
                <id>b</id>
            </idList>"""), IdList.class);
        assertThat(list).isEqualTo(Arrays.asList("a", "b"));
    }
}
