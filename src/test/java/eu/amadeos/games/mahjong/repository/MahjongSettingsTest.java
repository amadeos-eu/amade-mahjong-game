package eu.amadeos.games.mahjong.repository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MahjongSettingsTest {
    @TempDir
    Path dir;

    @Test
    void defaultsThenAsChosen() {
        Path file = dir.resolve("mahjong.properties");
        MahjongSettings s = new MahjongSettings(file);
        assertEquals("temple", s.layout());
        assertFalse(s.highlightFree());
        assertTrue(s.numbers());
        s.setLayout("bridge");
        s.setHighlightFree(true);
        s.setNumbers(false);
        MahjongSettings again = new MahjongSettings(file);
        assertEquals("bridge", again.layout());
        assertTrue(again.highlightFree());
        assertFalse(again.numbers());
    }

    @Test
    void anUnknownLayoutFallsBackToTheFirst() {
        MahjongSettings s = new MahjongSettings(dir.resolve("m.properties"));
        s.setLayout("gone");
        assertEquals("temple", s.layout());
    }
}
