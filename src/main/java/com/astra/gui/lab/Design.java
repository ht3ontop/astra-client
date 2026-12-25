package com.astra.gui.lab;

import java.util.List;
import java.util.function.Consumer;

/** Look and measurements of one menu design. Lengths are pixels on a 1920 x 1080 screen, colors are ARGB. */
public final class Design {
    public enum SwitchStyle { FILLED, OUTLINE, SQUARE }

    public final String name;
    public String font = "inter";

    // measurements
    public float marginX = 104, windowRadius = 34, windowPad = 14, panelGap = 12, panelRadius = 24;
    public float navHeight = 78, navItemHeight = 46, navIcon = 17, navText = 17, navGap = 6, navRadius = 16;
    public float contentPad = 34, titleText = 32, rowHeight = 54, rowRadius = 18, categoryText = 16, categoryIcon = 17;
    public float cardHeight = 96, cardGap = 14, cardRadius = 20, cardPad = 20, cardText = 18, well = 54, wellRadius = 15, cardIcon = 24;
    public float iconStroke = 1.7f, switchW = 46, switchH = 26;
    public SwitchStyle switchStyle = SwitchStyle.FILLED;
    public boolean showCategory; // small second line under the card title

    // colors: x and xLow are the top and bottom color of a soft vertical gradient
    public int backdrop = 0x66000000;
    public int window, windowLow, windowLine, windowLineLow;
    public int panel, panelLow, panelLine, panelLineLow;
    public int control, controlLine; // category bar, search, sort and round buttons
    public int selected, selectedLow, selectedLine, selectedText;
    public int card, cardLow, cardLine, cardLineLow, cardHover;
    public int cardOn, cardOnLow, cardOnLine; // 0 = same as a card that is off
    public int wellFill, wellLine, wellIcon, wellOn, wellOnIcon;
    public int text, muted;
    public int trackOff, trackOn, knobOff, knobOn, accent;
    public int shadow = 0x66000000, softShadow = 0x40000000;
    public boolean seeThrough; // panels are translucent: shadows must not show through them

    private Design(String name, Consumer<Design> setup) {
        this.name = name;
        setup.accept(this);
    }

    /** A copy of this design (every field), to change a few colors of. */
    private Design(Design base) {
        this.name = base.name;
        for (java.lang.reflect.Field f : Design.class.getDeclaredFields()) {
            int mod = f.getModifiers();
            if (java.lang.reflect.Modifier.isStatic(mod) || java.lang.reflect.Modifier.isFinal(mod)) {
                continue;
            }
            try {
                f.set(this, f.get(base));
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    /**
     * This design in the accent color picked in Design (accent, theme, style or rank color): switches that are on,
     * the logo, the selected entry's rim and the marks. Everything else keeps the Glass / Graphite look.
     */
    public Design withAccent(int argb) {
        int a = 0xFF000000 | argb;
        Design d = new Design(this);
        d.accent = a;
        d.trackOn = a;
        d.knobOn = Lab.luma(a) > 0.6F ? 0xFF101014 : 0xFFFFFFFF;
        d.wellOn = this.seeThrough ? Lab.fade(a, 0.2F) : Lab.mix(this.wellFill, a, 0.28F);
        d.wellOnIcon = Lab.mix(a, 0xFFFFFFFF, 0.35F);
        d.selectedLine = Lab.mix(this.selectedLine, a, 0.55F);
        return d;
    }

    public static final List<Design> ALL = List.of(
        new Design("Graphite", d -> {
            d.window = 0xFF101012; d.windowLow = 0xFF0B0B0D; d.windowLine = 0xFF2E2E33; d.windowLineLow = 0xFF1E1E22;
            d.panel = 0xFF18181B; d.panelLow = 0xFF151518; d.panelLine = 0xFF29292E; d.panelLineLow = 0xFF222226;
            d.control = 0xFF1F1F23; d.controlLine = 0xFF2D2D33;
            d.selected = 0xFF36363D; d.selectedLow = 0xFF2E2E34; d.selectedLine = 0xFF484851; d.selectedText = 0xFFFFFFFF;
            d.card = 0xFF202024; d.cardLow = 0xFF1D1D21; d.cardLine = 0xFF303036; d.cardLineLow = 0xFF29292E; d.cardHover = 0xFF27272C;
            d.wellFill = 0xFF2A2A30; d.wellLine = 0xFF3A3A42; d.wellIcon = 0xFFC9C9D1; d.wellOn = 0xFF2A2A30; d.wellOnIcon = 0xFFFFFFFF;
            d.text = 0xFFF1F1F4; d.muted = 0xFF9C9CA6;
            d.trackOff = 0xFF34343B; d.trackOn = 0xFFEDEDF2; d.knobOff = 0xFF8E8E99; d.knobOn = 0xFF18181B; d.accent = 0xFFEDEDF2;
        }),
        new Design("Glass", d -> {
            d.font = "manrope"; d.seeThrough = true; d.backdrop = 0x24060A14;
            d.windowRadius = 40; d.panelRadius = 28; d.navRadius = 23; d.rowRadius = 27; d.cardRadius = 24; d.wellRadius = 27;
            d.window = 0x700C1220; d.windowLow = 0x86080C18; d.windowLine = 0x66FFFFFF; d.windowLineLow = 0x1EFFFFFF;
            d.panel = 0x3A0A1020; d.panelLow = 0x4A0A1020; d.panelLine = 0x2EFFFFFF; d.panelLineLow = 0x12FFFFFF;
            d.control = 0x1AFFFFFF; d.controlLine = 0x26FFFFFF;
            d.selected = 0x4CFFFFFF; d.selectedLow = 0x2EFFFFFF; d.selectedLine = 0x66FFFFFF; d.selectedText = 0xFFFFFFFF;
            d.card = 0x20FFFFFF; d.cardLow = 0x12FFFFFF; d.cardLine = 0x40FFFFFF; d.cardLineLow = 0x14FFFFFF; d.cardHover = 0x30FFFFFF;
            d.wellFill = 0x1CFFFFFF; d.wellLine = 0x26FFFFFF; d.wellIcon = 0xFFDCE6F5; d.wellOn = 0x338FE4FF; d.wellOnIcon = 0xFFA9ECFF;
            d.text = 0xFFF7FAFF; d.muted = 0xFFBCC8DC;
            d.trackOff = 0x2EFFFFFF; d.trackOn = 0xFF7ADCFA; d.knobOff = 0xFFD5DEEC; d.knobOn = 0xFF07222D; d.accent = 0xFF8FE4FF;
            d.shadow = 0x70000000; d.softShadow = 0x26000000;
        }));
}
