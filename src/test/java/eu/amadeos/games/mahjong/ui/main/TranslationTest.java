package eu.amadeos.games.mahjong.ui.main;

import eu.amadeos.commons.i18n.Language;
import eu.amadeos.commons.i18n.Messages;
import eu.amadeos.commons.i18n.Mnemonics;
import eu.amadeos.commons.i18n.TranslationCheck;
import eu.amadeos.gameengine.swing.GameTexts;
import eu.amadeos.games.mahjong.bootstrap.MahjongModule;
import eu.amadeos.games.mahjong.domain.Layout;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class TranslationTest {
    @Test
    void everyLanguageHasEveryText() {
        assertEquals(Map.of(), TranslationCheck.problems(MahjongModule.class, MahjongModule.MESSAGES));
    }

    @Test
    void everyLayoutAndLevelHasAName() {
        for (Language language : Language.values()) {
            Messages msg = Messages.load(MahjongModule.class, MahjongModule.MESSAGES, language.locale());
            for (String id : Layout.IDS) {
                assertFalse(msg.get("layout." + id).startsWith("!"), language + " " + id);
                String level = Layout.load(id).level().name().toLowerCase(Locale.ROOT);
                assertFalse(msg.get("level." + level).startsWith("!"), language + " " + level);
            }
        }
    }

    @Test
    void textsAreFormattedInTheLanguage() {
        Messages german = Messages.load(MahjongModule.class, MahjongModule.MESSAGES, Locale.GERMANY);
        assertEquals("Zeit: 2:05", german.format("status.time", 2, "05"));
        assertEquals("1 Stein übrig", german.format("status.tiles", 1));
        assertEquals("Keine offenen Paare", german.format("status.pairs", 0));
        assertEquals("Spiel 12345 · Tempel", german.format("status.game", 12345L, german.get("layout.temple")));
        assertEquals("Sie haben „Tempel“ in 95 Sekunden abgeräumt.",
                german.format("scores.won", german.get("layout.temple"), 95));
        Messages english = Messages.load(MahjongModule.class, MahjongModule.MESSAGES, Locale.ENGLISH);
        assertEquals("144 tiles left", english.format("status.tiles", 144));
        assertEquals("1 open pair", english.format("status.pairs", 1));
    }

    /** The Game menu mixes the engine's entries with the game's own; no two may share a letter. */
    @Test
    void mnemonicsAreUniqueInEachMenu() {
        Map<String, String> clashes = new HashMap<>();
        for (Language language : Language.values()) {
            Messages engine = GameTexts.load(language.locale());
            Messages game = Messages.load(MahjongModule.class, MahjongModule.MESSAGES, language.locale());
            check(language, clashes, List.of(engine.get("menu.game.new"), game.get("menu.game.restart"),
                    game.get("menu.game.layout"), engine.get("menu.game.undo"), engine.get("menu.game.redo"),
                    game.get("menu.game.hint"), game.get("menu.game.shuffle"), engine.get("menu.game.scores"),
                    engine.get("menu.game.exit")));
            check(language, clashes, List.of(game.get("menu.view.free"), game.get("menu.view.numbers")));
            check(language, clashes, List.of(engine.get("menu.game"), game.get("menu.view"), engine.get("menu.help")));
            check(language, clashes, List.of(game.get("dialog.new.number"), game.get("dialog.new.random"),
                    game.get("dialog.new.play")));
        }
        assertEquals(Map.of(), clashes);
    }

    private static void check(Language language, Map<String, String> clashes, List<String> texts) {
        Map<Character, String> seen = new HashMap<>();
        for (String text : texts) {
            Mnemonics.Text t = Mnemonics.parse(text);
            if (t.index() < 0) {
                clashes.put(language.code() + " " + text, "no mnemonic");
                continue;
            }
            String other = seen.put(Character.toLowerCase(t.text().charAt(t.index())), text);
            if (other != null) clashes.put(language.code() + " " + text, other);
        }
    }
}
