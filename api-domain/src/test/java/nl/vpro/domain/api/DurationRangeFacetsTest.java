/*
 * Copyright (C) 2013 Licensed under the Apache License, Version 2.0
 * VPRO The Netherlands
 */
package nl.vpro.domain.api;

import java.io.Reader;
import java.io.StringReader;
import java.time.Duration;

import org.junit.jupiter.api.Test;

import nl.vpro.jackson3.Jackson3Mapper;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * @author Michiel Meeuwissen
 * @since 5.3
 */
class DurationRangeFacetsTest {

    @Test
    void jsonArray() throws Exception {
        Reader reader = new StringReader("[{\"name\":\"My range\",\"begin\":100,\"end\":200}]");
        DurationRangeFacets<AbstractSearch> facet = (DurationRangeFacets<AbstractSearch>) Jackson3Mapper.getInstance().mapper().readValue(reader, DurationRangeFacets.class);
        assertThat(facet.getRanges()).containsOnly(new DurationRangeFacetItem("My range", Duration.ofMillis(100), Duration.ofMillis(200)));
    }

}
