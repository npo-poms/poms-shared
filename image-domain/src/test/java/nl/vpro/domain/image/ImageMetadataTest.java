package nl.vpro.domain.image;

import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.time.ZoneId;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import com.google.common.annotations.Beta;

import nl.vpro.jackson3.Jackson3Mapper;
import nl.vpro.test.util.jaxb.JAXBTestUtil;

import static nl.vpro.domain.image.ImageSource.thumbNail;
import static nl.vpro.test.util.jackson3.Jackson3TestUtil.assertThatJson;
import static org.assertj.core.api.Assertions.assertThat;

@Slf4j
class ImageMetadataTest {

    public static final ZoneId ZONE_ID = ZoneId.of("Europe/Amsterdam");

    final ImageMetadataImpl image = ImageMetadata.builder()
        .title("foobar")
        .creationInstant(LocalDateTime.of(2022, 4, 15, 10, 10, 0).atZone(ZONE_ID).toInstant())
        .lastModifiedInstant(LocalDateTime.of(2022, 4, 15, 10, 20, 0).atZone(ZONE_ID).toInstant())
        .type(ImageType.LOGO)
        .imageSource(
            thumbNail("https://www.vpro.nl/plaatje.jpeg")
                .dimension(Dimension.of(640, 320))
                .build()
        )
        .imageSource(
            thumbNail("https://www.vpro.nl/plaatje.webp")
                .dimension(Dimension.of(640, 320))
                .format(ImageFormat.WEBP)
                .build()
        )
        .areaOfInterest(new Area(10, 20, 100, 120))
        .dimensions(200, 200)
        .crid("urn:cinema:1234")
        .build();



    @Test
    @Disabled("no xml binding for now , probably nobody is interested, and without we can make the object better read-only. (could be fixed with jakarta/jaxb?")
    void xml() {
        JAXBTestUtil.roundTripAndSimilar(image, "<a />");
    }

    @Test
    void json() {
        assertThatJson(image)
            .withoutRemarshalling()
            .isSimilarTo("""
                {
                  "type" : "LOGO",
                  "title" : "foobar",
                  "height" : 200,
                  "width" : 200,
                  "crids" : [ "urn:cinema:1234" ],
                  "areaOfInterest" : {
                    "lowerLeft" : {
                      "x" : 10,
                      "y" : 20
                    },
                    "upperRight" : {
                      "x" : 100,
                      "y" : 120
                    }
                  },
                  "lastModified" : 1650010800000,
                  "creationDate" : 1650010200000
                }""");

        assertThat(image.getSourceSet().toString())
            .isEqualTo("https://www.vpro.nl/plaatje.jpeg 640w, https://www.vpro.nl/plaatje.webp 640w");
    }

    @Test
    @Beta
    void modelJson() {
        assertThatJson(Jackson3Mapper
            .getModelInstance().mapper(), image)
            .withoutRemarshalling()
            .isSimilarTo("""
                {
                  "type" : "LOGO",
                  "title" : "foobar",
                  "height" : 200,
                  "width" : 200,
                  "sourceSet" : {
                    "THUMBNAIL" : {
                      "url" : "https://www.vpro.nl/plaatje.jpeg",
                      "type" : "THUMBNAIL",
                      "dimension" : {
                        "width" : 640,
                        "height" : 320
                      }
                    },
                    "THUMBNAIL.WEBP" : {
                      "url" : "https://www.vpro.nl/plaatje.webp",
                      "type" : "THUMBNAIL",
                      "format" : "WEBP",
                      "dimension" : {
                        "width" : 640,
                        "height" : 320
                      }
                    }
                  },
                  "crids" : [ "urn:cinema:1234" ],
                  "areaOfInterest" : {
                    "lowerLeft" : {
                      "x" : 10,
                      "y" : 20
                    },
                    "upperRight" : {
                      "x" : 100,
                      "y" : 120
                    }
                  },
                  "lastModified" : 1650010800000,
                  "creationDate" : 1650010200000,
                  "pointOfInterest" : {
                    "x" : 0.275,
                    "y" : 0.35
                  },
                  "alternativeOrTitle" : "foobar"
                }""");

    }

    @Test
    @Beta
    void modelAndNormalJson() {
        assertThatJson(Jackson3Mapper.getModelAndNormalInstance().mapper(), image)
            .withoutRemarshalling()
            .isSimilarTo("""
                {
                  "type" : "LOGO",
                  "title" : "foobar",
                  "height" : 200,
                  "width" : 200,
                  "sourceSet" : {
                    "THUMBNAIL" : {
                      "url" : "https://www.vpro.nl/plaatje.jpeg",
                      "type" : "THUMBNAIL",
                      "dimension" : {
                        "width" : 640,
                        "height" : 320
                      }
                    },
                    "THUMBNAIL.WEBP" : {
                      "url" : "https://www.vpro.nl/plaatje.webp",
                      "type" : "THUMBNAIL",
                      "format" : "WEBP",
                      "dimension" : {
                        "width" : 640,
                        "height" : 320
                      }
                    }
                  },
                  "crids" : [ "urn:cinema:1234" ],
                  "areaOfInterest" : {
                    "lowerLeft" : {
                      "x" : 10,
                      "y" : 20
                    },
                    "upperRight" : {
                      "x" : 100,
                      "y" : 120
                    }
                  },
                  "lastModified" : 1650010800000,
                  "creationDate" : 1650010200000,
                  "pointOfInterest" : {
                    "x" : 0.275,
                    "y" : 0.35
                  },
                  "alternativeOrTitle" : "foobar"
                }""");

    }

    @Test
    @Beta
    void modelAndNormalJsonPicture() {
        assertThatJson(Jackson3Mapper.getModelAndNormalInstance().mapper(), image.getPicture())
            .withoutRemarshalling()
            .withoutUnmarshalling()
            .isSimilarTo("""
                {
                  "imageSrc" : "https://www.vpro.nl/plaatje.jpeg",
                  "alternative" : "foobar",
                  "imageTitle" : "foobar",
                  "width" : 200,
                  "height" : 200,
                  "sources" : [ {
                    "srcSet" : "https://www.vpro.nl/plaatje.jpeg 640w"
                  }, {
                    "type" : "image/webp",
                    "srcSet" : "https://www.vpro.nl/plaatje.webp 640w"
                  } ],
                  "pointOfInterest" : "28% 35%"
                }""");

    }



}
