package nl.vpro.domain.media;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import nl.vpro.domain.user.Portal;
import nl.vpro.jackson3.Jackson3Mapper;

import static org.assertj.core.api.Assertions.assertThat;

class PortalRestrictionTest {

    @Test
    void typeJsonRoundTrip() throws Exception {
        PortalRestriction input = new PortalRestriction(new Portal("PORTAL_ID", "DISPLAY_NAME"));
        Jackson3Mapper mapper = Jackson3Mapper.getInstance();
        String jsonString = mapper.mapper().writeValueAsString(input);
        PortalRestriction output = mapper.readerFor(PortalRestriction.class).readValue(jsonString);
        assertThat(output.getPortal().getId()).isEqualTo("PORTAL_ID");
        assertThat(output.getPortal().getDisplayName()).isNull(); // Display name is not serialized to JSON
    }

    @Test
    void builder() {

        PortalRestriction input = PortalRestriction
            .builder()
            .portal(Portal.builder().id("PORTAL_ID").displayName("DISPLAY_NAME").build())
            .publishStart(LocalDate.of(2017, 5, 9).atStartOfDay())
            .build();
        assertThat(input.getStart().atZone(Schedule.ZONE_ID).toLocalDate()).isEqualTo(LocalDate.of(2017, 5, 9));


    }
}
