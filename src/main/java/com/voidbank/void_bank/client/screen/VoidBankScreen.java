package com.voidbank.void_bank.client.screen;

import com.voidbank.void_bank.VoidBank;
import com.voidbank.void_bank.attachment.ModAttachments;
import com.voidbank.void_bank.bank.DifficultyScorer;
import com.voidbank.void_bank.bank.InterestCalculator;
import com.voidbank.void_bank.bank.SurvivalDetector;
import com.voidbank.void_bank.data.DenylistConfig;
import com.voidbank.void_bank.data.LoanRecord;
import com.voidbank.void_bank.network.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

public class VoidBankScreen extends Screen {
    private static final int WIDTH = 310;
    private static final int HEIGHT = 244;
    private static final int TAB_Y = 14;
    private static final int TAB_H = 16;
    private static final int CONTENT_Y = 34;
    private static final int ITEMS_PER_PAGE = 5;
    private static final int ITEM_ROW_H = 18;
    private static final int DEBT_ROW_H = 38;
    private static final String[] LOADING_FRAMES = {"|", "/", "-", "\\"};

    private enum Tab { DEBTS, BORROW, DEBUG }
    private Tab currentTab = Tab.DEBTS;

    private int leftPos;
    private int topPos;

    // Search / borrow state
    private EditBox searchBox;
    private String lastQuery = "";
    private List<ItemStack> displayedItems = new ArrayList<>();
    private int scrollOffset;

    // Selected item analysis (deferred to tick)
    private ItemStack selectedItem = ItemStack.EMPTY;
    private boolean isAnalyzing;
    private ItemStack analysisTarget = ItemStack.EMPTY;
    private double selectedDS;
    private int borrowQuantity = 1;
    private int borrowMax;
    private double[] currentRates;
    private int[] currentMaxBorrow;

    private long gameTime;

    // My debts state
    private List<LoanRecord> currentLoans = new ArrayList<>();
    private int debtScrollOffset;

    // Extension dialog state
    private boolean showExtensionOverlay;
    private int extendingLoanIndex = -1;

    // Debug state
    private List<AllDebtsDataPacket.PlayerDebtSnapshot> debugSnapshots = new ArrayList<>();
    private boolean debugLoading;
    private boolean debugNoPerms;
    private int debugScrollOffset;

    private String statusText = "";
    private String errorText = "";
    private int refreshTimer;

    public VoidBankScreen() {
        super(Component.translatable("gui.void_bank.title"));
    }

    @Override
    protected void init() {
        leftPos = (this.width - WIDTH) / 2;
        topPos = (this.height - HEIGHT) / 2;
        clearWidgets();

        Minecraft mc = Minecraft.getInstance();
        gameTime = mc.level != null ? mc.level.getGameTime() : 0;

        this.addRenderableWidget(Button.builder(Component.literal("X"), btn -> onClose())
                .pos(leftPos + WIDTH - 20, topPos + 2).size(16, 14).build());

        addTabButton(Component.translatable("gui.void_bank.tab_debts"), Tab.DEBTS, 8);
        addTabButton(Component.translatable("gui.void_bank.tab_borrow"), Tab.BORROW, 72);

        if (mc.player != null && mc.player.hasPermissions(2)) {
            addTabButton(Component.translatable("gui.void_bank.tab_debug"), Tab.DEBUG, 148);
        }

        // Request debt data from server on open
        PacketDistributor.sendToServer(new RequestPlayerDebtSyncPacket());

        switch (currentTab) {
            case DEBTS -> buildDebtsTab();
            case BORROW -> buildBorrowTab();
            case DEBUG -> buildDebugTab();
        }
    }

    private void addTabButton(Component label, Tab tab, int xOffset) {
        this.addRenderableWidget(Button.builder(label, btn -> switchTab(tab))
                .pos(leftPos + xOffset, topPos + TAB_Y)
                .size(60, TAB_H)
                .build());
    }

    private void switchTab(Tab tab) {
        if (currentTab == tab) return;
        currentTab = tab;
        errorText = "";
        statusText = "";
        scrollOffset = 0;
        debtScrollOffset = 0;
        debugScrollOffset = 0;
        showExtensionOverlay = false;
        extendingLoanIndex = -1;

        if (tab == Tab.DEBUG) {
            debugSnapshots.clear();
            debugLoading = true;
            debugNoPerms = false;
            PacketDistributor.sendToServer(new RequestAllDebtsPacket());
        }
        if (tab != Tab.BORROW) {
            selectedItem = ItemStack.EMPTY;
            selectedDS = 0;
            isAnalyzing = false;
            analysisTarget = ItemStack.EMPTY;
        }

        rebuildWidgets();
    }

    // ─── MY DEBTS TAB ──────────────────────────────────────────

    private void buildDebtsTab() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        currentLoans = new ArrayList<>(mc.player.getData(ModAttachments.PLAYER_DEBT).getLoans());
        if (currentLoans.isEmpty()) return;

        int y = topPos + CONTENT_Y;
        int maxVisible = (HEIGHT - CONTENT_Y - 12) / DEBT_ROW_H;

        // Extension overlay panel (shown above debt list)
        if (showExtensionOverlay && extendingLoanIndex >= 0 && extendingLoanIndex < currentLoans.size()) {
            buildExtensionOverlay();
            return;
        }

        for (int i = 0; i < Math.min(currentLoans.size() - debtScrollOffset, maxVisible); i++) {
            final int idx = i + debtScrollOffset;
            int rowY = y + i * DEBT_ROW_H;

            this.addRenderableWidget(Button.builder(Component.translatable("gui.void_bank.repay"), btn -> {
                PacketDistributor.sendToServer(new RepayLoanPacket(idx));
                statusText = "Repayment requested";
            }).pos(leftPos + WIDTH - 104, rowY + 20).size(44, 14).build());

            this.addRenderableWidget(Button.builder(Component.translatable("gui.void_bank.extend"), btn -> {
                showExtensionOverlay = true;
                extendingLoanIndex = idx;
                rebuildWidgets();
            }).pos(leftPos + WIDTH - 56, rowY + 20).size(44, 14).build());
        }

        // scroll buttons...
        if (debtScrollOffset > 0) {
            this.addRenderableWidget(Button.builder(Component.literal("^"), btn -> {
                debtScrollOffset = Math.max(0, debtScrollOffset - 1);
                rebuildWidgets();
            }).pos(leftPos + WIDTH - 20, topPos + CONTENT_Y).size(14, 12).build());
        }
        if (debtScrollOffset + maxVisible < currentLoans.size()) {
            this.addRenderableWidget(Button.builder(Component.literal("v"), btn -> {
                debtScrollOffset++;
                rebuildWidgets();
            }).pos(leftPos + WIDTH - 20, y + maxVisible * DEBT_ROW_H - 12).size(14, 12).build());
        }
    }

    private void buildExtensionOverlay() {
        LoanRecord loan = currentLoans.get(extendingLoanIndex);
        double[][] options = InterestCalculator.getExtensionOptions();
        // Align with panel: render has oy = topPos + CONTENT_Y + 12, title ends at oy + 18
        int y = topPos + CONTENT_Y + 30;

        for (int i = 0; i < options.length; i++) {
            double[] opt = options[i];
            int days = (int) opt[0];
            double multiplier = opt[1];
            double xpBase = opt[2];
            double newRate = loan.getDailyRate() * multiplier;

            Minecraft mc = Minecraft.getInstance();
            double dsScore = mc.level != null ? DifficultyScorer.calculateDS(mc.level,
                    new ItemStack(BuiltInRegistries.ITEM.get(loan.getItemId()))) : 1;
            int xpCost = InterestCalculator.getExtensionXPCost(dsScore, xpBase);

            final int optionIdx = i;
            String label = String.format("+%dd  %.0f%%/d  %d XP  [Pick]", days, newRate * 100, xpCost);

            this.addRenderableWidget(Button.builder(Component.literal(label), btn -> {
                PacketDistributor.sendToServer(new ExtendLoanPacket(extendingLoanIndex, optionIdx));
                showExtensionOverlay = false;
                extendingLoanIndex = -1;
                statusText = "Extension requested";
                rebuildWidgets();
            }).pos(leftPos + 16, y + i * 22).size(WIDTH - 32, 18).build());
        }

        this.addRenderableWidget(Button.builder(Component.literal("Cancel"), btn -> {
            showExtensionOverlay = false;
            extendingLoanIndex = -1;
            rebuildWidgets();
        }).pos(leftPos + WIDTH - 64, y + options.length * 22 + 4).size(48, 16).build());
    }

    // ─── BORROW TAB ────────────────────────────────────────────

    private void buildBorrowTab() {
        searchBox = new EditBox(this.font, leftPos + 8, topPos + CONTENT_Y, WIDTH - 16, 16,
                Component.translatable("gui.void_bank.search"));
        searchBox.setHint(Component.translatable("gui.void_bank.search"));
        if (!lastQuery.isEmpty()) searchBox.setValue(lastQuery);
        searchBox.setResponder(this::onSearchChanged);
        this.addRenderableWidget(searchBox);
        this.setFocused(searchBox);

        int listStartY = topPos + CONTENT_Y + 20;

        if (displayedItems.size() > ITEMS_PER_PAGE && scrollOffset > 0) {
            this.addRenderableWidget(Button.builder(Component.literal("^"), btn -> {
                scrollOffset = Math.max(0, scrollOffset - 1);
                rebuildWidgets();
            }).pos(leftPos + WIDTH - 24, listStartY).size(16, 12).build());
        }
        if (displayedItems.size() > ITEMS_PER_PAGE && scrollOffset + ITEMS_PER_PAGE < displayedItems.size()) {
            this.addRenderableWidget(Button.builder(Component.literal("v"), btn -> {
                scrollOffset++;
                rebuildWidgets();
            }).pos(leftPos + WIDTH - 24, listStartY + ITEMS_PER_PAGE * ITEM_ROW_H - 12).size(16, 12).build());
        }

        // Show quantity + plan buttons only when analysis is complete
        if (!isAnalyzing && !selectedItem.isEmpty() && selectedDS > 0) {
            int qtyY = topPos + CONTENT_Y + 20 + ITEMS_PER_PAGE * ITEM_ROW_H + 14;

            this.addRenderableWidget(Button.builder(Component.literal(" - "), btn -> {
                borrowQuantity = Math.max(1, borrowQuantity - 1);
                rebuildWidgets();
            }).pos(leftPos + 8, qtyY - 1).size(18, 18).build());

            this.addRenderableWidget(Button.builder(Component.literal(" + "), btn -> {
                borrowQuantity = Math.min(borrowMax, borrowQuantity + 1);
                rebuildWidgets();
            }).pos(leftPos + 140, qtyY - 1).size(18, 18).build());

            int btnY = qtyY + 22;
            addPlanButton(btnY, LoanRecord.LoanPlan.SHORT_TERM, 0);
            addPlanButton(btnY + 18, LoanRecord.LoanPlan.MEDIUM_TERM, 1);
            addPlanButton(btnY + 36, LoanRecord.LoanPlan.LONG_TERM, 2);
        }
    }

    private void addPlanButton(int y, LoanRecord.LoanPlan plan, int idx) {
        double rate = currentRates[idx];
        double days = InterestCalculator.getDeadlineDays(plan);
        String label = String.format("%s (%dd %.0f%%)", planName(plan), (int) days, rate * 100);

        this.addRenderableWidget(Button.builder(Component.literal(label), btn -> borrowItem(plan))
                .pos(leftPos + 8, y).size(WIDTH - 16, 16).build());
    }

    private static String planName(LoanRecord.LoanPlan plan) {
        return switch (plan) {
            case SHORT_TERM -> "Short";
            case MEDIUM_TERM -> "Medium";
            case LONG_TERM -> "Long";
        };
    }

    // ─── DEBUG TAB ─────────────────────────────────────────────

    private void buildDebugTab() {
    }

    // ─── SEARCH ─────────────────────────────────────────────────

    private void onSearchChanged(String query) {
        lastQuery = query;
        updateSearchResults();
        selectedItem = ItemStack.EMPTY;
        selectedDS = 0;
        isAnalyzing = false;
        analysisTarget = ItemStack.EMPTY;
        borrowQuantity = 1;
        errorText = "";
        statusText = "";
        scrollOffset = 0;
    }

    private void updateSearchResults() {
        String query = lastQuery.toLowerCase().trim();
        if (query.length() < 2) {
            displayedItems.clear();
            return;
        }

        long start = System.currentTimeMillis();
        int limit = 100;

        record ScoredItem(ItemStack stack, int score) {}
        List<ScoredItem> scored = new ArrayList<>();

        for (var entry : BuiltInRegistries.ITEM.entrySet()) {
            Item item = entry.getValue();
            String registryName = entry.getKey().location().toString().toLowerCase();
            String displayName = item.getDescription().getString().toLowerCase();

            int score = 0;

            // Exact display name match
            if (displayName.equals(query)) {
                score = 100;
            } else if (displayName.startsWith(query)) {
                // Display name starts with query
                score = 80;
            } else if (registryName.equals("minecraft:" + query)) {
                // Exact registry item name (e.g. "stone" → "minecraft:stone")
                score = 75;
            } else if (displayName.contains(" " + query) || displayName.contains(query + " ")) {
                // Whole word in display name
                score = 50;
            } else if (displayName.contains(query)) {
                score = 40;
            } else if (registryName.startsWith("minecraft:" + query)) {
                score = 30;
            } else if (registryName.contains(query)) {
                score = 10;
            }

            if (score > 0) {
                scored.add(new ScoredItem(new ItemStack(item), score));
            }
        }

        // Sort by score descending, then alphabetically
        scored.sort((a, b) -> {
            int cmp = Integer.compare(b.score, a.score);
            if (cmp == 0) {
                return a.stack.getHoverName().getString()
                        .compareToIgnoreCase(b.stack.getHoverName().getString());
            }
            return cmp;
        });

        displayedItems = new ArrayList<>();
        for (int i = 0; i < Math.min(limit, scored.size()); i++) {
            displayedItems.add(scored.get(i).stack);
        }

        long elapsed = System.currentTimeMillis() - start;
        VoidBank.LOGGER.debug("[GUI] search '{}' → {} results ({}ms)", query, displayedItems.size(), elapsed);
    }

    // ─── ITEM SELECTION (deferred DS) ──────────────────────────

    private void selectItem(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || stack.isEmpty()) return;

        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        VoidBank.LOGGER.debug("[GUI] item clicked: {}", itemId);

        // Fast checks first (denylist, survival) — these block immediately
        if (DenylistConfig.isDenylisted(stack)) {
            VoidBank.LOGGER.debug("[GUI] {} is denylisted, blocking", itemId);
            selectedItem = ItemStack.EMPTY;
            selectedDS = 0;
            isAnalyzing = false;
            errorText = Component.translatable("gui.void_bank.denylisted").getString();
            rebuildWidgets();
            return;
        }

        if (!DenylistConfig.isAllowlisted(stack) && !SurvivalDetector.isObtainableInSurvival(mc.level, stack)) {
            VoidBank.LOGGER.debug("[GUI] {} not obtainable in survival, blocking", itemId);
            selectedItem = ItemStack.EMPTY;
            selectedDS = 0;
            isAnalyzing = false;
            errorText = Component.translatable("gui.void_bank.not_obtainable").getString();
            rebuildWidgets();
            return;
        }

        // Defer DS computation to tick() — show "Analyzing..." meanwhile
        selectedItem = stack;
        selectedDS = 0;
        isAnalyzing = true;
        analysisTarget = stack;
        errorText = "";
        statusText = "";
        rebuildWidgets();
    }

    private void finishAnalysis() {
        if (!isAnalyzing || analysisTarget.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(analysisTarget.getItem());
        VoidBank.LOGGER.debug("[GUI] starting DS analysis for: {}", itemId);

        selectedDS = DifficultyScorer.calculateDS(mc.level, analysisTarget);
        currentRates = InterestCalculator.getLoanRates(selectedDS);
        currentMaxBorrow = InterestCalculator.getMaxBorrowAmounts(analysisTarget.getMaxStackSize());
        borrowMax = currentMaxBorrow[0];
        borrowQuantity = Math.min(16, borrowMax);

        VoidBank.LOGGER.debug("[GUI] analysis complete: {} DS={} rates=[{},{},{}]% max=[{},{},{}]",
                itemId, String.format("%.1f", selectedDS),
                String.format("%.0f", currentRates[0] * 100),
                String.format("%.0f", currentRates[1] * 100),
                String.format("%.0f", currentRates[2] * 100),
                currentMaxBorrow[0], currentMaxBorrow[1], currentMaxBorrow[2]);

        isAnalyzing = false;
        analysisTarget = ItemStack.EMPTY;
        rebuildWidgets();
    }

    private void borrowItem(LoanRecord.LoanPlan plan) {
        if (selectedItem.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(selectedItem.getItem());
        int amount = Math.min(borrowQuantity, borrowMax);

        VoidBank.LOGGER.debug("[GUI] borrow request: {} x{} plan={}", itemId, amount, plan);
        PacketDistributor.sendToServer(new BorrowItemPacket(itemId, amount, plan.name()));
        statusText = "Borrowed " + amount + " " + selectedItem.getHoverName().getString();
    }

    // ─── TICK ───────────────────────────────────────────────────

    @Override
    public void tick() {
        super.tick();
        refreshTimer++;

        if (isAnalyzing && !analysisTarget.isEmpty()) {
            finishAnalysis();
        }

        if (refreshTimer % 20 == 0) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) gameTime = mc.level.getGameTime();
            if (currentTab == Tab.DEBTS) rebuildWidgets();
        }
    }

    // ─── RENDER ─────────────────────────────────────────────────

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        int x = leftPos;
        int y = topPos;

        g.fill(x, y, x + WIDTH, y + HEIGHT, 0xCC000000);
        g.fill(x, y, x + WIDTH, y + TAB_Y, 0xFF333333);
        g.fill(x, y + TAB_Y, x + WIDTH, y + TAB_Y + TAB_H, 0xFF222233);

        g.drawString(this.font, Component.translatable("gui.void_bank.title"), x + 4, y + 2, 0xFFFFFF);

        int tabX = switch (currentTab) {
            case DEBTS -> 8;
            case BORROW -> 72;
            case DEBUG -> 148;
        };
        g.fill(x + tabX, y + TAB_Y, x + tabX + 60, y + TAB_Y + TAB_H, 0xFF444466);

        g.fill(x, y + CONTENT_Y - 2, x + WIDTH, y + CONTENT_Y - 1, 0xFF444444);

        switch (currentTab) {
            case DEBTS -> renderDebtsTab(g, mouseX, mouseY);
            case BORROW -> renderBorrowTab(g, mouseX, mouseY);
            case DEBUG -> renderDebugTab(g, mouseX, mouseY);
        }

        if (!errorText.isEmpty()) {
            g.drawString(this.font, errorText, x + 8, y + HEIGHT - 12, 0xFF5555);
        } else if (!statusText.isEmpty()) {
            g.drawString(this.font, statusText, x + 8, y + HEIGHT - 12, 0x55FF55);
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && currentTab == Tab.DEBTS) {
            var debtData = mc.player.getData(ModAttachments.PLAYER_DEBT);
            if (debtData.hasPenalty()) {
                String penalty = switch (debtData.getPenaltyLevel()) {
                    case 1 -> Component.translatable("gui.void_bank.penalty_light").getString();
                    case 2 -> Component.translatable("gui.void_bank.penalty_medium").getString();
                    case 3 -> Component.translatable("gui.void_bank.penalty_heavy").getString();
                    default -> "";
                };
                if (!penalty.isEmpty()) {
                    g.drawString(this.font, "⚠ " + penalty, x + 8, y + HEIGHT - 24, 0xFFAA00);
                }
            }
        }
    }

    private void renderDebtsTab(GuiGraphics g, int mouseX, int mouseY) {
        int x = leftPos;
        int sy = topPos + CONTENT_Y;

        if (currentLoans.isEmpty()) {
            if (!showExtensionOverlay) {
                g.drawString(this.font, Component.translatable("gui.void_bank.no_debts"),
                        x + 8, sy + 4, 0x888888);
            }
            return;
        }

        // Extension overlay — covers full content area
        if (showExtensionOverlay && extendingLoanIndex >= 0 && extendingLoanIndex < currentLoans.size()) {
            LoanRecord loan = currentLoans.get(extendingLoanIndex);
            var item = BuiltInRegistries.ITEM.get(loan.getItemId());
            String itemName = item != null ? item.getDescription().getString() : loan.getItemId().toString();

            int oy = sy + 12;
            // Fully opaque backdrop
            g.fill(x, oy - 12, x + WIDTH, topPos + HEIGHT, 0xFF0D0D1A);
            // Panel
            g.fill(x + 8, oy, x + WIDTH - 8, oy + 104, 0xFF1E1E3A);
            g.fill(x + 8, oy, x + WIDTH - 8, oy + 18, 0xFF3A3A5C);
            // Title
            g.drawString(this.font, "Extend: " + itemName + " x" + loan.getCount(),
                    x + 14, oy + 5, 0xFFFF55);
            g.drawString(this.font, "Current: " + String.format("%.0f%%/d", loan.getDailyRate() * 100),
                    x + 160, oy + 5, 0xAAAAAA);
            return;
        }

        int maxVisible = (HEIGHT - CONTENT_Y - 12) / DEBT_ROW_H;

        for (int i = 0; i < Math.min(currentLoans.size() - debtScrollOffset, maxVisible); i++) {
            LoanRecord loan = currentLoans.get(i + debtScrollOffset);
            int rowY = sy + i * DEBT_ROW_H;

            int bgColor = (i % 2 == 0) ? 0x22000000 : 0x33000000;
            g.fill(x + 4, rowY, x + WIDTH - 4, rowY + DEBT_ROW_H, bgColor);

            Item item = BuiltInRegistries.ITEM.get(loan.getItemId());
            if (item != null) {
                ItemStack icon = new ItemStack(item);
                g.renderItem(icon, x + 8, rowY + 2);
                g.drawString(this.font, icon.getHoverName().getString() + " x" + loan.getCount(),
                        x + 26, rowY + 4, 0xFFFFFF);
            }

            double daysLeft = loan.getDaysLeft(gameTime);
            boolean overdue = daysLeft <= 0;
            int textColor = overdue ? 0xFF5555 : 0xAAAAAA;

            String daysStr = overdue ? "OVERDUE" : String.format("%.1fd", daysLeft);
            String line2 = String.format("Rate: %.0f%%, %s (%.1fd ago)",
                    loan.getDailyRate() * 100, daysStr, loan.getDaysElapsed(gameTime));
            g.drawString(this.font, line2, x + 26, rowY + 16, textColor);

            String oweText = "Owe: " + loan.getTotalDue(gameTime) + " items";
            g.drawString(this.font, oweText, x + 26, rowY + 28, 0xFFCC66);
        }
    }

    private void renderBorrowTab(GuiGraphics g, int mouseX, int mouseY) {
        int x = leftPos;
        int listStartY = topPos + CONTENT_Y + 20;

        for (int i = 0; i < Math.min(displayedItems.size() - scrollOffset, ITEMS_PER_PAGE); i++) {
            ItemStack stack = displayedItems.get(i + scrollOffset);
            int rowY = listStartY + i * ITEM_ROW_H;

            boolean hovered = mouseX >= x + 4 && mouseX <= x + WIDTH - 24 &&
                    mouseY >= rowY && mouseY <= rowY + ITEM_ROW_H;
            boolean selected = !selectedItem.isEmpty() && selectedItem.getItem() == stack.getItem();

            if (selected) {
                g.fill(x + 4, rowY, x + WIDTH - 24, rowY + ITEM_ROW_H, 0x44666688);
            } else if (hovered) {
                g.fill(x + 4, rowY, x + WIDTH - 24, rowY + ITEM_ROW_H, 0x44FFFFFF);
            }

            g.renderItem(stack, x + 8, rowY);
            g.drawString(this.font, stack.getHoverName().getString(), x + 26, rowY + 4, 0xFFFFFF);
        }

        // Selected item area — shows either "Analyzing..." or analysis results
        int infoY = listStartY + ITEMS_PER_PAGE * ITEM_ROW_H + 4;

        if (isAnalyzing && !analysisTarget.isEmpty()) {
            // Loading animation
            String frame = LOADING_FRAMES[(refreshTimer / 3) % LOADING_FRAMES.length];
            String name = analysisTarget.getHoverName().getString();
            g.drawString(this.font, frame + " Analyzing " + name + " ...",
                    x + 8, infoY, 0xFFCC44);
        } else if (!selectedItem.isEmpty() && selectedDS > 0) {
            g.drawString(this.font, String.format("Selected: %s  DS: %.0f",
                            selectedItem.getHoverName().getString(), selectedDS),
                    x + 8, infoY, 0xFFFFFF);

            int qtyY = infoY + 14;
            g.drawString(this.font, String.format("Quantity: %d / %d", borrowQuantity, borrowMax),
                    x + 32, qtyY, 0xFFFFFF);
        }
    }

    private void renderDebugTab(GuiGraphics g, int mouseX, int mouseY) {
        int x = leftPos;
        int sy = topPos + CONTENT_Y;

        g.drawString(this.font, "All Player Debts", x + 8, sy, 0xFFAA00);

        if (debugLoading) {
            g.drawString(this.font, "Loading...", x + 8, sy + 14, 0x888888);
            return;
        }

        if (debugNoPerms) {
            g.drawString(this.font, Component.translatable("gui.void_bank.debug_no_perms").getString(),
                    x + 8, sy + 14, 0xFF5555);
            return;
        }

        if (debugSnapshots.isEmpty()) {
            g.drawString(this.font, "No data received", x + 8, sy + 14, 0x888888);
            return;
        }

        int rowY = sy + 16;
        for (var snap : debugSnapshots) {
            int rY = rowY;

            if (snap.loans().isEmpty()) {
                g.drawString(this.font, snap.playerName() + " - no debts",
                        x + 8, rY, 0x888888);
                rowY += 14;
            } else {
                g.drawString(this.font, snap.playerName() + " (" + snap.loans().size() + " loans)",
                        x + 8, rY, 0x55FF55);
                rowY += 12;

                for (var loan : snap.loans()) {
                    Item item = BuiltInRegistries.ITEM.get(loan.itemId());
                    String itemName = item != null ? item.getDescription().getString() : loan.itemId().toString();
                    String loanLine = String.format("  %s x%d  %.0f%%/d  %s  %.1fd ago",
                            itemName, loan.count(), loan.dailyRate() * 100,
                            loan.planName(), loan.daysElapsed());
                    g.drawString(this.font, loanLine, x + 8, rowY, 0xAAAAAA);
                    rowY += 10;
                }
                rowY += 4;
            }

            if (rowY > topPos + HEIGHT - 16) break;
        }
    }

    // ─── INPUT ──────────────────────────────────────────────────

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = leftPos;

        if (currentTab == Tab.BORROW && !displayedItems.isEmpty()) {
            int listStartY = topPos + CONTENT_Y + 20;
            for (int i = 0; i < Math.min(displayedItems.size() - scrollOffset, ITEMS_PER_PAGE); i++) {
                int rowY = listStartY + i * ITEM_ROW_H;
                if (mouseX >= x + 4 && mouseX <= x + WIDTH - 24 &&
                        mouseY >= rowY && mouseY <= rowY + ITEM_ROW_H) {
                    selectItem(displayedItems.get(i + scrollOffset));
                    return true;
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (currentTab == Tab.BORROW && !displayedItems.isEmpty()) {
            int listStartY = topPos + CONTENT_Y + 20;
            int listEndY = listStartY + ITEMS_PER_PAGE * ITEM_ROW_H;
            if (mouseX >= leftPos + 4 && mouseX <= leftPos + WIDTH - 24 &&
                    mouseY >= listStartY && mouseY <= listEndY) {
                if (scrollY > 0) {
                    scrollOffset = Math.max(0, scrollOffset - 1);
                } else if (scrollY < 0) {
                    int maxOffset = Math.max(0, displayedItems.size() - ITEMS_PER_PAGE);
                    scrollOffset = Math.min(maxOffset, scrollOffset + 1);
                }
                rebuildWidgets();
                return true;
            }
        }
        if (currentTab == Tab.DEBTS && !currentLoans.isEmpty()) {
            int maxVisible = (HEIGHT - CONTENT_Y - 12) / DEBT_ROW_H;
            int maxDebtOffset = Math.max(0, currentLoans.size() - maxVisible);
            if (mouseX >= leftPos + 4 && mouseX <= leftPos + WIDTH - 4 &&
                    mouseY >= topPos + CONTENT_Y && mouseY <= topPos + CONTENT_Y + maxVisible * DEBT_ROW_H) {
                if (scrollY > 0) {
                    debtScrollOffset = Math.max(0, debtScrollOffset - 1);
                } else if (scrollY < 0) {
                    debtScrollOffset = Math.min(maxDebtOffset, debtScrollOffset + 1);
                }
                rebuildWidgets();
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ─── CLIENT-SIDE PACKET RECEPTION ──────────────────────────

    public void receiveAllDebtsData(AllDebtsDataPacket data) {
        debugLoading = false;
        debugSnapshots = data.snapshots();
        if (data.snapshots().isEmpty()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && !mc.player.hasPermissions(2)) {
                debugNoPerms = true;
            }
        }
        rebuildWidgets();
    }

    public void receiveRepayResult(RepayResultPacket data) {
        if (data.success()) {
            statusText = data.message();
            errorText = "";
        } else {
            errorText = data.message();
            statusText = "";
        }
        rebuildWidgets();
    }

    public void receiveExtendResult(ExtendResultPacket data) {
        if (data.success()) {
            statusText = data.message();
            errorText = "";
        } else {
            errorText = data.message();
            statusText = "";
        }
        showExtensionOverlay = false;
        extendingLoanIndex = -1;
        rebuildWidgets();
    }

    /** Called from network handler to refresh after sync */
    public void refreshDebts() {
        rebuildWidgets();
    }
}
