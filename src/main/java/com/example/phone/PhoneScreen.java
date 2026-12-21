package com.example.phone;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The phone. Drawn as a panel in the bottom-right corner of the screen,
 * which is where a phone held in the right hand sits on screen.
 * The game keeps running behind it (shouldPause = false).
 */
public class PhoneScreen extends Screen {

    // ---- layout ----
    private static final int W = 220, H = 430;
    private static final int BEZEL = 8;
    // height of the content area under the status bar
    private static final int CH = H - BEZEL * 2 - 12 - 12;

    // ---- customisation ----
    private static final int[][] WALLPAPERS = {
            {0xFF1B2A4A, 0xFF0B1020}, // night blue
            {0xFFFF8A65, 0xFF6A1B9A}, // sunset
            {0xFF2E7D32, 0xFF0A2010}, // forest
            {0xFF263238, 0xFF000000}, // graphite
            {0xFFF48FB1, 0xFF4A148C}, // pink dusk
    };
    private static final String[] WALLPAPER_NAMES = {"Night", "Sunset", "Forest", "Graphite", "Pink dusk"};
    private static final int[] CASE_COLOURS = {0xFF202020, 0xFFEEEEEE, 0xFF1E88E5, 0xFFE53935, 0xFF43A047, 0xFFFFB300};
    private static final String[] CASE_NAMES = {"Black", "White", "Blue", "Red", "Green", "Gold"};

    private int wallpaper = 0;
    private int caseColour = 0;

    // ---- navigation ----
    private enum App { HOME, CALC, SNAKE, FLAPPY, CHESS, MESSAGES, CALLS, SETTINGS }
    private App app = App.HOME;
    private final String[] APP_NAMES = {"Calc", "Snake", "Flappy", "Chess", "Messages", "Calls", "Settings"};
    private final App[] APP_ORDER = {App.CALC, App.SNAKE, App.FLAPPY, App.CHESS, App.MESSAGES, App.CALLS, App.SETTINGS};

    private final Random rng = new Random();
    private long lastFrame = System.currentTimeMillis();

    // ---- calculator ----
    private String calcDisplay = "0";
    private double calcAcc = 0;
    private char calcOp = 0;
    private boolean calcNewEntry = true;

    // ---- snake ----
    private final List<int[]> snake = new ArrayList<>();
    private int[] food = {5, 5};
    private int snakeDir = 1; // 0 up, 1 right, 2 down, 3 left
    private int snakeScore = 0;
    private boolean snakeDead = false;
    private long snakeNext = 0;
    private static final int GRID = 12, CELL = 12;

    // ---- flappy ----
    private double birdY = 120, birdVel = 0;
    private final List<double[]> pipes = new ArrayList<>(); // x, gapY
    private int flappyScore = 0;
    private boolean flappyDead = true;
    private static final int PLAY_W = 190, PLAY_H = 270;

    // ---- chess ----
    private final Chess chess = new Chess();

    // ---- fake messages / calls ----
    private static final String[][] THREADS = {
            {"Mum", "are you eating?", "yes mum", "good, call me later"},
            {"Jake", "did you see the new update", "not yet", "its wild, check the spawn"},
            {"Work", "shift moved to 6pm", "ok", "thanks"},
    };
    private int openThread = -1;
    private String draft = "";
    private final List<String> extraLines = new ArrayList<>();

    private static final String[] FAKE_CALLERS = {"Mum", "Jake", "Unknown number", "Pizza Place", "Nan"};
    private int callerIdx = 0;
    private long callStart = 0;
    private boolean inCall = false;

    public PhoneScreen() {
        super(Text.literal("Phone"));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    // =====================================================================
    // Rendering
    // =====================================================================

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        float dt = Math.min(0.05f, (now - lastFrame) / 1000f);
        lastFrame = now;
        updateGames(now, dt);

        int x0 = width - W - 16;           // right-hand side of the screen
        int y0 = (height - H) / 2;         // vertically centred

        // case
        ctx.fill(x0, y0, x0 + W, y0 + H, CASE_COLOURS[caseColour]);
        int sx = x0 + BEZEL, sy = y0 + BEZEL + 6;
        int sw = W - BEZEL * 2, sh = H - BEZEL * 2 - 12;
        // screen wallpaper (vertical gradient in bands)
        int top = WALLPAPERS[wallpaper][0], bot = WALLPAPERS[wallpaper][1];
        for (int i = 0; i < sh; i++) {
            float t = i / (float) sh;
            ctx.fill(sx, sy + i, sx + sw, sy + i + 1, lerp(top, bot, t));
        }
        // status bar
        ctx.fill(sx, sy, sx + sw, sy + 10, 0x55000000);
        ctx.drawText(textRenderer, "12:00", sx + 4, sy + 1, 0xFFFFFFFF, false);

        int cx = sx, cy = sy + 12, cw = sw, ch = sh - 12;
        switch (app) {
            case HOME -> drawHome(ctx, cx, cy, cw, ch, mouseX, mouseY);
            case CALC -> drawCalc(ctx, cx, cy, cw, ch);
            case SNAKE -> drawSnake(ctx, cx, cy, cw, ch);
            case FLAPPY -> drawFlappy(ctx, cx, cy, cw, ch);
            case CHESS -> chess.draw(ctx, textRenderer, cx, cy, cw, ch, now);
            case MESSAGES -> drawMessages(ctx, cx, cy, cw, ch);
            case CALLS -> drawCalls(ctx, cx, cy, cw, ch);
            case SETTINGS -> drawSettings(ctx, cx, cy, cw, ch);
        }

        // home bar
        if (app != App.HOME) {
            ctx.fill(x0 + W / 2 - 22, y0 + H - 6, x0 + W / 2 + 22, y0 + H - 4, 0xAAFFFFFF);
        }
    }

    private void drawHome(DrawContext ctx, int x, int y, int w, int h, int mx, int my) {
        ctx.drawText(textRenderer, "Hand Phone", x + 6, y + 6, 0xFFFFFFFF, true);
        int col = 0, row = 0;
        for (int i = 0; i < APP_NAMES.length; i++) {
            int ax = x + 6 + col * 70, ay = y + 26 + row * 74;
            ctx.fill(ax, ay, ax + 52, ay + 52, 0xCC222244);
            ctx.fill(ax + 2, ay + 2, ax + 50, ay + 50, colourFor(APP_ORDER[i]));
            ctx.drawText(textRenderer, APP_NAMES[i].substring(0, 1), ax + 22, ay + 18, 0xFFFFFFFF, true);
            ctx.drawCenteredTextWithShadow(textRenderer, APP_NAMES[i], ax + 26, ay + 56, 0xFFFFFFFF);
            col++;
            if (col == 3) { col = 0; row++; }
        }
    }

    private int colourFor(App a) {
        return switch (a) {
            case CALC -> 0xFF607D8B;
            case SNAKE -> 0xFF43A047;
            case FLAPPY -> 0xFFFFB300;
            case CHESS -> 0xFF8D6E63;
            case MESSAGES -> 0xFF1E88E5;
            case CALLS -> 0xFF00C853;
            case SETTINGS -> 0xFF757575;
            default -> 0xFF000000;
        };
    }

    private void drawBackBar(DrawContext ctx, int x, int y, int w, String title) {
        ctx.fill(x, y, x + w, y + 14, 0x66000000);
        ctx.drawText(textRenderer, "< " + title, x + 4, y + 3, 0xFFFFFFFF, false);
    }

    // ---- calculator ----
    private static final String[] CALC_KEYS = {
            "7", "8", "9", "/",
            "4", "5", "6", "*",
            "1", "2", "3", "-",
            "0", ".", "=", "+",
            "C"
    };

    private void drawCalc(DrawContext ctx, int x, int y, int w, int h) {
        drawBackBar(ctx, x, y, w, "Calculator");
        ctx.fill(x + 4, y + 18, x + w - 4, y + 42, 0xFF000000);
        ctx.drawText(textRenderer, trim(calcDisplay, 16), x + 8, y + 27, 0xFFFFFFFF, false);
        int bw = (w - 8) / 4, bh = 22;
        for (int i = 0; i < CALC_KEYS.length; i++) {
            int bx = x + 4 + (i % 4) * bw, by = y + 46 + (i / 4) * (bh + 3);
            ctx.fill(bx, by, bx + bw - 3, by + bh, isOp(CALC_KEYS[i]) ? 0xFFFF9800 : 0xFF424242);
            ctx.drawCenteredTextWithShadow(textRenderer, CALC_KEYS[i], bx + (bw - 3) / 2, by + 7, 0xFFFFFFFF);
        }
    }

    private static boolean isOp(String k) {
        return k.equals("+") || k.equals("-") || k.equals("*") || k.equals("/") || k.equals("=");
    }

    private void calcPress(String k) {
        if (k.equals("C")) {
            calcDisplay = "0"; calcAcc = 0; calcOp = 0; calcNewEntry = true;
        } else if (k.matches("[0-9.]")) {
            if (calcNewEntry) { calcDisplay = k.equals(".") ? "0." : k; calcNewEntry = false; }
            else if (!(k.equals(".") && calcDisplay.contains("."))) calcDisplay += k;
        } else { // operator or =
            double cur = Double.parseDouble(calcDisplay);
            if (calcOp != 0) cur = apply(calcAcc, cur, calcOp);
            if (k.equals("=")) {
                calcDisplay = fmt(cur); calcOp = 0; calcAcc = 0;
            } else {
                calcAcc = cur; calcOp = k.charAt(0); calcNewEntry = true;
                calcDisplay = fmt(cur);
            }
        }
    }

    private static double apply(double a, double b, char op) {
        return switch (op) {
            case '+' -> a + b;
            case '-' -> a - b;
            case '*' -> a * b;
            case '/' -> b == 0 ? 0 : a / b;
            default -> b;
        };
    }

    private static String fmt(double d) {
        if (d == Math.floor(d) && Math.abs(d) < 1e12) return String.valueOf((long) d);
        return String.format("%.6f", d).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    // ---- snake ----
    private void resetSnake() {
        snake.clear();
        snake.add(new int[]{6, 6});
        snake.add(new int[]{5, 6});
        snake.add(new int[]{4, 6});
        snakeDir = 1; snakeScore = 0; snakeDead = false;
        placeFood();
        snakeNext = System.currentTimeMillis() + 180;
    }

    private void placeFood() {
        do {
            food = new int[]{rng.nextInt(GRID), rng.nextInt(GRID)};
        } while (snakeOn(food[0], food[1]));
    }

    private boolean snakeOn(int x, int y) {
        for (int[] s : snake) if (s[0] == x && s[1] == y) return true;
        return false;
    }

    private void stepSnake() {
        int[] head = snake.get(0);
        int nx = head[0] + (snakeDir == 1 ? 1 : snakeDir == 3 ? -1 : 0);
        int ny = head[1] + (snakeDir == 2 ? 1 : snakeDir == 0 ? -1 : 0);
        if (nx < 0 || ny < 0 || nx >= GRID || ny >= GRID || snakeOn(nx, ny)) {
            snakeDead = true; return;
        }
        snake.add(0, new int[]{nx, ny});
        if (nx == food[0] && ny == food[1]) { snakeScore++; placeFood(); }
        else snake.remove(snake.size() - 1);
    }

    private void drawSnake(DrawContext ctx, int x, int y, int w, int h) {
        drawBackBar(ctx, x, y, w, "Snake  " + snakeScore);
        int ox = x + (w - GRID * CELL) / 2, oy = y + 20;
        ctx.fill(ox, oy, ox + GRID * CELL, oy + GRID * CELL, 0xFF101810);
        ctx.fill(ox + food[0] * CELL + 1, oy + food[1] * CELL + 1, ox + food[0] * CELL + CELL - 1, oy + food[1] * CELL + CELL - 1, 0xFFFF5252);
        for (int[] s : snake) {
            ctx.fill(ox + s[0] * CELL + 1, oy + s[1] * CELL + 1, ox + s[0] * CELL + CELL - 1, oy + s[1] * CELL + CELL - 1, 0xFF66BB6A);
        }
        // d-pad
        int bx = x + w / 2 - 14, by = oy + GRID * CELL + 6;
        dpad(ctx, bx, by, "^"); dpad(ctx, bx - 14, by + 12, "<"); dpad(ctx, bx + 14, by + 12, ">"); dpad(ctx, bx, by + 24, "v");
        if (snakeDead) ctx.drawCenteredTextWithShadow(textRenderer, "Game over - tap R", x + w / 2, oy + 40, 0xFFFFFFFF);
    }

    private void dpad(DrawContext ctx, int x, int y, String s) {
        ctx.fill(x, y, x + 12, y + 10, 0xFF424242);
        ctx.drawCenteredTextWithShadow(textRenderer, s, x + 6, y + 1, 0xFFFFFFFF);
    }

    // ---- flappy ----
    private void resetFlappy() {
        birdY = PLAY_H / 2.0; birdVel = 0; pipes.clear();
        flappyScore = 0; flappyDead = false;
        pipes.add(new double[]{PLAY_W + 20, 50 + rng.nextInt(70)});
    }

    private void stepFlappy(float dt) {
        birdVel += 420 * dt;
        birdY += birdVel * dt;
        for (double[] p : pipes) p[0] -= 60 * dt;
        if (!pipes.isEmpty() && pipes.get(0)[0] < -20) pipes.remove(0);
        if (pipes.isEmpty() || pipes.get(pipes.size() - 1)[0] < PLAY_W - 70) {
            pipes.add(new double[]{PLAY_W + 10, 40 + rng.nextInt(90)});
        }
        for (double[] p : pipes) {
            if (Math.abs(p[0] - 30) < 1) flappyScore++;
            boolean inX = p[0] < 42 && p[0] + 16 > 28;
            if (inX && (birdY < p[1] || birdY > p[1] + 50)) flappyDead = true;
        }
        if (birdY < 0 || birdY > PLAY_H) flappyDead = true;
        if (flappyDead) birdY = Math.min(birdY, PLAY_H);
    }

    private void drawFlappy(DrawContext ctx, int x, int y, int w, int h) {
        drawBackBar(ctx, x, y, w, "Flappy  " + flappyScore);
        int ox = x + (w - PLAY_W) / 2, oy = y + 20;
        ctx.fill(ox, oy, ox + PLAY_W, oy + PLAY_H, 0xFF4FC3F7);
        for (double[] p : pipes) {
            int px = ox + (int) p[0];
            ctx.fill(px, oy, px + 16, oy + (int) p[1], 0xFF2E7D32);
            ctx.fill(px, oy + (int) p[1] + 50, px + 16, oy + PLAY_H, 0xFF2E7D32);
        }
        ctx.fill(ox + 24, oy + (int) birdY, ox + 36, oy + (int) birdY + 10, 0xFFFFEB3B);
        if (flappyDead) ctx.drawCenteredTextWithShadow(textRenderer, "Tap to start", ox + PLAY_W / 2, oy + 80, 0xFFFFFFFF);
    }

    // ---- messages ----
    private void drawMessages(DrawContext ctx, int x, int y, int w, int h) {
        if (openThread < 0) {
            drawBackBar(ctx, x, y, w, "Messages");
            for (int i = 0; i < THREADS.length; i++) {
                int ty = y + 20 + i * 26;
                ctx.fill(x + 4, ty, x + w - 4, ty + 22, 0x66000000);
                ctx.drawText(textRenderer, THREADS[i][0], x + 8, ty + 3, 0xFFFFFFFF, false);
                ctx.drawText(textRenderer, trim(THREADS[i][1], 20), x + 8, ty + 12, 0xFFBBBBBB, false);
            }
            return;
        }
        drawBackBar(ctx, x, y, w, THREADS[openThread][0]);
        List<String> lines = new ArrayList<>();
        for (int i = 1; i < THREADS[openThread].length; i++) lines.add(THREADS[openThread][i]);
        lines.addAll(extraLines);
        int ly = y + h - 40;
        for (int i = lines.size() - 1; i >= 0 && ly > y + 18; i--, ly -= 14) {
            boolean mine = (lines.size() - 1 - i) % 2 == 0 && i >= 0;
            String t = trim(lines.get(i), 22);
            int tw = textRenderer.getWidth(t) + 8;
            int bx = mine ? x + w - tw - 4 : x + 4;
            ctx.fill(bx, ly, bx + tw, ly + 12, mine ? 0xFF1E88E5 : 0xFF424242);
            ctx.drawText(textRenderer, t, bx + 4, ly + 2, 0xFFFFFFFF, false);
        }
        ctx.fill(x + 4, y + h - 22, x + w - 30, y + h - 6, 0xFF212121);
        ctx.drawText(textRenderer, trim(draft.isEmpty() ? "type..." : draft, 22), x + 8, y + h - 16,
                draft.isEmpty() ? 0xFF777777 : 0xFFFFFFFF, false);
        ctx.fill(x + w - 28, y + h - 22, x + w - 4, y + h - 6, 0xFF1E88E5);
        ctx.drawText(textRenderer, ">", x + w - 19, y + h - 16, 0xFFFFFFFF, false);
    }

    // ---- fake calls ----
    private void drawCalls(DrawContext ctx, int x, int y, int w, int h) {
        drawBackBar(ctx, x, y, w, "Calls");
        if (!inCall) {
            ctx.drawCenteredTextWithShadow(textRenderer, FAKE_CALLERS[callerIdx], x + w / 2, y + 40, 0xFFFFFFFF);
            ctx.drawCenteredTextWithShadow(textRenderer, "tap to ring", x + w / 2, y + 52, 0xFFBBBBBB);
            ctx.fill(x + w / 2 - 30, y + 70, x + w / 2 + 30, y + 90, 0xFF43A047);
            ctx.drawCenteredTextWithShadow(textRenderer, "Call", x + w / 2, y + 77, 0xFFFFFFFF);
            ctx.fill(x + 10, y + 110, x + w - 10, y + 124, 0xFF424242);
            ctx.drawCenteredTextWithShadow(textRenderer, "next contact", x + w / 2, y + 113, 0xFFFFFFFF);
        } else {
            long secs = (System.currentTimeMillis() - callStart) / 1000;
            ctx.drawCenteredTextWithShadow(textRenderer, FAKE_CALLERS[callerIdx], x + w / 2, y + 40, 0xFFFFFFFF);
            ctx.drawCenteredTextWithShadow(textRenderer, String.format("%d:%02d", secs / 60, secs % 60), x + w / 2, y + 52, 0xFFBBBBBB);
            ctx.fill(x + w / 2 - 30, y + 70, x + w / 2 + 30, y + 90, 0xFFE53935);
            ctx.drawCenteredTextWithShadow(textRenderer, "End", x + w / 2, y + 77, 0xFFFFFFFF);
        }
    }

    // ---- settings (wallpapers + cases) ----
    private void drawSettings(DrawContext ctx, int x, int y, int w, int h) {
        drawBackBar(ctx, x, y, w, "Settings");
        ctx.drawText(textRenderer, "Wallpaper: " + WALLPAPER_NAMES[wallpaper], x + 6, y + 24, 0xFFFFFFFF, false);
        ctx.fill(x + 6, y + 36, x + w - 6, y + 52, 0xFF424242);
        ctx.drawCenteredTextWithShadow(textRenderer, "tap to change", x + w / 2, y + 41, 0xFFFFFFFF);
        ctx.drawText(textRenderer, "Case: " + CASE_NAMES[caseColour], x + 6, y + 64, 0xFFFFFFFF, false);
        ctx.fill(x + 6, y + 76, x + w - 6, y + 92, 0xFF424242);
        ctx.drawCenteredTextWithShadow(textRenderer, "tap to change", x + w / 2, y + 81, 0xFFFFFFFF);

        // chess bot ELO
        ctx.drawText(textRenderer, "Chess bot ELO: " + Chess.botElo, x + 6, y + 104, 0xFFFFFFFF, false);
        ctx.fill(x + 6, y + 118, x + 40, y + 134, 0xFF424242);
        ctx.drawCenteredTextWithShadow(textRenderer, "- 100", x + 23, y + 123, 0xFFFFFFFF);
        ctx.fill(x + w - 40, y + 118, x + w - 6, y + 134, 0xFF424242);
        ctx.drawCenteredTextWithShadow(textRenderer, "+ 100", x + w - 23, y + 123, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer,
                "400 = beginner, 1200 = club, 2000+ = strong", x + w / 2, y + 140, 0xFFBBBBBB);
    }

    // =====================================================================
    // Game loop
    // =====================================================================

    private void updateGames(long now, float dt) {
        if (app == App.SNAKE && !snakeDead && snake.size() > 0 && now >= snakeNext) {
            stepSnake();
            snakeNext = now + Math.max(70, 180 - snakeScore * 6);
        }
        if (app == App.FLAPPY && !flappyDead) stepFlappy(dt);
    }

    // =====================================================================
    // Input
    // =====================================================================

    @Override
    public boolean mouseClicked(net.minecraft.client.gui.Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int x0 = width - W - 16, y0 = (height - H) / 2;
        int sx = x0 + BEZEL, sy = y0 + BEZEL + 6;
        int sw = W - BEZEL * 2;
        int cx = sx, cy = sy + 12, cw = sw;
        if (!inside(mx, my, sx, sy, sw, H - BEZEL * 2 - 12) && !inside(mx, my, x0, y0, W, H)) {
            return super.mouseClicked(click, doubled);
        }
        // home-bar / back bar
        if (inside(mx, my, cx, cy, cw, 14) && app != App.HOME) {
            app = App.HOME; return true;
        }
        switch (app) {
            case HOME -> {
                for (int i = 0; i < APP_NAMES.length; i++) {
                    int col = i % 3, row = i / 3;
                    int ax = cx + 6 + col * 70, ay = cy + 26 + row * 74;
                    if (inside(mx, my, ax, ay, 52, 52)) {
                        app = APP_ORDER[i];
                        if (app == App.SNAKE) resetSnake();
                        if (app == App.FLAPPY) resetFlappy();
                        if (app == App.MESSAGES) openThread = -1;
                        if (app == App.CALLS) inCall = false;
                        return true;
                    }
                }
            }
            case CALC -> {
                int bw = (cw - 8) / 4, bh = 22;
                for (int i = 0; i < CALC_KEYS.length; i++) {
                    int bx = cx + 4 + (i % 4) * bw, by = cy + 46 + (i / 4) * (bh + 3);
                    if (inside(mx, my, bx, by, bw - 3, bh)) { calcPress(CALC_KEYS[i]); return true; }
                }
            }
            case SNAKE -> {
                int ox = cx + (cw - GRID * CELL) / 2;
                int bx = cx + cw / 2 - 14, by = cy + 20 + GRID * CELL + 6;
                if (snakeDead && inside(mx, my, cx, cy + 40, cw, 20)) { resetSnake(); return true; }
                if (inside(mx, my, bx, by, 12, 10) && snakeDir != 2) snakeDir = 0;
                else if (inside(mx, my, bx - 14, by + 12, 12, 10) && snakeDir != 1) snakeDir = 3;
                else if (inside(mx, my, bx + 14, by + 12, 12, 10) && snakeDir != 3) snakeDir = 1;
                else if (inside(mx, my, bx, by + 24, 12, 10) && snakeDir != 0) snakeDir = 2;
                return true;
            }
            case FLAPPY -> {
                if (flappyDead) resetFlappy(); else birdVel = -150;
                return true;
            }
            case CHESS -> {
                chess.click(mx - cx, my - cy, cw);
                return true;
            }
            case MESSAGES -> {
                if (openThread < 0) {
                    for (int i = 0; i < THREADS.length; i++) {
                        if (inside(mx, my, cx + 4, cy + 20 + i * 26, cw - 8, 22)) { openThread = i; draft = ""; return true; }
                    }
                } else if (inside(mx, my, cx + cw - 28, cy + CH - 22, 24, 16) && !draft.isEmpty()) {
                    extraLines.add(draft); draft = "";
                    return true;
                }
            }
            case CALLS -> {
                if (!inCall) {
                    if (inside(mx, my, cx + cw / 2 - 30, cy + 70, 60, 20)) { inCall = true; callStart = System.currentTimeMillis(); return true; }
                    if (inside(mx, my, cx + 10, cy + 110, cw - 20, 14)) { callerIdx = (callerIdx + 1) % FAKE_CALLERS.length; return true; }
                } else if (inside(mx, my, cx + cw / 2 - 30, cy + 70, 60, 20)) {
                    inCall = false; return true;
                }
            }
            case SETTINGS -> {
                if (inside(mx, my, cx + 6, cy + 36, cw - 12, 16)) { wallpaper = (wallpaper + 1) % WALLPAPERS.length; return true; }
                if (inside(mx, my, cx + 6, cy + 76, cw - 12, 16)) { caseColour = (caseColour + 1) % CASE_COLOURS.length; return true; }
                if (inside(mx, my, cx + 6, cy + 118, 34, 16)) { Chess.changeElo(-Chess.ELO_STEP); return true; }
                if (inside(mx, my, cx + cw - 40, cy + 118, 34, 16)) { Chess.changeElo(Chess.ELO_STEP); return true; }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean charTyped(net.minecraft.client.input.CharInput input) {
        if (app == App.MESSAGES && openThread >= 0) {
            String s = new String(Character.toChars(input.codepoint()));
            if (draft.length() < 60) draft += s;
            return true;
        }
        if (app == App.CALC) {
            String s = new String(Character.toChars(input.codepoint()));
            if (s.matches("[0-9.+\\-*/=]")) { calcPress(s); return true; }
        }
        return super.charTyped(input);
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyInput input) {
        int key = input.key();
        if (app == App.MESSAGES && openThread >= 0) {
            if (key == 259 && !draft.isEmpty()) { draft = draft.substring(0, draft.length() - 1); return true; }
            if (key == 257 && !draft.isEmpty()) { extraLines.add(draft); draft = ""; return true; }
        }
        if (app == App.CALC) {
            if (key == 259) { calcDisplay = calcDisplay.length() > 1 ? calcDisplay.substring(0, calcDisplay.length() - 1) : "0"; return true; }
            if (key == 257) { calcPress("="); return true; }
        }
        if (app == App.SNAKE) {
            if (key == 265 && snakeDir != 2) snakeDir = 0;
            if (key == 264 && snakeDir != 0) snakeDir = 2;
            if (key == 263 && snakeDir != 1) snakeDir = 3;
            if (key == 262 && snakeDir != 3) snakeDir = 1;
            if (key == 82 && snakeDead) resetSnake();
        }
        if (app == App.FLAPPY && (key == 32 || key == 265)) {
            if (flappyDead) resetFlappy(); else birdVel = -150;
            return true;
        }
        if (key == 256) { // Esc closes the phone
            if (app != App.HOME) { app = App.HOME; return true; }
        }
        return super.keyPressed(input);
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static String trim(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }

    private static int lerp(int a, int b, float t) {
        int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        int r = (int) (ar + (br - ar) * t), g = (int) (ag + (bg - ag) * t), bl = (int) (ab + (bb - ab) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }
}
