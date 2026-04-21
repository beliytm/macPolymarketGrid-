package com.alex.andreiev.bn.gridbot;

import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.layout.Region;
import javafx.stage.Screen;
import javafx.stage.Stage;
import lombok.extern.log4j.Log4j2;

import java.util.List;

/**
 * Снимок экранов (мониторы, DPI, масштаб) и подгонка окна под рабочую область.
 */
@Log4j2
public final class ScreenDiagnostics {

    private ScreenDiagnostics() {}

    /** Пишет в лог все {@link Screen}: границы, визуальная область, DPI, output scale. */
    public static void logAllScreens(String phase) {
        try {
            List<Screen> screens = Screen.getScreens();
            log.info("[Screen] phase={} monitorCount={}", phase, screens.size());
            int i = 0;
            for (Screen s : screens) {
                Rectangle2D b = s.getBounds();
                Rectangle2D v = s.getVisualBounds();
                boolean isPrimary = s.equals(Screen.getPrimary());
                log.info(
                    "[Screen] #{} primary={} dpi={} "
                        + "bounds(minX,minY,w,h)=({},{},{},{}) visual(minX,minY,w,h)=({},{},{},{})",
                    i,
                    isPrimary,
                    s.getDpi(),
                    b.getMinX(), b.getMinY(), b.getWidth(), b.getHeight(),
                    v.getMinX(), v.getMinY(), v.getWidth(), v.getHeight());
                i++;
            }
        } catch (Exception e) {
            log.warn("[Screen] phase={} log failed: {}", phase, e.getMessage());
        }
    }

    /**
     * Центрирует окно на основном мониторе и не даёт ему быть шире/выше визуальной области
     * (чтобы окно с двумя аккаунтами не обрезалось по краям).
     */
    public static void applyReasonableInitialBounds(Stage stage, Parent root) {
        Screen primary = Screen.getPrimary();
        if (primary == null) {
            log.warn("[Screen] applyReasonableInitialBounds: no primary screen");
            return;
        }
        Rectangle2D v = primary.getVisualBounds();
        double maxW = Math.max(640, v.getWidth() * 0.98);
        double maxH = Math.max(480, v.getHeight() * 0.94);

        double wantW = 1400;
        double wantH = 800;
        if (root instanceof Region reg) {
            double pw = reg.getPrefWidth();
            double ph = reg.getPrefHeight();
            if (pw > 0) {
                wantW = pw;
            }
            if (ph > 0) {
                wantH = ph;
            }
        }

        double w = Math.min(wantW, maxW);
        double h = Math.min(wantH, maxH);
        double x = v.getMinX() + Math.max(0, (v.getWidth() - w) / 2.0);
        double y = v.getMinY() + Math.max(0, (v.getHeight() - h) / 2.0);

        stage.setWidth(w);
        stage.setHeight(h);
        stage.setX(x);
        stage.setY(y);

        log.info(
            "[Screen] initialWindow: visual(maxW,maxH)=({},{}) want(pref)=({},{}) applied(stageWxH)=({},{}) at(x,y)=({},{})",
            v.getWidth(), v.getHeight(), wantW, wantH, w, h, x, y);
    }
}
