package com.julihyro.jke.api.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * Fluent GUI Widget Builder exposed via jke-api.
 * Uses vanilla-synced classic Minecraft styling by default via {@link Engine}.
 * Addon developers can subclass {@link Engine} and override individual drawing or color methods
 * to apply their own visual theme without rewriting widget layout or input handling.
 */
public final class JkeWidgetBuilder {
    public static final Engine DEFAULT_ENGINE = new Engine();

    private JkeWidgetBuilder() {}

    /**
     * Overridable rendering engine used by {@link JkeWidgetBuilder}.
     * Subclass this in an addon to customize panels, buttons, tabs, progress bars, slots, or text colors.
     */
    public static class Engine {
        public void drawPanel(JkeCanvas canvas, int x, int y, int width, int height, String title) {
            canvas.drawPanel(x, y, width, height);
            if (title != null && !title.isEmpty()) {
                canvas.drawText(title, x + 8, y + 6, titleTextColor(), useTextShadow());
            }
        }

        public void drawInnerPanel(JkeCanvas canvas, int x, int y, int width, int height) {
            canvas.drawInnerPanel(x, y, width, height);
        }

        public void drawEnergyBar(JkeCanvas canvas, int x, int y, int width, int height, double ratio, boolean vertical) {
            if (vertical) {
                canvas.drawEnergyBarVertical(x, y, width, height, ratio);
            } else {
                canvas.drawEnergyBarHorizontal(x, y, width, height, ratio);
            }
        }

        public void drawButton(JkeCanvas canvas, int x, int y, int width, int height, String label, boolean active, boolean hovered) {
            canvas.drawButton(x, y, width, height, active, hovered);
            int textY = y + (height - canvas.getFontHeight()) / 2 + 1;
            int color = active ? activeButtonTextColor() : (hovered ? hoverButtonTextColor() : buttonTextColor());
            boolean shadow = active || buttonTextShadow();
            canvas.drawCenteredText(label, x + width / 2, textY, color, shadow);
        }

        public void drawToggle(JkeCanvas canvas, int x, int y, int width, int height, String label, boolean state, boolean hovered) {
            canvas.drawButton(x, y, width, height, state, hovered);
            int textY = y + (height - canvas.getFontHeight()) / 2 + 1;
            String status = state ? "ON" : "OFF";
            int labelColor = state ? activeButtonTextColor() : buttonTextColor();
            int statusColor = state ? JkeTheme.BAR_END : JkeTheme.TEXT_SECONDARY;
            boolean shadow = state || buttonTextShadow();
            canvas.drawText(label, x + 6, textY, labelColor, shadow);
            int sw = canvas.getTextWidth(status);
            canvas.drawText(status, x + width - sw - 6, textY, statusColor, shadow);
        }

        public void drawTab(JkeCanvas canvas, int x, int y, int width, int height,
                            String label, int index, int totalCount, boolean active, boolean hovered) {
            canvas.drawTab(x, y, width, height, index, totalCount, active, hovered);
            int textY = y + (active ? 0 : 1) + (height - canvas.getFontHeight()) / 2 + 1;
            int color = active ? primaryTextColor() : (hovered ? primaryTextColor() : secondaryTextColor());
            canvas.drawCenteredText(label, x + width / 2, textY, color, useTextShadow());
        }

        public void drawSlotFrame(JkeCanvas canvas, int x, int y) {
            canvas.drawSlotFrame(x, y);
        }

        public int slotBorderColor(SlotRole role) {
            return role == null ? 0 : role.getBorderColorArgb();
        }

        public void drawColoredSlot(JkeCanvas canvas, int x, int y, SlotRole role) {
            drawColoredSlot(canvas, x, y, role, role != null ? role.getIconTexture() : null);
        }

        public void drawColoredSlot(JkeCanvas canvas, int x, int y, SlotRole role, String iconOverride) {
            canvas.drawSlotFrame(x, y);
            int color = slotBorderColor(role);
            if (((color >>> 24) & 0xFF) > 0) {
                canvas.drawBorder(x, y, 18, 18, 1, color);
            }
            if (iconOverride != null && !iconOverride.isEmpty()) {
                canvas.drawIcon(iconOverride, x + 1, y + 1, 16, 16);
            }
        }

        public void drawListContainer(JkeCanvas canvas, int x, int y, int width, int height) {
            canvas.drawRecessedBevel(x, y, width, height, JkeTheme.PANEL_INNER);
        }

        public void drawListRow(JkeCanvas canvas, int x, int y, int width, int rowHeight,
                                ListItem item, boolean selected, boolean hovered) {
            if (selected) {
                canvas.fillRect(x, y, width, rowHeight, JkeTheme.LIST_ROW_SELECTED);
            } else if (hovered) {
                canvas.fillRect(x, y, width, rowHeight, JkeTheme.LIST_ROW_HOVER);
            }

            int iconSize = Math.max(10, rowHeight - 6);
            canvas.drawCardIcon(item.id(), x + 3, y + (rowHeight - iconSize) / 2, iconSize, item.accentColorArgb(), false);

            int ty = y + (rowHeight - canvas.getFontHeight()) / 2 + 1;
            int labelColor = selected ? JkeTheme.TEXT_ON_DARK : primaryTextColor();
            int badgeColor = selected ? JkeTheme.BAR_END : secondaryTextColor();
            String badge = item.badge() == null ? "" : item.badge();
            int bw = canvas.getTextWidth(badge);
            int labelX = x + rowHeight;
            int maxLabelW = Math.max(0, width - rowHeight - bw - 10);
            String label = item.label() == null ? "" : item.label();
            if (maxLabelW > 0 && canvas.getTextWidth(label) > maxLabelW) {
                String ell = "...";
                int ellW = canvas.getTextWidth(ell);
                while (!label.isEmpty() && canvas.getTextWidth(label) + ellW > maxLabelW) {
                    label = label.substring(0, label.length() - 1);
                }
                label = label + ell;
            }
            canvas.drawText(label, labelX, ty, labelColor, selected);
            canvas.drawText(badge, x + width - bw - 4, ty, badgeColor, selected);
        }

        public void drawScrollbar(JkeCanvas canvas, int trackX, int trackY, int trackW, int trackH,
                                  int thumbY, int thumbH, boolean dragging) {
            canvas.fillRect(trackX, trackY, trackW, trackH, 0xFF6B6B6B);
            int thumbColor = dragging ? JkeTheme.BAR_MID : JkeTheme.VANILLA_BG;
            canvas.fillRect(trackX, thumbY, trackW, thumbH, thumbColor);
            canvas.fillRect(trackX, thumbY, trackW - 1, 1, JkeTheme.VANILLA_HIGHLIGHT);
            canvas.fillRect(trackX, thumbY, 1, thumbH - 1, JkeTheme.VANILLA_HIGHLIGHT);
            canvas.fillRect(trackX + 1, thumbY + thumbH - 1, trackW - 1, 1, JkeTheme.VANILLA_SHADOW);
            canvas.fillRect(trackX + trackW - 1, thumbY + 1, 1, thumbH - 1, JkeTheme.VANILLA_SHADOW);
        }

        public int primaryTextColor() {
            return JkeTheme.TEXT_PRIMARY;
        }

        public int secondaryTextColor() {
            return JkeTheme.TEXT_SECONDARY;
        }

        public int titleTextColor() {
            return JkeTheme.TEXT_PRIMARY;
        }

        public int buttonTextColor() {
            return JkeTheme.TEXT_ON_DARK;
        }

        public int hoverButtonTextColor() {
            return JkeTheme.BAR_END;
        }

        public int activeButtonTextColor() {
            return JkeTheme.TEXT_ON_DARK;
        }

        public boolean useTextShadow() {
            return false;
        }

        public boolean buttonTextShadow() {
            return true;
        }
    }

    public static ScopedFactory withEngine(Engine engine) {
        return new ScopedFactory(engine != null ? engine : DEFAULT_ENGINE);
    }

    public static final class ScopedFactory {
        private final Engine engine;

        private ScopedFactory(Engine engine) {
            this.engine = engine;
        }

        public PanelBuilder panel(int x, int y, int width, int height) {
            return new PanelBuilder(x, y, width, height, engine);
        }

        public JkeWidget label(int x, int y, Supplier<String> textSupplier) {
            return JkeWidgetBuilder.label(x, y, textSupplier, engine.primaryTextColor(), engine.useTextShadow());
        }

        public JkeWidget label(int x, int y, Supplier<String> textSupplier, int colorArgb) {
            return JkeWidgetBuilder.label(x, y, textSupplier, colorArgb, engine.useTextShadow());
        }

        public JkeWidget labelRight(int rightX, int y, Supplier<String> textSupplier, int colorArgb) {
            return JkeWidgetBuilder.labelRight(rightX, y, textSupplier, colorArgb, engine.useTextShadow());
        }

        public JkeWidget energyBar(int x, int y, int width, int height,
                                   DoubleSupplier ratioSupplier,
                                   Supplier<List<String>> tooltipSupplier) {
            return JkeWidgetBuilder.energyBar(x, y, width, height, ratioSupplier, tooltipSupplier, false, engine);
        }

        public JkeWidget energyBarVertical(int x, int y, int width, int height,
                                           DoubleSupplier ratioSupplier,
                                           Supplier<List<String>> tooltipSupplier) {
            return JkeWidgetBuilder.energyBar(x, y, width, height, ratioSupplier, tooltipSupplier, true, engine);
        }

        public JkeWidget button(int x, int y, int width, int height, String label, Runnable onClick) {
            return JkeWidgetBuilder.button(x, y, width, height, () -> label, () -> true, onClick, engine);
        }

        public JkeWidget button(int x, int y, int width, int height,
                                Supplier<String> labelSupplier,
                                BooleanSupplier visibleSupplier,
                                Runnable onClick) {
            return JkeWidgetBuilder.button(x, y, width, height, labelSupplier, visibleSupplier, onClick, engine);
        }

        public JkeWidget toggle(int x, int y, int width, int height,
                                String label,
                                BooleanSupplier stateSupplier,
                                Consumer<Boolean> onToggle) {
            return JkeWidgetBuilder.toggle(x, y, width, height, label, stateSupplier, onToggle, engine);
        }

        public JkeWidget tabBar(int x, int y, int tabWidth, int tabHeight,
                                List<String> tabs,
                                IntSupplier activeIndexSupplier,
                                IntConsumer onSelectTab) {
            return JkeWidgetBuilder.tabBar(x, y, tabWidth, tabHeight, tabs, activeIndexSupplier, onSelectTab, engine);
        }

        public JkeWidget scrollList(int x, int y, int width, int height, int rowHeight,
                                    Supplier<List<ListItem>> itemsSupplier,
                                    Supplier<String> selectedIdSupplier,
                                    Consumer<String> onSelect) {
            return JkeWidgetBuilder.scrollList(x, y, width, height, rowHeight, itemsSupplier, selectedIdSupplier, onSelect, engine);
        }
    }

    public static PanelBuilder panel(int x, int y, int width, int height) {
        return new PanelBuilder(x, y, width, height, DEFAULT_ENGINE);
    }

    public static JkeWidget label(int x, int y, Supplier<String> textSupplier) {
        return label(x, y, textSupplier, DEFAULT_ENGINE.primaryTextColor(), DEFAULT_ENGINE.useTextShadow());
    }

    public static JkeWidget label(int x, int y, Supplier<String> textSupplier, int colorArgb) {
        return label(x, y, textSupplier, colorArgb, DEFAULT_ENGINE.useTextShadow());
    }

    public static JkeWidget label(int x, int y, Supplier<String> textSupplier, int colorArgb, boolean shadow) {
        return new SimpleWidget(x, y, 0, 10) {
            @Override
            public void render(JkeCanvas canvas, int mouseX, int mouseY, float partialTick) {
                if (!isVisible()) return;
                canvas.drawText(textSupplier.get(), getX(), getY(), colorArgb, shadow);
            }
        };
    }

    public static JkeWidget label(int x, int y, Supplier<String> textSupplier, IntSupplier colorSupplier) {
        return label(x, y, textSupplier, colorSupplier, DEFAULT_ENGINE.useTextShadow());
    }

    public static JkeWidget label(int x, int y, Supplier<String> textSupplier, IntSupplier colorSupplier, boolean shadow) {
        return new SimpleWidget(x, y, 0, 10) {
            @Override
            public void render(JkeCanvas canvas, int mouseX, int mouseY, float partialTick) {
                if (!isVisible()) return;
                canvas.drawText(textSupplier.get(), getX(), getY(), colorSupplier.getAsInt(), shadow);
            }
        };
    }

    public static JkeWidget labelRight(int rightX, int y, Supplier<String> textSupplier, int colorArgb, boolean shadow) {
        return new SimpleWidget(rightX, y, 0, 10) {
            @Override
            public void render(JkeCanvas canvas, int mouseX, int mouseY, float partialTick) {
                if (!isVisible()) return;
                String text = textSupplier.get();
                int w = canvas.getTextWidth(text);
                canvas.drawText(text, getX() - w, getY(), colorArgb, shadow);
            }
        };
    }

    public static JkeWidget energyBar(int x, int y, int width, int height,
                                      DoubleSupplier ratioSupplier,
                                      Supplier<List<String>> tooltipSupplier) {
        return energyBar(x, y, width, height, ratioSupplier, tooltipSupplier, false, DEFAULT_ENGINE);
    }

    public static JkeWidget energyBar(int x, int y, int width, int height, DoubleSupplier ratioSupplier) {
        return energyBar(x, y, width, height, ratioSupplier, null, false, DEFAULT_ENGINE);
    }

    public static JkeWidget energyBarVertical(int x, int y, int width, int height,
                                              DoubleSupplier ratioSupplier,
                                              Supplier<List<String>> tooltipSupplier) {
        return energyBar(x, y, width, height, ratioSupplier, tooltipSupplier, true, DEFAULT_ENGINE);
    }

    private static JkeWidget energyBar(int x, int y, int width, int height,
                                       DoubleSupplier ratioSupplier,
                                       Supplier<List<String>> tooltipSupplier,
                                       boolean vertical,
                                       Engine engine) {
        return new SimpleWidget(x, y, width, height) {
            @Override
            public void render(JkeCanvas canvas, int mouseX, int mouseY, float partialTick) {
                if (!isVisible()) return;
                engine.drawEnergyBar(canvas, getX(), getY(), getWidth(), getHeight(), ratioSupplier.getAsDouble(), vertical);
                if (tooltipSupplier != null && isHovered(mouseX, mouseY)) {
                    List<String> lines = tooltipSupplier.get();
                    if (lines != null && !lines.isEmpty()) {
                        canvas.drawTooltip(lines, mouseX, mouseY);
                    }
                }
            }
        };
    }

    public static JkeWidget button(int x, int y, int width, int height, String label, Runnable onClick) {
        return button(x, y, width, height, () -> label, () -> true, onClick, DEFAULT_ENGINE);
    }

    public static JkeWidget button(int x, int y, int width, int height,
                                   Supplier<String> labelSupplier,
                                   BooleanSupplier visibleSupplier,
                                   Runnable onClick) {
        return button(x, y, width, height, labelSupplier, visibleSupplier, onClick, DEFAULT_ENGINE);
    }

    private static JkeWidget button(int x, int y, int width, int height,
                                    Supplier<String> labelSupplier,
                                    BooleanSupplier visibleSupplier,
                                    Runnable onClick,
                                    Engine engine) {
        return new SimpleWidget(x, y, width, height) {
            @Override
            public boolean isVisible() {
                return visibleSupplier.getAsBoolean();
            }

            @Override
            public void render(JkeCanvas canvas, int mouseX, int mouseY, float partialTick) {
                if (!isVisible()) return;
                boolean hovered = isHovered(mouseX, mouseY);
                engine.drawButton(canvas, getX(), getY(), getWidth(), getHeight(), labelSupplier.get(), false, hovered);
            }

            @Override
            public boolean mouseClicked(int mouseX, int mouseY, int button) {
                if (button == 0 && isHovered(mouseX, mouseY)) {
                    onClick.run();
                    return true;
                }
                return false;
            }
        };
    }

    public static JkeWidget toggle(int x, int y, int width, int height,
                                   String label,
                                   BooleanSupplier stateSupplier,
                                   Consumer<Boolean> onToggle) {
        return toggle(x, y, width, height, label, stateSupplier, onToggle, DEFAULT_ENGINE);
    }

    private static JkeWidget toggle(int x, int y, int width, int height,
                                    String label,
                                    BooleanSupplier stateSupplier,
                                    Consumer<Boolean> onToggle,
                                    Engine engine) {
        return new SimpleWidget(x, y, width, height) {
            @Override
            public void render(JkeCanvas canvas, int mouseX, int mouseY, float partialTick) {
                if (!isVisible()) return;
                boolean state = stateSupplier.getAsBoolean();
                boolean hovered = isHovered(mouseX, mouseY);
                engine.drawToggle(canvas, getX(), getY(), getWidth(), getHeight(), label, state, hovered);
            }

            @Override
            public boolean mouseClicked(int mouseX, int mouseY, int button) {
                if (button == 0 && isHovered(mouseX, mouseY)) {
                    onToggle.accept(!stateSupplier.getAsBoolean());
                    return true;
                }
                return false;
            }
        };
    }

    public static JkeWidget tabBar(int x, int y, int tabWidth, int tabHeight,
                                   List<String> tabs,
                                   IntSupplier activeIndexSupplier,
                                   IntConsumer onSelectTab) {
        return tabBar(x, y, tabWidth, tabHeight, tabs, activeIndexSupplier, onSelectTab, DEFAULT_ENGINE);
    }

    private static JkeWidget tabBar(int x, int y, int tabWidth, int tabHeight,
                                    List<String> tabs,
                                    IntSupplier activeIndexSupplier,
                                    IntConsumer onSelectTab,
                                    Engine engine) {
        return new SimpleWidget(x, y, tabs.size() * (tabWidth + 2), tabHeight) {
            @Override
            public void render(JkeCanvas canvas, int mouseX, int mouseY, float partialTick) {
                if (!isVisible()) return;
                int active = activeIndexSupplier.getAsInt();
                for (int i = 0; i < tabs.size(); i++) {
                    int tx = getX() + i * (tabWidth + 2);
                    boolean isActive = i == active;
                    boolean hovered = mouseX >= tx && mouseX < tx + tabWidth
                            && mouseY >= getY() && mouseY < getY() + tabHeight;
                    engine.drawTab(canvas, tx, getY(), tabWidth, tabHeight, tabs.get(i), i, tabs.size(), isActive, hovered);
                }
            }

            @Override
            public boolean mouseClicked(int mouseX, int mouseY, int button) {
                if (button != 0 || !isHovered(mouseX, mouseY)) return false;
                for (int i = 0; i < tabs.size(); i++) {
                    int tx = getX() + i * (tabWidth + 2);
                    if (mouseX >= tx && mouseX < tx + tabWidth) {
                        onSelectTab.accept(i);
                        return true;
                    }
                }
                return false;
            }
        };
    }

    public record ListItem(String id, String label, String badge, int accentColorArgb) {}

    public static JkeWidget scrollList(int x, int y, int width, int height, int rowHeight,
                                       Supplier<List<ListItem>> itemsSupplier,
                                       Supplier<String> selectedIdSupplier,
                                       Consumer<String> onSelect) {
        return scrollList(x, y, width, height, rowHeight, itemsSupplier, selectedIdSupplier, onSelect, DEFAULT_ENGINE);
    }

    private static JkeWidget scrollList(int x, int y, int width, int height, int rowHeight,
                                        Supplier<List<ListItem>> itemsSupplier,
                                        Supplier<String> selectedIdSupplier,
                                        Consumer<String> onSelect,
                                        Engine engine) {
        return new SimpleWidget(x, y, width, height) {
            private static final int SCROLLBAR_W = 6;
            private int scrollOffset = 0;
            private boolean draggingScrollbar = false;

            private int innerHeight() {
                return Math.max(1, getHeight() - 2);
            }

            private int maxScroll(int itemCount) {
                return Math.max(0, itemCount * rowHeight - innerHeight());
            }

            private void setScrollFromMouseY(int mouseY, int itemCount) {
                int max = maxScroll(itemCount);
                if (max <= 0) {
                    scrollOffset = 0;
                    return;
                }
                int trackH = innerHeight();
                int thumbH = Math.max(12, (int) ((double) trackH * trackH / (itemCount * rowHeight)));
                int travel = Math.max(1, trackH - thumbH);
                int relY = mouseY - (getY() + 1) - thumbH / 2;
                float t = Math.max(0.0f, Math.min(1.0f, (float) relY / travel));
                scrollOffset = Math.round(t * max);
            }

            @Override
            public void render(JkeCanvas canvas, int mouseX, int mouseY, float partialTick) {
                if (!isVisible()) return;
                engine.drawListContainer(canvas, getX(), getY(), getWidth(), getHeight());
                List<ListItem> items = itemsSupplier.get();
                String selectedId = selectedIdSupplier.get();

                int max = maxScroll(items.size());
                if (scrollOffset > max) scrollOffset = max;
                if (scrollOffset < 0) scrollOffset = 0;

                boolean showBar = max > 0;
                int contentW = getWidth() - 2 - (showBar ? SCROLLBAR_W : 0);

                canvas.pushScissor(getX() + 1, getY() + 1, contentW, innerHeight());
                for (int i = 0; i < items.size(); i++) {
                    ListItem item = items.get(i);
                    int ry = getY() + 1 + i * rowHeight - scrollOffset;
                    if (ry + rowHeight < getY() || ry > getY() + getHeight()) continue;

                    boolean selected = item.id().equals(selectedId);
                    boolean hovered = mouseX >= getX() + 1 && mouseX < getX() + 1 + contentW
                            && mouseY >= ry && mouseY < ry + rowHeight;
                    engine.drawListRow(canvas, getX() + 1, ry, contentW, rowHeight, item, selected, hovered);
                }
                canvas.popScissor();

                if (showBar) {
                    int trackX = getX() + getWidth() - 1 - SCROLLBAR_W;
                    int trackY = getY() + 1;
                    int trackH = innerHeight();
                    int totalH = items.size() * rowHeight;
                    int thumbH = Math.max(12, (int) ((double) trackH * trackH / totalH));
                    int travel = Math.max(1, trackH - thumbH);
                    int thumbY = trackY + Math.round(((float) scrollOffset / max) * travel);
                    engine.drawScrollbar(canvas, trackX, trackY, SCROLLBAR_W, trackH, thumbY, thumbH, draggingScrollbar);
                }
            }

            @Override
            public boolean mouseClicked(int mouseX, int mouseY, int button) {
                if (button != 0 || !isHovered(mouseX, mouseY)) return false;
                List<ListItem> items = itemsSupplier.get();
                boolean showBar = maxScroll(items.size()) > 0;
                int barStartX = getX() + getWidth() - 1 - SCROLLBAR_W;
                if (showBar && mouseX >= barStartX) {
                    draggingScrollbar = true;
                    setScrollFromMouseY(mouseY, items.size());
                    return true;
                }
                int idx = (mouseY - (getY() + 1) + scrollOffset) / rowHeight;
                if (idx >= 0 && idx < items.size()) {
                    onSelect.accept(items.get(idx).id());
                    return true;
                }
                return false;
            }

            @Override
            public boolean mouseDragged(int mouseX, int mouseY, int button, double dragX, double dragY) {
                if (!draggingScrollbar) return false;
                setScrollFromMouseY(mouseY, itemsSupplier.get().size());
                return true;
            }

            @Override
            public boolean mouseReleased(int mouseX, int mouseY, int button) {
                if (draggingScrollbar) {
                    draggingScrollbar = false;
                    return true;
                }
                return false;
            }

            @Override
            public boolean mouseScrolled(int mouseX, int mouseY, double delta) {
                if (!isHovered(mouseX, mouseY)) return false;
                int max = maxScroll(itemsSupplier.get().size());
                scrollOffset = Math.max(0, Math.min(max, scrollOffset - (int) (delta * rowHeight)));
                return true;
            }
        };
    }

    public abstract static class SimpleWidget implements JkeWidget {
        private final int x, y, width, height;

        protected SimpleWidget(int x, int y, int width, int height) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
        }

        @Override public int getX() { return x; }
        @Override public int getY() { return y; }
        @Override public int getWidth() { return width; }
        @Override public int getHeight() { return height; }
        @Override public boolean isVisible() { return true; }
    }

    public static final class PanelBuilder {
        private final int x, y, width, height;
        private Engine engine;
        private String title = "";
        private boolean innerPanel = false;
        private final List<JkeWidget> children = new ArrayList<>();
        private BooleanSupplier visibleSupplier = () -> true;

        private PanelBuilder(int x, int y, int width, int height, Engine engine) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.engine = engine != null ? engine : DEFAULT_ENGINE;
        }

        public PanelBuilder engine(Engine engine) {
            this.engine = engine != null ? engine : DEFAULT_ENGINE;
            return this;
        }

        public PanelBuilder title(String title) {
            this.title = title;
            return this;
        }

        public PanelBuilder inner() {
            this.innerPanel = true;
            return this;
        }

        public PanelBuilder visibleWhen(BooleanSupplier visibleSupplier) {
            this.visibleSupplier = visibleSupplier;
            return this;
        }

        public PanelBuilder add(JkeWidget child) {
            this.children.add(child);
            return this;
        }

        public JkeWidget build() {
            final List<JkeWidget> immutableChildren = List.copyOf(children);
            final String panelTitle = title;
            final BooleanSupplier visibility = visibleSupplier;
            final Engine activeEngine = engine;
            final boolean isInner = innerPanel;

            return new SimpleWidget(x, y, width, height) {
                @Override
                public boolean isVisible() {
                    return visibility.getAsBoolean();
                }

                @Override
                public void render(JkeCanvas canvas, int mouseX, int mouseY, float partialTick) {
                    if (!isVisible()) return;
                    if (isInner) {
                        activeEngine.drawInnerPanel(canvas, getX(), getY(), getWidth(), getHeight());
                    } else {
                        activeEngine.drawPanel(canvas, getX(), getY(), getWidth(), getHeight(), panelTitle);
                    }
                    for (JkeWidget child : immutableChildren) {
                        if (child.isVisible()) {
                            child.render(canvas, mouseX, mouseY, partialTick);
                        }
                    }
                }

                @Override
                public boolean mouseClicked(int mouseX, int mouseY, int button) {
                    if (!isVisible()) return false;
                    for (int i = immutableChildren.size() - 1; i >= 0; i--) {
                        if (immutableChildren.get(i).mouseClicked(mouseX, mouseY, button)) {
                            return true;
                        }
                    }
                    return false;
                }

                @Override
                public boolean mouseDragged(int mouseX, int mouseY, int button, double dragX, double dragY) {
                    if (!isVisible()) return false;
                    for (int i = immutableChildren.size() - 1; i >= 0; i--) {
                        if (immutableChildren.get(i).mouseDragged(mouseX, mouseY, button, dragX, dragY)) {
                            return true;
                        }
                    }
                    return false;
                }

                @Override
                public boolean mouseReleased(int mouseX, int mouseY, int button) {
                    if (!isVisible()) return false;
                    for (int i = immutableChildren.size() - 1; i >= 0; i--) {
                        if (immutableChildren.get(i).mouseReleased(mouseX, mouseY, button)) {
                            return true;
                        }
                    }
                    return false;
                }

                @Override
                public boolean mouseScrolled(int mouseX, int mouseY, double delta) {
                    if (!isVisible()) return false;
                    for (int i = immutableChildren.size() - 1; i >= 0; i--) {
                        if (immutableChildren.get(i).mouseScrolled(mouseX, mouseY, delta)) {
                            return true;
                        }
                    }
                    return false;
                }
            };
        }
    }
}
