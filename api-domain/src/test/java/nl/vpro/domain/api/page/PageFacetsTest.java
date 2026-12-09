/*
 * Copyright (C) 2014 Licensed under the Apache License, Version 2.0
 * VPRO The Netherlands
 */
package nl.vpro.domain.api.page;

import java.io.Reader;
import java.io.StringReader;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import nl.vpro.domain.api.DateRangeFacetItem;
import nl.vpro.domain.api.DateRangePreset;
import nl.vpro.jackson3.Jackson3Mapper;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * @author Roelof Jan Koekoek
 * @since 3.0
 */
class PageFacetsTest {

    Jackson3Mapper INSTANCE = Jackson3Mapper.getInstance();

    @Test
    void dateRangeWithPresetWhenNoArray() throws Exception {
        Reader reader = new StringReader("{\"sortDates\" : \"LAST_YEAR\"}");
        PageFacets facets = INSTANCE.mapper().readValue(reader, PageFacets.class);
        assertThat(facets.getSortDates().getRanges()).containsOnly(DateRangePreset.LAST_YEAR);
    }

    @Test
    void dateRangeCustomWhenNoArray() throws Exception {
        Reader reader = new StringReader("{\"sortDates\" : {\"name\":\"My range\",\"begin\":100,\"end\":200}}");
        PageFacets facets = INSTANCE.mapper().readValue(reader, PageFacets.class);
        assertThat(facets.getSortDates().getRanges()).containsOnly(new DateRangeFacetItem("My range", Instant.ofEpochMilli(100), Instant.ofEpochMilli(200)));
    }


    @Test
    void sectionFacets() throws Exception {
        Reader reader = new StringReader("{\"sections\" : {}}");
        PageFacets facets = INSTANCE.mapper().readValue(reader, PageFacets.class);
        System.out.println(facets.getSections());
    }
}
