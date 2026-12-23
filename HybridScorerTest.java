package com.gatepass.rag;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Set;
import org.junit.jupiter.api.Test;

class HybridScorerTest {

    @Test
    void normalisesDatesCitiesAndFillerWords() {
        Set<String> t = HybridScorer.tokens("Flights from Bangalore to Mumbai on 5th December");
        assertThat(t).contains("bengaluru", "mumbai", "5", "dec");
        assertThat(t).doesNotContain("from", "to", "on", "flights");
    }

    @Test
    void zeroPaddedNumbersMatch() {
        assertThat(HybridScorer.tokens("2026-12-05")).contains("5", "12", "2026");
    }

    @Test
    void tomorrowBecomesARealDate() {
        Set<String> t = HybridScorer.queryTokens("any flight tomorrow?", LocalDate.of(2026, 12, 22));
        assertThat(t).contains("23", "dec", "wednesday");
    }

    @Test
    void matchingDocumentOutranksNonMatching() {
        Set<String> q = HybridScorer.queryTokens("flights from Delhi to Mumbai on 25 Dec", LocalDate.of(2026, 12, 22));
        Set<String> match = HybridScorer.tokens("Flight SK-101 from Delhi (DEL) to Mumbai (BOM). Departs Friday, 25 Dec 2026 (2026-12-25) at 08:30 IST");
        Set<String> other = HybridScorer.tokens("Flight IW-330 from Chennai (MAA) to Goa (GOI). Departs Monday, 28 Dec 2026 (2026-12-28) at 11:00 IST");
        assertThat(HybridScorer.score(null, q, null, match)).isGreaterThan(HybridScorer.score(null, q, null, other));
    }

    @Test
    void cosineOfIdenticalVectorsIsOne() {
        float[] v = {1f, 2f, 3f};
        assertThat(VectorUtils.cosine(v, v)).isEqualTo(1.0, org.assertj.core.data.Offset.offset(1e-9));
        assertThat(VectorUtils.cosine(v, new float[]{3f, 2f})).isZero();
    }

    @Test
    void vectorsSurviveByteRoundTrip() {
        float[] v = {0.25f, -1.5f, 3.75f};
        assertThat(VectorUtils.toFloats(VectorUtils.toBytes(v))).containsExactly(v);
    }
}
