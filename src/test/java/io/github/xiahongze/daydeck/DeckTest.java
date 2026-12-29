package io.github.xiahongze.daydeck;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class DeckTest {
    @Test public void roundsLocationBeforeQuery() {
        assertEquals("latitude=-33.87&longitude=151.21", Position.rounded(-33.8721, 151.207));
    }
    @Test public void traceDrizzleUsesCloudCover() {
        assertEquals(0, Deck.iconCode(51, 0.03, 17));
        assertEquals(3, Deck.iconCode(51, 0.01, 95));
        assertEquals(51, Deck.iconCode(51, 0.1, 17));
        assertEquals(51, Deck.iconCode(51, -1, 17));
        assertEquals(95, Deck.iconCode(95, 0.01, 17));
    }
    @Test public void translatesWeatherCodes() {
        assertEquals("Clear", Deck.condition(0));
        assertEquals("Overcast", Deck.condition(3));
        assertEquals("Rain", Deck.condition(61));
        assertEquals("Showers", Deck.condition(82));
        assertEquals("Snow", Deck.condition(85));
        assertEquals("Thunderstorm", Deck.condition(95));
    }
}
