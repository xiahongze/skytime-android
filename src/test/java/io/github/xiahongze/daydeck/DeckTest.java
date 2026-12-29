package io.github.xiahongze.daydeck;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class DeckTest {
    @Test public void translatesWeatherCodes() {
        assertEquals("Clear", Deck.condition(0));
        assertEquals("Overcast", Deck.condition(3));
        assertEquals("Rain", Deck.condition(61));
        assertEquals("Showers", Deck.condition(82));
        assertEquals("Snow", Deck.condition(85));
        assertEquals("Thunderstorm", Deck.condition(95));
    }
}
