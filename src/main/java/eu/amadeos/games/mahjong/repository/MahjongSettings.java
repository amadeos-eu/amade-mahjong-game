package eu.amadeos.games.mahjong.repository;

import com.google.inject.Inject;
import eu.amadeos.commons.config.AppDirectories;
import eu.amadeos.commons.config.PropertiesFile;
import eu.amadeos.games.mahjong.domain.Layout;

import java.nio.file.Path;
import java.util.Properties;

/** The layout last played and the view options, in {@code ~/.config/amadeos/mahjong/mahjong.properties}. */
public final class MahjongSettings {
    private static final String LAYOUT = "layout";
    private static final String HIGHLIGHT_FREE = "highlight-free";
    private static final String NUMBERS = "numbers";

    private final Path file;

    @Inject
    public MahjongSettings(AppDirectories directories) {
        this(directories.configFile("mahjong.properties"));
    }

    public MahjongSettings(Path file) {
        this.file = file;
    }

    /** One of {@link Layout#IDS}; the first one if nothing (or something unknown) was saved. */
    public String layout() {
        String id = PropertiesFile.load(file).getProperty(LAYOUT, Layout.IDS.getFirst());
        return Layout.IDS.contains(id) ? id : Layout.IDS.getFirst();
    }

    public void setLayout(String id) {
        set(LAYOUT, id);
    }

    /** Blocked tiles drawn darker; off at first. */
    public boolean highlightFree() {
        return Boolean.parseBoolean(PropertiesFile.load(file).getProperty(HIGHLIGHT_FREE, "false"));
    }

    public void setHighlightFree(boolean on) {
        set(HIGHLIGHT_FREE, Boolean.toString(on));
    }

    /** Small numbers and letters in the corner of the tiles; on at first. */
    public boolean numbers() {
        return Boolean.parseBoolean(PropertiesFile.load(file).getProperty(NUMBERS, "true"));
    }

    public void setNumbers(boolean on) {
        set(NUMBERS, Boolean.toString(on));
    }

    private void set(String key, String value) {
        Properties properties = PropertiesFile.load(file);
        properties.setProperty(key, value);
        PropertiesFile.store(file, properties, "amade-mahjong-game settings");
    }
}
