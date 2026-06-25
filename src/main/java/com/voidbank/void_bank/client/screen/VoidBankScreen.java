package com.voidbank.void_bank.client.screen;

import com.voidbank.void_bank.VoidBank;
import com.voidbank.void_bank.attachment.ModAttachments;
import com.voidbank.void_bank.bank.DifficultyScorer;
import com.voidbank.void_bank.bank.InterestCalculator;
import com.voidbank.void_bank.bank.SurvivalDetector;
import com.voidbank.void_bank.client.theme.CreateColors;
import com.voidbank.void_bank.client.theme.CreateWidgets;
import com.voidbank.void_bank.client.util.SmoothScroller;
import com.voidbank.void_bank.client.util.FormatUtil;
import com.voidbank.void_bank.client.widget.OverlayWidget;
import com.voidbank.void_bank.data.DenylistConfig;
import com.voidbank.void_bank.data.LoanRecord;
import com.voidbank.void_bank.data.VoidBankConfig;
import com.voidbank.void_bank.network.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.*;

public class VoidBankScreen extends Screen {
    private static final int WIDTH = 310, HEIGHT = 244;
    private static final int TAB_Y = 14, TAB_H = 16, CONTENT_Y = 34;
    private static final int ITEMS_PER_PAGE = 5, ITEM_ROW_H = 18, DEBT_ROW_H = 50;
    private static final String[] LOADING_FRAMES = {"|", "/", "-", "\\"};
    private static final int SPLIT = 3; // 1/3

    private enum Tab { DEBTS, BORROW, HISTORY, DEBUG }
    private Tab currentTab = Tab.DEBTS;
    private int leftPos, topPos;
    private final SmoothScroller borrowScroll = new SmoothScroller(0.3f);
    private final SmoothScroller debtScroll = new SmoothScroller(0.3f);

    private EditBox searchBox;
    private String lastQuery = "";
    private List<ItemStack> displayedItems = new ArrayList<>();
    private ItemStack selectedItem = ItemStack.EMPTY;
    private boolean isAnalyzing;
    private ItemStack analysisTarget = ItemStack.EMPTY;
    private double selectedDS;
    private int borrowQuantity = 1, borrowMax;
    private int borrowDays = VoidBankConfig.INSTANCE.defaultBorrowDays.get();
    private long gameTime;

    private List<LoanRecord> currentLoans = new ArrayList<>();
    private List<AllDebtsDataPacket.PlayerDebtSnapshot> debugSnapshots = new ArrayList<>();
    private boolean debugLoading, debugNoPerms;
    private boolean showExtensionOverlay;
    private int extendingLoanIndex = -1;
    private final OverlayWidget extensionOverlay = new OverlayWidget(200);

    // Sliders
    private boolean sliderDragging; // 0=qty, 1=duration
    private int draggingWhich;
    private int qtySliderX1, qtySliderX2, qtySliderY;
    private int durSliderX1, durSliderX2, durSliderY;
    private int pressedWidget = -1;

    private boolean showConfirm;
    private String confirmMessage = "";
    private Runnable confirmCallback;
    private Runnable confirmCallback2;
    private String confirmButton1Label = "";
    private String confirmButton2Label = "";
    private String statusText = "", errorText = "";
    private int refreshTimer;

    private static final int W_TAB0 = 0, W_TAB1 = 1, W_TAB2 = 2;
    private static final int W_REPAY_BASE = 20, W_EXTEND_BASE = 40;
    private static final int W_PICK_BASE = 60, W_CANCEL_EXT = 69;
    private static final int W_SLIDER = 70;
    private static final int W_CONFIRM_Y = 80, W_CONFIRM_N = 81;
    private static final int W_REPAY_ITEMS = 82, W_REPAY_XP = 83;
    private static final int W_BORROW = 90;

    public VoidBankScreen() { super(Component.translatable("gui.void_bank.title")); }

    @Override
    protected void init() {
        leftPos = (this.width - WIDTH) / 2; topPos = (this.height - HEIGHT) / 2;
        clearWidgets(); pressedWidget = -1;
        Minecraft mc = Minecraft.getInstance();
        gameTime = mc.level != null ? mc.level.getGameTime() : 0;
        this.addRenderableWidget(Button.builder(Component.literal(t("gui.void_bank.close")), btn -> onClose())
                .pos(leftPos + WIDTH - 22, topPos + 2).size(14, 12).build());
        PacketDistributor.sendToServer(new RequestPlayerDebtSyncPacket());
        switch (currentTab) {
            case DEBTS -> buildDebtsTab();
            case BORROW -> buildBorrowTab();
            case HISTORY -> buildHistoryTab();
            case DEBUG -> buildDebugTab();
        }
    }

    private void switchTab(Tab tab) {
        if (currentTab == tab) return;
        currentTab = tab;
        errorText = ""; statusText = "";
        showExtensionOverlay = false; extendingLoanIndex = -1;
        showConfirm = false; confirmCallback = null; confirmCallback2 = null;
        sliderDragging = false; pressedWidget = -1;
        if (tab == Tab.DEBUG) { debugSnapshots.clear(); debugLoading = true; debugNoPerms = false;
            PacketDistributor.sendToServer(new RequestAllDebtsPacket()); }
        if (tab != Tab.BORROW) { selectedItem = ItemStack.EMPTY; selectedDS = 0; isAnalyzing = false; }
        rebuildWidgets();
    }

    // ═══ BUILD ══════════════════════════════════════════════════

    private void buildDebtsTab() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        currentLoans = new ArrayList<>(mc.player.getData(ModAttachments.PLAYER_DEBT).getLoans());
        if (showExtensionOverlay && extendingLoanIndex >= 0 && extendingLoanIndex < currentLoans.size()) {
            buildExtensionOverlay(); return;
        }
        extensionOverlay.clear();
        if (currentLoans.isEmpty()) return;
        int maxVis = (HEIGHT - CONTENT_Y - 10) / DEBT_ROW_H;
        int maxScroll = Math.max(0, currentLoans.size() - maxVis);
        if (debtScroll.getTarget() > 0.5f)
            this.addRenderableWidget(btn("▲", () -> debtScroll.setTarget(Math.max(0, debtScroll.getTarget() - 1)),
                    leftPos + WIDTH - 18, topPos + CONTENT_Y, 14, 12));
        if (debtScroll.getTarget() < maxScroll - 0.5f)
            this.addRenderableWidget(btn("▼", () -> debtScroll.setTarget(Math.min(maxScroll, debtScroll.getTarget() + 1)),
                    leftPos + WIDTH - 18, topPos + CONTENT_Y + maxVis * DEBT_ROW_H - 10, 14, 12));
    }

    private void buildExtensionOverlay() { extensionOverlay.clear(); }

    private void buildBorrowTab() {
        searchBox = new EditBox(this.font, leftPos + 10, topPos + CONTENT_Y + 1, WIDTH - 20, 14,
                Component.translatable("gui.void_bank.search"));
        searchBox.setHint(Component.translatable("gui.void_bank.search"));
        searchBox.setBordered(false);
        searchBox.setTextColor(CreateColors.TEXT_BRIGHT);
        searchBox.setTextColorUneditable(CreateColors.TEXT_MUTED);
        if (!lastQuery.isEmpty()) searchBox.setValue(lastQuery);
        searchBox.setResponder(this::onSearchChanged);
        this.addRenderableWidget(searchBox);
        this.setFocused(searchBox);

        int lsY = topPos + CONTENT_Y + 18;
        int maxScroll = Math.max(0, displayedItems.size() - ITEMS_PER_PAGE);
        if (maxScroll > 0) {
            if (borrowScroll.getTarget() > 0.5f)
                this.addRenderableWidget(btn("▲", () -> borrowScroll.setTarget(Math.max(0, borrowScroll.getTarget() - 1)),
                        leftPos + WIDTH - 22, lsY, 14, 12));
            if (borrowScroll.getTarget() < maxScroll - 0.5f)
                this.addRenderableWidget(btn("▼", () -> borrowScroll.setTarget(Math.min(maxScroll, borrowScroll.getTarget() + 1)),
                        leftPos + WIDTH - 22, lsY + ITEMS_PER_PAGE * ITEM_ROW_H - 12, 14, 12));
        }

        if (!isAnalyzing && !selectedItem.isEmpty() && selectedDS > 0) {
            int baseY = lsY + ITEMS_PER_PAGE * ITEM_ROW_H + 6;
            qtySliderX1 = leftPos + 14; qtySliderX2 = leftPos + WIDTH - 14; qtySliderY = baseY + 24;
            durSliderX1 = leftPos + 14; durSliderX2 = leftPos + WIDTH - 14; durSliderY = baseY + 56;
        }
    }

    private void buildDebugTab() {}
    private void buildHistoryTab() {}

    private static Button btn(String t, Runnable r, int x, int y, int w, int h) {
        return Button.builder(Component.literal(t), b -> r.run()).pos(x, y).size(w, h).build();
    }

    // ═══ SEARCH ═════════════════════════════════════════════════

    private void onSearchChanged(String q) {
        lastQuery = q; updateSearchResults();
        selectedItem = ItemStack.EMPTY; selectedDS = 0; isAnalyzing = false;
        borrowQuantity = 1; borrowDays = 7; errorText = ""; statusText = "";
        borrowScroll.jumpTo(0);
    }

    private void updateSearchResults() {
        String q = lastQuery.toLowerCase().trim();
        if (q.length() < VoidBankConfig.INSTANCE.minSearchChars.get()) { if (q.isEmpty()) populateBorrowHistory(); else displayedItems.clear(); return; }
        long start = System.currentTimeMillis();
        record S(ItemStack s, int sc) {}
        List<S> sc = new ArrayList<>();
        for (var e : BuiltInRegistries.ITEM.entrySet()) {
            Item it = e.getValue();
            String r = e.getKey().location().toString().toLowerCase(), n = it.getDescription().getString().toLowerCase();
            int s = 0;
            if (n.equals(q)) s = 100; else if (n.startsWith(q)) s = 80;
            else if (r.equals("minecraft:" + q)) s = 75;
            else if (n.contains(" " + q) || n.contains(q + " ")) s = 50;
            else if (n.contains(q)) s = 40;
            else if (r.startsWith("minecraft:" + q)) s = 30; else if (r.contains(q)) s = 10;
            if (s > 0) sc.add(new S(new ItemStack(it), s));
        }
        sc.sort((a, b) -> { int c = Integer.compare(b.sc, a.sc); return c != 0 ? c :
                a.s.getHoverName().getString().compareToIgnoreCase(b.s.getHoverName().getString()); });
        displayedItems = new ArrayList<>();
        for (int i = 0; i < Math.min(100, sc.size()); i++) displayedItems.add(sc.get(i).s);
        VoidBank.LOGGER.debug("[GUI] search '{}' → {} results ({}ms)", q, displayedItems.size(),
                System.currentTimeMillis() - start);
    }

    private void populateBorrowHistory() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) { displayedItems.clear(); return; }
        var history = mc.player.getData(ModAttachments.PLAYER_DEBT).getBorrowHistory();
        displayedItems = new ArrayList<>();
        for (ResourceLocation id : history) {
            var item = BuiltInRegistries.ITEM.get(id);
            if (item != null) displayedItems.add(new ItemStack(item));
        }
    }

    // ═══ ITEM SELECTION ═════════════════════════════════════════

    private void selectItem(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || stack.isEmpty()) return;
        if (DenylistConfig.isDenylisted(stack)) { errorText = t("gui.void_bank.denylisted"); selectedItem=ItemStack.EMPTY; selectedDS=0; isAnalyzing=false; rebuildWidgets(); return; }
        if (!DenylistConfig.isAllowlisted(stack) && !SurvivalDetector.isObtainableInSurvival(mc.level, stack)) { errorText = t("gui.void_bank.not_obtainable"); selectedItem=ItemStack.EMPTY; selectedDS=0; isAnalyzing=false; rebuildWidgets(); return; }
        selectedItem = stack; selectedDS = 0; isAnalyzing = true; analysisTarget = stack; errorText = ""; statusText = ""; rebuildWidgets();
    }

    private void finishAnalysis() {
        if (!isAnalyzing || analysisTarget.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        selectedDS = DifficultyScorer.calculateDS(mc.level, analysisTarget);
        int[] mb = InterestCalculator.getMaxBorrowAmounts(analysisTarget.getMaxStackSize());
        borrowMax = mb[0];
        borrowQuantity = snapQty(Mth.clamp(borrowQuantity, 1, borrowMax));
        isAnalyzing = false; analysisTarget = ItemStack.EMPTY;
        VoidBank.LOGGER.debug("[GUI] analysis complete: {} DS={}", BuiltInRegistries.ITEM.getKey(selectedItem.getItem()),
                String.format("%.1f", selectedDS));
        rebuildWidgets();
    }

    private double getDynamicRate() {
        double base = InterestCalculator.getBaseRate(selectedDS);
        return InterestCalculator.calculateRate(base, borrowDays);
    }

    private void doBorrow() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        int amount = Mth.clamp(borrowQuantity, 1, borrowMax);
        PacketDistributor.sendToServer(new BorrowItemPacket(
                BuiltInRegistries.ITEM.getKey(selectedItem.getItem()), amount, borrowDays));
        statusText = t("gui.void_bank.borrowed_status", FormatUtil.formatItemCount(amount, selectedItem.getItem()), selectedItem.getHoverName().getString());
        lastQuery = ""; displayedItems.clear();
        selectedItem = ItemStack.EMPTY; selectedDS = 0; isAnalyzing = false;
        borrowScroll.jumpTo(0);
        if (searchBox != null) searchBox.setValue("");
        rebuildWidgets();
    }

    private void askConfirm(String msg, Runnable onYes) { showConfirm = true; confirmMessage = msg; confirmCallback = onYes; rebuildWidgets(); }

    // ═══ SLIDER LOGIC ═══════════════════════════════════════════

    private int snapQty(int v) {
        if (borrowMax <= 64) return Mth.clamp(v, 1, borrowMax);
        if (v <= 64) return Mth.clamp(v, 1, 64);
        return Mth.clamp(Math.round((float)v / 64) * 64, 64, borrowMax);
    }

    private float qtyToFraction(int v) {
        if (borrowMax <= 64) return (float)(v - 1) / (borrowMax - 1);
        if (v <= 64) return ((float)(v - 1) / 63f) / SPLIT;
        return 1f/SPLIT + ((float)(v - 64) / (borrowMax - 64)) * (1f - 1f/SPLIT);
    }

    private int fractionToQty(float f) {
        if (borrowMax <= 64) return Mth.clamp(Math.round(f * (borrowMax - 1)) + 1, 1, borrowMax);
        if (f <= 1f/SPLIT) return Math.round((f * SPLIT) * 63f) + 1;
        return 64 + Math.round(((f - 1f/SPLIT) / (1f - 1f/SPLIT)) * (borrowMax - 64));
    }

    private float[] qtyTicks() {
        if (borrowMax <= 64) return null;
        List<Float> t = new ArrayList<>();
        for (int v = 16; v < 64; v += 16) t.add(qtyToFraction(v));
        for (int v = 64; v <= borrowMax; v += 64) t.add(qtyToFraction(v));
        float[] a = new float[t.size()]; for (int i = 0; i < t.size(); i++) a[i] = t.get(i); return a;
    }

    private void updateQtySlider(double mx) { borrowQuantity = snapQty(fractionToQty((float)Mth.clamp((mx - qtySliderX1) / (qtySliderX2 - qtySliderX1), 0, 1))); }

    private float durToFraction(int d) { int m=VoidBankConfig.INSTANCE.maxBorrowDays.get(); return (float)(d-1)/(m-1); }
    private int fractionToDur(float f) { int m=VoidBankConfig.INSTANCE.maxBorrowDays.get(); return Mth.clamp(Math.round(f*(m-1))+1, 1, m); }
    private float[] durTicks() { int m=VoidBankConfig.INSTANCE.maxBorrowDays.get(); float[] t=new float[m/7]; for (int i=0;i<t.length;i++) t[i]=(float)((i+1)*7-1)/(m-1); return t; }

    // ═══ TICK ═══════════════════════════════════════════════════

    @Override
    public void tick() {
        super.tick(); refreshTimer++;
        borrowScroll.tick(); debtScroll.tick();
        if (isAnalyzing && !analysisTarget.isEmpty()) finishAnalysis();
        if (refreshTimer % 20 == 0) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) gameTime = mc.level.getGameTime();
            if (currentTab == Tab.DEBTS) rebuildWidgets();
        }
    }

    // ═══ RENDER ═════════════════════════════════════════════════

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        drawBackground(g);
        drawTabBar(g, mx, my);
        CreateWidgets.drawGrooveDivider(g, leftPos + 1, topPos + CONTENT_Y - 2, WIDTH - 2);
        switch (currentTab) {
            case DEBTS -> renderDebtsTab(g, mx, my, pt);
            case BORROW -> renderBorrowTab(g, mx, my, pt);
            case HISTORY -> renderHistoryTab(g, mx, my, pt);
            case DEBUG -> renderDebugTab(g, mx, my, pt);
        }
        drawStatusBar(g);
        if (showConfirm) drawConfirmOverlay(g, mx, my);
        else super.render(g, mx, my, pt);
    }

    private static String t(String key, Object... args) {
        String template = Component.translatable(key).getString();
        return args.length == 0 ? template : String.format(template, args);
    }

    private static String f0(double v) { return String.format("%.0f", v); }
    private static String f1(double v) { return String.format("%.1f", v); }

    /**
     * Draw the outer window frame with raised border, title bar, and brass accent underline.
     * Previously used a blue-purple gradient; now uses Create Mod industrial dark palette
     * with mechanical raised-border framing.
     */
    private void drawBackground(GuiGraphics g) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + WIDTH, y + HEIGHT, CreateColors.WINDOW_BG);
        // Raised outer border (light top/left, dark bottom/right)
        g.fill(x, y, x + WIDTH, y + 1, CreateColors.BORDER_LIGHT);
        g.fill(x, y + HEIGHT - 1, x + WIDTH, y + HEIGHT, CreateColors.BORDER_DARK);
        g.fill(x, y, x + 1, y + HEIGHT, CreateColors.BORDER_LIGHT);
        g.fill(x + WIDTH - 1, y, x + WIDTH, y + HEIGHT, CreateColors.BORDER_DARK);
        // Title area with brass accent underline
        g.fill(x + 1, y + 1, x + WIDTH - 1, y + TAB_Y + 2, CreateColors.WINDOW_BG_TOP);
        g.drawString(this.font, t("gui.void_bank.title"), x + 6, y + 2, CreateColors.TEXT_TITLE);
        g.fill(x + 1, y + TAB_Y + 1, x + WIDTH - 1, y + TAB_Y + 2, CreateColors.TEXT_ACCENT);
    }

    /**
     * Draw mechanical tab bar.
     * Active tab gets a raised panel with brass bottom accent;
     * inactive tabs show as flat tabs with hover highlighting.
     * Previously used flat colored boxes with blue accent.
     */
    private void drawTabBar(GuiGraphics g, int mx, int my) {
        int x = leftPos, y = topPos;
        g.fill(x + 1, y + TAB_Y, x + WIDTH - 1, y + TAB_Y + TAB_H, CreateColors.TAB_BG);
        String[] tabs = {t("gui.void_bank.tab_debts"), t("gui.void_bank.tab_borrow"),
                t("gui.void_bank.tab_history"), t("gui.void_bank.tab_debug")};
        int[] tx = {4, 62, 120, 178}; int maxTab = 4;
        int tabW = 56;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.player.hasPermissions(2)) maxTab = 3;
        for (int i = 0; i < maxTab; i++) {
            int bx = x + tx[i], by = y + TAB_Y, bw = tabW, bh = TAB_H;
            boolean a = i == currentTab.ordinal(), h = !a && mx >= bx && mx <= bx + bw && my >= by && my <= by + bh;
            boolean p = !a && pressedWidget == W_TAB0 + i;
            if (a) {
                // Active tab: raised mechanical panel with brass underline
                g.fill(bx, by, bx + bw, by + 1, CreateColors.BORDER_LIGHT);
                g.fill(bx, by, bx + 1, by + bh, CreateColors.BORDER_LIGHT);
                g.fill(bx + bw - 1, by, bx + bw, by + bh, CreateColors.BORDER_DARK);
                g.fill(bx + 1, by + 1, bx + bw - 1, by + bh, CreateColors.TAB_ACTIVE);
                g.fill(bx, by + bh - 1, bx + bw, by + bh, CreateColors.TEXT_ACCENT);
                g.drawString(this.font, tabs[i], bx + (bw - this.font.width(tabs[i])) / 2, by + 4, CreateColors.TEXT_BRIGHT);
            } else {
                int bg = p ? CreateColors.BTN_PRESSED : h ? CreateColors.BTN_HOVER : CreateColors.TAB_BG;
                g.fill(bx, by, bx + bw, by + bh, bg);
                g.fill(bx, by + bh - 1, bx + bw, by + bh, CreateColors.TAB_BG);
                g.drawString(this.font, tabs[i], bx + (bw - this.font.width(tabs[i])) / 2, by + 4,
                        h ? CreateColors.TEXT_BRIGHT : CreateColors.TEXT_MUTED);
            }
        }
    }

    private void drawStatusBar(GuiGraphics g) {
        int x = leftPos, y = topPos;
        if (!errorText.isEmpty()) {
            CreateWidgets.drawGrooveDivider(g, x + 1, y + HEIGHT - 14, WIDTH - 2);
            g.fill(x, y + HEIGHT - 12, x + WIDTH, y + HEIGHT, CreateColors.OVERLAY_DROP);
            g.drawString(this.font, t("gui.void_bank.status_error", errorText), x + 8, y + HEIGHT - 11,
                    CreateColors.TEXT_ERROR);
        } else if (!statusText.isEmpty()) {
            CreateWidgets.drawGrooveDivider(g, x + 1, y + HEIGHT - 14, WIDTH - 2);
            g.fill(x, y + HEIGHT - 12, x + WIDTH, y + HEIGHT, CreateColors.OVERLAY_DROP);
            g.drawString(this.font, t("gui.void_bank.status_success", statusText), x + 8, y + HEIGHT - 11,
                    CreateColors.TEXT_SUCCESS);
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && currentTab == Tab.DEBTS) {
            var dd = mc.player.getData(ModAttachments.PLAYER_DEBT);
            if (dd.hasPenalty()) {
                int pc = switch (dd.getPenaltyLevel()) {
                    case 1 -> CreateColors.PENALTY_LIGHT;
                    case 2 -> CreateColors.PENALTY_MEDIUM;
                    case 3 -> CreateColors.PENALTY_HEAVY;
                    default -> CreateColors.TEXT_WARNING;
                };
                String pt = switch (dd.getPenaltyLevel()) {
                    case 1 -> "Void Mark";
                    case 2 -> "Void Weight";
                    case 3 -> "Void Hunt";
                    default -> "";
                };
                if (!pt.isEmpty())
                    g.drawString(this.font, t("gui.void_bank.penalty_active", pt), x + 8, y + HEIGHT - 23, pc);
            }
        }
    }

    // ═══ RENDER DEBTS ═══════════════════════════════════════════

    /**
     * Draw debt entries as mechanical ledger rows: each row has a raised panel border,
     * item slot with icon, rate/days info, and mechanical Repay/Extend buttons.
     * Extension overlay uses a raised dialog panel with brass header.
     * Previously used flat alternating-color card fills.
     */
    private void renderDebtsTab(GuiGraphics g, int mx, int my, float pt) {
        int x = leftPos, sy = topPos + CONTENT_Y;
        Minecraft mc = Minecraft.getInstance();

        if (currentLoans.isEmpty() && !showExtensionOverlay) {
            g.drawString(this.font, t("gui.void_bank.no_debts"), x + 12, sy + 8, CreateColors.TEXT_MUTED);
            return;
        }

        if (showExtensionOverlay && extendingLoanIndex >= 0 && extendingLoanIndex < currentLoans.size()) {
            LoanRecord l = currentLoans.get(extendingLoanIndex);
            var item = BuiltInRegistries.ITEM.get(l.getItemId());
            String nm = item != null ? item.getDescription().getString() : l.getItemId().toString();
            CreateWidgets.drawPanel(g, x + 8, sy + 10, WIDTH - 16, 108);
            CreateWidgets.drawHeaderBar(g, x + 8, sy + 10, WIDTH - 16, 18);
            g.drawString(this.font, t("gui.void_bank.extend_overlay", nm, FormatUtil.formatItemCount(l.getCount(), item)), x + 14, sy + 16,
                    CreateColors.TEXT_BRIGHT);
            g.drawString(this.font, t("gui.void_bank.extend_current", f0(l.getDailyRate() * 100)), x + 150, sy + 16,
                    CreateColors.TEXT_ACCENT);

            double[][] opts = InterestCalculator.getExtensionOptions();
            int oy = sy + 30;
            for (int i = 0; i < opts.length; i++) {
                double[] o = opts[i];
                double nr = l.getDailyRate() * o[1];
                double ds = mc.level != null
                        ? DifficultyScorer.calculateDS(mc.level,
                                new ItemStack(BuiltInRegistries.ITEM.get(l.getItemId())))
                        : 1;
                int xp = InterestCalculator.getExtensionXPCost(ds, o[2]);
                int bx = x + 16, by = oy + i * 22, bw = WIDTH - 32, bh = 18;
                boolean h = mx >= bx && mx <= bx + bw && my >= by && my <= by + bh;
                CreateWidgets.drawButton(g, bx, by, bw, bh,
                        t("gui.void_bank.extend_option", (int) o[0], f0(nr * 100), xp), this.font, h,
                        pressedWidget == W_PICK_BASE + i);
            }
            int cbx = x + WIDTH - 64, cby = oy + opts.length * 22 + 4, cbw = 48, cbh = 16;
            boolean ch = mx >= cbx && mx <= cbx + cbw && my >= cby && my <= cby + cbh;
            CreateWidgets.drawButton(g, cbx, cby, cbw, cbh, t("gui.void_bank.cancel"), this.font, ch,
                    pressedWidget == W_CANCEL_EXT);
            return;
        }
        if (currentLoans.isEmpty()) return;

        int maxVis = (HEIGHT - CONTENT_Y - 10) / DEBT_ROW_H;
        float scroll = debtScroll.getValue(pt), maxScroll = Math.max(0, currentLoans.size() - maxVis);
        int st = sy + 2, sb = sy + maxVis * DEBT_ROW_H;
        g.enableScissor(x, st, x + WIDTH, sb);
        g.pose().pushPose();
        g.pose().translate(0, -scroll * DEBT_ROW_H, 0);
        int vs = (int) Math.floor(scroll), ve = Math.min(currentLoans.size(), vs + maxVis + 1);
        for (int i = vs; i < ve; i++) {
            LoanRecord l = currentLoans.get(i);
            int ry = sy + 2 + i * DEBT_ROW_H;
            int rw = WIDTH - 12;
            // Mechanical ledger row: raised panel per row
            g.fill(x + 6, ry, x + 6 + rw, ry + DEBT_ROW_H - 4, CreateColors.CARD);
            g.fill(x + 6, ry, x + 6 + rw, ry + 1, CreateColors.BORDER_LIGHT);
            g.fill(x + 6, ry + DEBT_ROW_H - 5, x + 6 + rw, ry + DEBT_ROW_H - 4, CreateColors.BORDER_DARK);
            g.fill(x + 6, ry, x + 7, ry + DEBT_ROW_H - 4, CreateColors.BORDER_LIGHT);
            g.fill(x + 5 + rw, ry, x + 6 + rw, ry + DEBT_ROW_H - 4, CreateColors.BORDER_DARK);

            // Item slot
            CreateWidgets.drawItemSlot(g, x + 11, ry + 2, 16, 16);
            Item it = BuiltInRegistries.ITEM.get(l.getItemId());
            if (it != null) {
                g.renderItem(new ItemStack(it), x + 12, ry + 3);
                g.drawString(this.font,
                        new ItemStack(it).getHoverName().getString() + " " + FormatUtil.formatItemCount(l.getCount(), it), x + 30, ry + 4,
                        CreateColors.TEXT_BRIGHT);
            }
            double dl = l.getDaysLeft(gameTime);
            boolean od = dl <= 0;
            g.drawString(this.font,
                    t("gui.void_bank.debt_rate_days", f0(l.getDailyRate() * 100), (int) l.getOriginalDeadlineDays(),
                            od ? t("gui.void_bank.overdue")
                                    : t("gui.void_bank.debt_days_left", f1(dl)),
                            f1(l.getDaysElapsed(gameTime))),
                    x + 30, ry + 15, od ? CreateColors.TEXT_ERROR : CreateColors.TEXT_SECONDARY);
            String oweLine;
            if (l.usesDurabilityRepayment()) {
                double ds2 = mc.level != null
                        ? DifficultyScorer.calculateDS(mc.level, new ItemStack(BuiltInRegistries.ITEM.get(l.getItemId())))
                        : 5;
                int xp = InterestCalculator.getFractionalDebtXP(ds2, l.getCount() * l.getExtraCostRatio(gameTime));
                // Previous UI displayed durable loans as extra item counts. New repayment keeps the original
                // item count and moves fractional fee/depreciation costs to XP, so show that split clearly.
                oweLine = "Owe: " + FormatUtil.formatItemCount(l.getCount(), it) + " item + " + xp + " XP";
            } else {
                oweLine = t("gui.void_bank.owe", FormatUtil.formatItemCount(l.getTotalDue(gameTime), it));
            }
            int pen = l.getPenaltyItems(gameTime);
            if (pen > 0) {
                double ds2 = mc.level != null
                        ? DifficultyScorer.calculateDS(mc.level,
                                new ItemStack(BuiltInRegistries.ITEM.get(l.getItemId())))
                        : 5;
                int xp = InterestCalculator.getPenaltyXP(ds2, pen);
                oweLine += "  |  " + t("gui.void_bank.penalty_info", FormatUtil.formatItemCount(pen, it), xp);
            }
            g.drawString(this.font, oweLine, x + 30, ry + 23,
                    pen > 0 ? CreateColors.TEXT_ERROR : CreateColors.TEXT_WARNING);
            int bw2 = (WIDTH - 20) / 2 - 2, rby2 = ry + 33, bbh = 10;
            int bx1 = x + 8, bx2 = x + 10 + (WIDTH - 20) / 2;
            CreateWidgets.drawButton(g, bx1, rby2, bw2, bbh, t("gui.void_bank.repay"), this.font,
                    mx >= bx1 && mx <= bx1 + bw2 && my >= rby2 && my <= rby2 + bbh,
                    pressedWidget == W_REPAY_BASE + i);
            CreateWidgets.drawButton(g, bx2, rby2, bw2, bbh, t("gui.void_bank.extend"), this.font,
                    mx >= bx2 && mx <= bx2 + bw2 && my >= rby2 && my <= rby2 + bbh,
                    pressedWidget == W_EXTEND_BASE + i);
        }
        g.pose().popPose();
        g.disableScissor();
        if (scroll > 0.5f) g.fillGradient(x, st, x + WIDTH, st + 6, CreateColors.SCROLL_FADE, 0x00000000);
        if (scroll < maxScroll - 0.5f) g.fillGradient(x, sb - 6, x + WIDTH, sb, 0x00000000, CreateColors.SCROLL_FADE);
    }

    // ═══ RENDER BORROW ══════════════════════════════════════════

    /**
     * Draw the borrow tab: inset search box area, item-slot-styled result list with
     * mechanical scrollable region, DS analysis info, two brass sliders, and a borrow button.
     * Previously used flat fills; now uses CreateMod inset panels and item-slot borders.
     */
    private void renderBorrowTab(GuiGraphics g, int mx, int my, float pt) {
        int x = leftPos, lsY = topPos + CONTENT_Y + 18, leY = lsY + ITEMS_PER_PAGE * ITEM_ROW_H;
        // Search box area: inset panel feel
        CreateWidgets.drawInsetPanel(g, x + 7, topPos + CONTENT_Y, WIDTH - 14, 16);

        float scroll = borrowScroll.getValue(pt), maxScroll = Math.max(0, displayedItems.size() - ITEMS_PER_PAGE);
        g.enableScissor(x, lsY, x + WIDTH, leY);
        g.pose().pushPose();
        g.pose().translate(0, -scroll * ITEM_ROW_H, 0);
        int vs = (int) Math.floor(scroll), ve = Math.min(displayedItems.size(), vs + ITEMS_PER_PAGE + 1);
        int slotW = 16, slotH = 16;
        for (int i = vs; i < ve; i++) {
            ItemStack st = displayedItems.get(i);
            int ry = lsY + i * ITEM_ROW_H;
            boolean sel = !selectedItem.isEmpty() && selectedItem.getItem() == st.getItem(),
                    hov = mx >= x + 6 && mx <= x + WIDTH - 24 && my >= ry && my <= ry + ITEM_ROW_H;
            // Row background highlight
            if (sel) g.fill(x + 6, ry, x + WIDTH - 24, ry + ITEM_ROW_H, CreateColors.BTN_ACTIVE);
            else if (hov) g.fill(x + 6, ry, x + WIDTH - 24, ry + ITEM_ROW_H, CreateColors.BTN_HOVER);
            // Item-slot border around the icon
            CreateWidgets.drawItemSlot(g, x + 9, ry + 1, slotW, slotH);
            g.renderItem(st, x + 10, ry + 2);
            g.drawString(this.font, st.getHoverName().getString(), x + 28, ry + 5, CreateColors.TEXT_BRIGHT);
        }
        g.pose().popPose();
        g.disableScissor();
        if (scroll > 0.5f) g.fillGradient(x, lsY, x + WIDTH, lsY + 6, CreateColors.SCROLL_FADE, 0x00000000);
        if (scroll < maxScroll - 0.5f) g.fillGradient(x, leY - 6, x + WIDTH, leY, 0x00000000, CreateColors.SCROLL_FADE);

        int infoY = leY + 4;
        if (isAnalyzing && !analysisTarget.isEmpty()) {
            g.drawString(this.font, t("gui.void_bank.analyzing", LOADING_FRAMES[(refreshTimer / 3) % LOADING_FRAMES.length],
                    analysisTarget.getHoverName().getString()), x + 10, infoY, CreateColors.TEXT_ACCENT);
        } else if (!selectedItem.isEmpty() && selectedDS > 0) {
            g.drawString(this.font, t("gui.void_bank.selected_ds", selectedItem.getHoverName().getString(), f0(selectedDS)),
                    x + 10, infoY, CreateColors.TEXT_BRIGHT);
            // Qty slider
            String qs = t("gui.void_bank.quantity", borrowQuantity, borrowMax);
            int itemStk = selectedItem.getMaxStackSize();
            if (itemStk > 1)
                qs = t("gui.void_bank.quantity_stacks", borrowQuantity, borrowMax,
                        FormatUtil.formatItemCount(borrowQuantity, itemStk));
            g.drawString(this.font, qs, x + 10, infoY + 14, CreateColors.TEXT_SECONDARY);
            boolean qhov = mx >= qtySliderX1 && mx <= qtySliderX2 && my >= qtySliderY && my <= qtySliderY + 8;
            CreateWidgets.drawSlider(g, qtySliderX1, qtySliderY, qtySliderX2 - qtySliderX1, 8,
                    qtyToFraction(borrowQuantity), qhov || (sliderDragging && draggingWhich == 0), qtyTicks());
            // Duration slider
            double rate = getDynamicRate();
            g.drawString(this.font, t("gui.void_bank.duration_rate", borrowDays, f1(rate * 100)), x + 10, qtySliderY + 18,
                    CreateColors.TEXT_BRIGHT);
            boolean dhov = mx >= durSliderX1 && mx <= durSliderX2 && my >= durSliderY && my <= durSliderY + 8;
            CreateWidgets.drawSlider(g, durSliderX1, durSliderY, durSliderX2 - durSliderX1, 8,
                    durToFraction(borrowDays), dhov || (sliderDragging && draggingWhich == 1), durTicks());
            // Borrow button
            int bx2 = x + 8, by2 = durSliderY + 16, bw2 = WIDTH - 16, bh2 = 18;
            boolean bhov = mx >= bx2 && mx <= bx2 + bw2 && my >= by2 && my <= by2 + bh2;
            String bl = t("gui.void_bank.borrow_button", FormatUtil.formatItemCount(borrowQuantity, selectedItem.getItem()), selectedItem.getHoverName().getString(),
                    borrowDays, f1(rate * 100));
            CreateWidgets.drawButton(g, bx2, by2, bw2, bh2, bl, this.font, bhov, pressedWidget == W_BORROW);
        }
    }

    // ═══ RENDER DEBUG ═══════════════════════════════════════════

    private void renderDebugTab(GuiGraphics g, int mx, int my, float pt) {
        int x=leftPos, sy=topPos+CONTENT_Y;
        g.drawString(this.font, t("gui.void_bank.debug_title"), x+10, sy, CreateColors.TEXT_ACCENT);
        if (debugLoading) { g.drawString(this.font, "Loading...", x+10, sy+14, CreateColors.TEXT_MUTED); return; }
        if (debugNoPerms) { g.drawString(this.font, t("gui.void_bank.debug_no_perms"), x+10, sy+14, CreateColors.TEXT_ERROR); return; }
        if (debugSnapshots.isEmpty()) { g.drawString(this.font, t("gui.void_bank.debug_no_data"), x+10, sy+14, CreateColors.TEXT_MUTED); return; }
        int ry=sy+16;
        for (var snap : debugSnapshots) {
            if (snap.loans().isEmpty()) { g.drawString(this.font, snap.playerName()+" -- no debts", x+10, ry, CreateColors.TEXT_MUTED); ry+=14; }
            else {
                g.drawString(this.font, "> "+snap.playerName()+" ("+snap.loans().size()+")", x+10, ry, CreateColors.TEXT_HIGHLIGHT); ry+=12;
                for (var ln : snap.loans()) {
                    Item it=BuiltInRegistries.ITEM.get(ln.itemId());
                    String nm=it!=null?it.getDescription().getString():ln.itemId().toString();
                    g.drawString(this.font, t("gui.void_bank.debug_loan_line", nm, FormatUtil.formatItemCount(ln.count(), it), f0(ln.dailyRate()*100), ln.planName(), f1(ln.daysElapsed())), x+10, ry, CreateColors.TEXT_SECONDARY);
                    ry+=10;
                }
                ry+=4;
            }
            if (ry>topPos+HEIGHT-16) break;
        }
    }

    private void renderHistoryTab(GuiGraphics g, int mx, int my, float pt) {
        int x = leftPos, sy = topPos + CONTENT_Y;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        var history = mc.player.getData(ModAttachments.PLAYER_DEBT).getHistory();
        g.drawString(this.font, t("gui.void_bank.history_title"), x + 10, sy, CreateColors.TEXT_ACCENT);
        if (history.isEmpty()) {
            g.drawString(this.font, t("gui.void_bank.history_empty"), x + 10, sy + 14, CreateColors.TEXT_MUTED);
            return;
        }
        int ry = sy + 16;
        int maxVis = (HEIGHT - CONTENT_Y - 24) / 16;
        for (int i = 0; i < Math.min(history.size(), maxVis); i++) {
            var e = history.get(i);
            double gameDays = e.gameTime() / 24000.0;
            int day = (int) gameDays;
            int hour = (int) ((gameDays - day) * 24);
            String time = t("gui.void_bank.history_time", day, hour);

            var item = BuiltInRegistries.ITEM.get(e.itemId());
            String nm = item != null ? item.getDescription().getString() : e.itemId().toString();

            String desc = switch (e.action()) {
                case BORROW -> t("gui.void_bank.history_borrow", FormatUtil.formatItemCount(e.count(), item), nm, e.days(), String.format("%.1f", e.rate()*100));
                case REPAY -> t("gui.void_bank.history_repay", FormatUtil.formatItemCount(e.count(), item), nm, String.format("%.1f", e.rate()*100))
                        + (e.penaltyItems() > 0 ? t("gui.void_bank.history_repay_penalty", e.penaltyItems(),
                            t(e.penaltyWithXP() ? "gui.void_bank.history_penalty_xp" : "gui.void_bank.history_penalty_items")) : "");
                case EXTEND -> t("gui.void_bank.history_extend", nm, e.days(), String.format("%.1f", e.rate()*100));
            };

            int color = switch (e.action()) {
                case BORROW -> CreateColors.TEXT_SUCCESS;
                case REPAY -> CreateColors.TEXT_WARNING;
                case EXTEND -> CreateColors.TEXT_ACCENT;
            };
            g.drawString(this.font, time, x + 8, ry, CreateColors.TEXT_MUTED);
            g.drawString(this.font, desc, x + 80, ry, color);
            ry += 16;
            if (ry > topPos + HEIGHT - 16) break;
        }
    }

    /**
     * Draw a Create-style confirm dialog: semi-transparent backdrop, raised panel with
     * brass header, body text, and mechanical action buttons.
     * Previously used full-black opaque backdrop.
     */
    private void drawConfirmOverlay(GuiGraphics g, int mx, int my) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        String[] ls = confirmMessage.split("\n");
        int lines = ls.length;
        int ch = 14 + lines * 10 + 10 + (confirmCallback2 != null ? 26 : 22);
        int cx = leftPos + 20, cy = topPos + Math.max(60, (HEIGHT - ch) / 2), cw = WIDTH - 40;
        // Semi-transparent backdrop (not full black)
        g.fill(leftPos, topPos, leftPos + WIDTH, topPos + HEIGHT, CreateColors.OVERLAY_DROP);
        // Raised dialog panel
        CreateWidgets.drawPanel(g, cx, cy, cw, ch);
        // Brass header bar
        CreateWidgets.drawHeaderBar(g, cx, cy, cw, 14);
        g.drawString(this.font, t("gui.void_bank.confirm"), cx + 10, cy + 4, CreateColors.TEXT_TITLE);
        for (int i = 0; i < lines; i++)
            g.drawString(this.font, ls[i], cx + 10, cy + 18 + i * 10, CreateColors.TEXT_BRIGHT);
        int by2 = cy + ch - 20;

        if (confirmCallback2 != null) {
            // Triple-button layout: each button gets equal 1/3 width
            int bw = (cw - 16) / 3;
            boolean h1 = mx >= cx + 4 && mx <= cx + 4 + bw && my >= by2 && my <= by2 + 16;
            boolean h2 = mx >= cx + 8 + bw && mx <= cx + 8 + 2 * bw && my >= by2 && my <= by2 + 16;
            boolean h3 = mx >= cx + 12 + 2 * bw && mx <= cx + 12 + 3 * bw && my >= by2 && my <= by2 + 16;
            CreateWidgets.drawButton(g, cx + 4, by2, bw, 16, confirmButton1Label, this.font, h1,
                    pressedWidget == W_REPAY_ITEMS);
            CreateWidgets.drawButton(g, cx + 8 + bw, by2, bw, 16, confirmButton2Label, this.font, h2,
                    pressedWidget == W_REPAY_XP);
            CreateWidgets.drawButton(g, cx + 12 + 2 * bw, by2, bw, 16, t("gui.void_bank.cancel"), this.font, h3,
                    pressedWidget == W_CONFIRM_N);
        } else {
            boolean yh = mx >= cx + 16 && mx <= cx + 76 && my >= by2 && my <= by2 + 16,
                    nh = mx >= cx + cw - 76 && mx <= cx + cw - 16 && my >= by2 && my <= by2 + 16;
            CreateWidgets.drawButton(g, cx + 16, by2, 60, 16, t("gui.void_bank.yes"), this.font, yh,
                    pressedWidget == W_CONFIRM_Y);
            CreateWidgets.drawButton(g, cx + cw - 76, by2, 60, 16, t("gui.void_bank.no"), this.font, nh,
                    pressedWidget == W_CONFIRM_N);
        }
        g.pose().popPose();
    }

    // ═══ INPUT ══════════════════════════════════════════════════

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        GuiEventListener f=getFocused();
        if (f instanceof EditBox && !f.isMouseOver(mx, my)) setFocused(null);

        if (showConfirm) {
            int lines = confirmMessage.split("\n").length;
            int ch = 14 + lines * 10 + 10 + (confirmCallback2 != null ? 26 : 22);
            int cx=leftPos+20, cy=topPos + Math.max(60, (HEIGHT - ch) / 2), cw=WIDTH-40;
            int by2=cy+ch-20;

            if (confirmCallback2 != null) {
                int bw = (cw - 16) / 3;
                if (mx>=cx+4&&mx<=cx+4+bw&&my>=by2&&my<=by2+16) { pressedWidget=W_REPAY_ITEMS; showConfirm=false; confirmCallback.run(); return true; }
                if (mx>=cx+8+bw&&mx<=cx+8+2*bw&&my>=by2&&my<=by2+16) { pressedWidget=W_REPAY_XP; showConfirm=false; confirmCallback2.run(); return true; }
                if (mx>=cx+12+2*bw&&mx<=cx+12+3*bw&&my>=by2&&my<=by2+16) { pressedWidget=W_CONFIRM_N; showConfirm=false; confirmCallback=confirmCallback2=null; rebuildWidgets(); return true; }
            } else {
                if (mx>=cx+16&&mx<=cx+76&&my>=by2&&my<=by2+16) { pressedWidget=W_CONFIRM_Y; showConfirm=false; if(confirmCallback!=null) confirmCallback.run(); return true; }
                if (mx>=cx+cw-76&&mx<=cx+cw-16&&my>=by2&&my<=by2+16) { pressedWidget=W_CONFIRM_N; showConfirm=false; confirmCallback=null; rebuildWidgets(); return true; }
            }
            return true;
        }

        int x=leftPos, y=topPos;
        // Tabs
        int[] tx={x+4,x+62,x+120,x+178}; int mt=4, tabW=56;
        if (Minecraft.getInstance().player==null||!Minecraft.getInstance().player.hasPermissions(2)) mt=3;
        for (int i=0; i<mt; i++) { if (mx>=tx[i]&&mx<=tx[i]+tabW&&my>=y+TAB_Y&&my<=y+TAB_Y+TAB_H) { if (i!=currentTab.ordinal()) { pressedWidget=W_TAB0+i; switchTab(Tab.values()[i]); } return true; } }

        // Qty slider
        if (currentTab==Tab.BORROW&&!isAnalyzing&&selectedDS>0&&mx>=qtySliderX1&&mx<=qtySliderX2&&my>=qtySliderY&&my<=qtySliderY+8) { sliderDragging=true; draggingWhich=0; updateQtySlider(mx); return true; }
        // Duration slider
        if (currentTab==Tab.BORROW&&!isAnalyzing&&selectedDS>0&&mx>=durSliderX1&&mx<=durSliderX2&&my>=durSliderY&&my<=durSliderY+8) { sliderDragging=true; draggingWhich=1; borrowDays=fractionToDur((float)Mth.clamp((mx-durSliderX1)/(durSliderX2-durSliderX1),0,1)); return true; }
        // Borrow button
        if (currentTab==Tab.BORROW&&!isAnalyzing&&selectedDS>0) {
            int bx2=x+8, by2=durSliderY+16;
            if (mx>=bx2&&mx<=bx2+WIDTH-16&&my>=by2&&my<=by2+18) {
                pressedWidget=W_BORROW;
                double r=getDynamicRate();
                double base = InterestCalculator.getBaseRate(selectedDS);
                int maxPen = (int) Math.ceil(borrowQuantity * base);
                // Estimated repayment at deadline: ceil(count * (1 + serviceFee + adjustedRate * days))
                int tier = InterestCalculator.getTierIndex(selectedDS);
                double estRatio = InterestCalculator.calculateExtraCostRatio(tier, r, borrowDays);
                int estTotal = (int) Math.ceil(borrowQuantity * (1.0 + estRatio));
                askConfirm(t("gui.void_bank.borrow_confirm_est",
                        borrowQuantity, selectedItem.getHoverName().getString(), borrowDays, f1(r*100),
                        FormatUtil.formatItemCount(estTotal, selectedItem.getItem()), maxPen), this::doBorrow);
                return true;
            }
        }
        // Items
        if (currentTab==Tab.BORROW&&!displayedItems.isEmpty()) {
            int lsY=y+CONTENT_Y+18, idxOff=(int)Math.floor(borrowScroll.getTarget()+(my-lsY)/ITEM_ROW_H);
            for (int i=0; i<Math.min(displayedItems.size()-idxOff,ITEMS_PER_PAGE); i++) { int ry=lsY+i*ITEM_ROW_H; if (mx>=x+6&&mx<=x+WIDTH-24&&my>=ry&&my<=ry+ITEM_ROW_H) { selectItem(displayedItems.get(i+idxOff)); return true; } }
        }
        // Debt buttons
        if (currentTab==Tab.DEBTS&&!showExtensionOverlay&&!currentLoans.isEmpty()) {
            int sy2=y+CONTENT_Y+2, maxVis=(HEIGHT-CONTENT_Y-10)/DEBT_ROW_H, vs2=(int)Math.floor(debtScroll.getTarget());
            for (int i=vs2; i<Math.min(currentLoans.size(),vs2+maxVis); i++) {
                int ry2=sy2+i*DEBT_ROW_H;
                int bw3 = (WIDTH - 20) / 2 - 2, bty2 = ry2 + 33, bbh2 = 10, bx3 = x + 8, bx4 = x + 10 + (WIDTH - 20) / 2;
                if (mx>=bx3 && mx<=bx3+bw3 && my>=bty2 && my<=bty2+bbh2) {
                    pressedWidget=W_REPAY_BASE+i;
                    LoanRecord l=currentLoans.get(i); int due=l.getTotalDue(gameTime);
                    var it=BuiltInRegistries.ITEM.get(l.getItemId()); String nm=it!=null?it.getDescription().getString():l.getItemId().toString();
                    final int idx=i;
                    int pen = l.getPenaltyItems(gameTime);
                    if (l.usesDurabilityRepayment()) {
                        double ds2 = DifficultyScorer.calculateDS(Minecraft.getInstance().level,
                                new ItemStack(BuiltInRegistries.ITEM.get(l.getItemId())));
                        int xp = InterestCalculator.getFractionalDebtXP(ds2, l.getCount() * l.getExtraCostRatio(gameTime));
                        // Previous confirmation assumed every loan was repaid as an item count. New durable
                        // repayment requires qualified gear and XP; the server also adds depreciation XP.
                        askConfirm("Repay " + FormatUtil.formatItemCount(l.getCount(), it) + " qualified " + nm + " + at least " + xp + " XP?",
                                () -> PacketDistributor.sendToServer(new RepayLoanPacket(idx, false)));
                    } else if (pen > 0) {
                        double ds2 = DifficultyScorer.calculateDS(Minecraft.getInstance().level,
                                new ItemStack(BuiltInRegistries.ITEM.get(l.getItemId())));
                        int xp = InterestCalculator.getPenaltyXP(ds2, pen);
                        showConfirm = true;
                        confirmMessage = t("gui.void_bank.repay_penalty_confirm", FormatUtil.formatItemCount(due, it), nm, FormatUtil.formatItemCount(due, it), FormatUtil.formatItemCount(pen, it));
                        confirmCallback = () -> PacketDistributor.sendToServer(new RepayLoanPacket(idx, false));
                        confirmCallback2 = () -> PacketDistributor.sendToServer(new RepayLoanPacket(idx, true));
                        confirmButton1Label = t("gui.void_bank.pay_items", FormatUtil.formatItemCount(due + pen, it));
                        confirmButton2Label = t("gui.void_bank.pay_xp", due, xp);
                    } else {
                        askConfirm(t("gui.void_bank.repay_confirm", FormatUtil.formatItemCount(due, it), nm, FormatUtil.formatItemCount(due, it), f0(l.getDailyRate()*100)),
                                () -> PacketDistributor.sendToServer(new RepayLoanPacket(idx, false)));
                    }
                    return true;
                }
                if (mx>=bx4 && mx<=bx4+bw3 && my>=bty2 && my<=bty2+bbh2) {
                    pressedWidget=W_EXTEND_BASE+i; showExtensionOverlay=true; extendingLoanIndex=i; rebuildWidgets(); return true; }
            }
        }
        // Extension pick
        if (currentTab==Tab.DEBTS&&showExtensionOverlay&&extendingLoanIndex>=0&&extendingLoanIndex<currentLoans.size()) {
            LoanRecord el=currentLoans.get(extendingLoanIndex);
            double[][] opts=InterestCalculator.getExtensionOptions();
            int oy2=y+CONTENT_Y+30;
            for (int i=0; i<opts.length; i++) { int bx3=x+16, by3=oy2+i*22; if (mx>=bx3&&mx<=bx3+WIDTH-32&&my>=by3&&my<=by3+18) { pressedWidget=W_PICK_BASE+i;
                    double[] eo=opts[i]; double enr=el.getDailyRate()*eo[1];
                    Minecraft mc2=Minecraft.getInstance(); double eds=mc2.level!=null?DifficultyScorer.calculateDS(mc2.level, new ItemStack(BuiltInRegistries.ITEM.get(el.getItemId()))):1;
                    int exp=InterestCalculator.getExtensionXPCost(eds, eo[2]); final int oi=i;
                    // Estimated repayment at new deadline: ceil(count * (1 + serviceFee + newRate * totalElapsed))
                    double newTotalElapsed = el.getDaysElapsed(gameTime) + el.getDaysLeft(gameTime) + eo[0];
                    double estRatio = InterestCalculator.calculateExtraCostRatio(el.getTier(), enr, newTotalElapsed);
                    int estTotal = (int) Math.ceil(el.getCount() * (1.0 + estRatio));
                    var eit = BuiltInRegistries.ITEM.get(el.getItemId());
                    askConfirm(t("gui.void_bank.extend_confirm_est", (int)eo[0], f0(enr*100), exp, FormatUtil.formatItemCount(estTotal, eit)), () -> { PacketDistributor.sendToServer(new ExtendLoanPacket(extendingLoanIndex, oi)); showExtensionOverlay=false; extendingLoanIndex=-1; rebuildWidgets(); });
                    return true; } }
            int cbx2=x+WIDTH-64, cby2=oy2+opts.length*22+4;
            if (mx>=cbx2&&mx<=cbx2+48&&my>=cby2&&my<=cby2+16) { pressedWidget=W_CANCEL_EXT; showExtensionOverlay=false; extendingLoanIndex=-1; rebuildWidgets(); return true; }
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override public boolean mouseDragged(double mx, double my, int btn, double dx, double dy) {
        if (sliderDragging) { if (draggingWhich==0) updateQtySlider(mx); else borrowDays=fractionToDur((float)Mth.clamp((mx-durSliderX1)/(durSliderX2-durSliderX1),0,1)); return true; }
        return super.mouseDragged(mx, my, btn, dx, dy);
    }
    @Override public boolean mouseReleased(double mx, double my, int btn) { if (sliderDragging) { sliderDragging=false; pressedWidget=-1; return true; } pressedWidget=-1; return super.mouseReleased(mx, my, btn); }

    @Override public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (currentTab==Tab.BORROW&&!displayedItems.isEmpty()) {
            int lsY=topPos+CONTENT_Y+18, leY=lsY+ITEMS_PER_PAGE*ITEM_ROW_H;
            if (mx>=leftPos+6&&mx<=leftPos+WIDTH-24&&my>=lsY&&my<=leY) { borrowScroll.setTarget((float)Mth.clamp(borrowScroll.getTarget()-sy,0,Math.max(0,displayedItems.size()-ITEMS_PER_PAGE))); return true; }
            if (!isAnalyzing&&selectedDS>0) {
                if (mx>=qtySliderX1&&mx<=qtySliderX2&&my>=qtySliderY-4&&my<=qtySliderY+12) { int s=hasShiftDown()?64:(borrowMax>64&&borrowQuantity>=64?64:1); borrowQuantity=snapQty(Mth.clamp(borrowQuantity-(int)Math.signum(sy)*s,1,borrowMax)); return true; }
                if (mx>=durSliderX1&&mx<=durSliderX2&&my>=durSliderY-4&&my<=durSliderY+12) { int s=hasShiftDown()?7:1; borrowDays=Mth.clamp(borrowDays-(int)Math.signum(sy)*s,1,99); return true; }
            }
        }
        if (currentTab==Tab.DEBTS&&!currentLoans.isEmpty()&&!showExtensionOverlay) { int sy2=topPos+CONTENT_Y, mv=(HEIGHT-CONTENT_Y-10)/DEBT_ROW_H; if (mx>=leftPos+6&&mx<=leftPos+WIDTH-6&&my>=sy2&&my<=sy2+mv*DEBT_ROW_H) { debtScroll.setTarget((float)Mth.clamp(debtScroll.getTarget()-sy,0,Math.max(0,currentLoans.size()-mv))); return true; } }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        GuiEventListener f=getFocused();
        if (f instanceof EditBox && key!=GLFW.GLFW_KEY_ESCAPE && key!=GLFW.GLFW_KEY_ENTER) return f.keyPressed(key, scan, mods);
        if (key==GLFW.GLFW_KEY_ENTER && f==searchBox && !displayedItems.isEmpty()) { selectItem(displayedItems.get(0)); return true; }
        if (key==GLFW.GLFW_KEY_B) { onClose(); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) {}

    // ═══ PACKET RECEPTION ═══════════════════════════════════════

    public void receiveAllDebtsData(AllDebtsDataPacket d) { debugLoading=false; debugSnapshots=d.snapshots(); if (d.snapshots().isEmpty()&&Minecraft.getInstance().player!=null&&!Minecraft.getInstance().player.hasPermissions(2)) debugNoPerms=true; rebuildWidgets(); }
    public void receiveRepayResult(RepayResultPacket d) { if(d.success()){statusText=d.message();errorText="";}else{errorText=d.message();statusText="";} rebuildWidgets(); }
    public void receiveExtendResult(ExtendResultPacket d) { if(d.success()){statusText=d.message();errorText="";}else{errorText=d.message();statusText="";} showExtensionOverlay=false; extendingLoanIndex=-1; rebuildWidgets(); }
    public void refreshDebts() { rebuildWidgets(); }
}
