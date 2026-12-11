package eu.amadeos.games.mahjong.bootstrap;

import eu.amadeos.commons.app.AmadeApplication;
import eu.amadeos.commons.app.AppInfo;
import eu.amadeos.games.mahjong.ui.main.MahjongPresenter;
import eu.amadeos.games.mahjong.ui.main.MahjongWindow;

import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public final class AmadeMahjongApplication {
    public static final AppInfo APP = new AppInfo("amade-mahjong-game", "Mahjong", "mahjong");

    private AmadeMahjongApplication() {
    }

    /** The version from the jar's manifest; "dev" when run from the IDE. */
    public static String version() {
        String version = AmadeMahjongApplication.class.getPackage().getImplementationVersion();
        return version == null ? "dev" : version;
    }

    public static void main(String[] args) {
        AmadeApplication.launch(APP, injector -> {
            MahjongWindow window = injector.getInstance(MahjongWindow.class);
            MahjongPresenter presenter = injector.getInstance(MahjongPresenter.class);
            window.bind(presenter);
            presenter.start();
            window.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosed(WindowEvent e) {
                    System.exit(0);
                }
            });
            window.setLocationByPlatform(true);
            window.setVisible(true);
        }, new MahjongModule());
    }
}
