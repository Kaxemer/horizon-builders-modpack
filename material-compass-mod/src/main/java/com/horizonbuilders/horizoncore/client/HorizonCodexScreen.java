package com.horizonbuilders.horizoncore.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * Illustrated, searchable in-game Codex Screen explaining every custom system and mod
 * in the Horizon Builders modpack (Minecraft 26.3 / NeoForge).
 */
@OnlyIn(Dist.CLIENT)
public class HorizonCodexScreen extends Screen {
    private static final int COLOR_BACKDROP = 0xB8080A14;
    private static final int COLOR_FRAME_OUTER = 0xFFD9A64A;
    private static final int COLOR_FRAME_INNER = 0xFF3E2C1B;
    private static final int COLOR_PANEL_LEFT = 0xFF1A1624;
    private static final int COLOR_PANEL_RIGHT = 0xFF211B2E;
    private static final int COLOR_HEADER_BG = 0xFF2C2038;
    private static final int COLOR_TAB_IDLE = 0xFF261F34;
    private static final int COLOR_TAB_HOVER = 0xFF382C4E;
    private static final int COLOR_TAB_ACTIVE = 0xFF4D3868;
    private static final int COLOR_GOLD = 0xFFFFD56B;
    private static final int COLOR_SUNSET = 0xFFFF9B5E;
    private static final int COLOR_CYAN = 0xFF6FE8FF;
    private static final int COLOR_LILAC = 0xFFD9A6FF;
    private static final int COLOR_MINT = 0xFF9DF2A8;
    private static final int COLOR_TEXT = 0xFFF2ECE2;
    private static final int COLOR_MUTED = 0xFFAFA6BC;
    private static final int COLOR_RULE = 0x55D9A64A;

    private record Entry(String heading, int headingColor, String badge, String body) {}
    private record Chapter(String shortTitle, String fullTitle, String subtitle, List<Entry> entries) {}

    private record DisplayLine(FormattedCharSequence text, int color, int extraPadBefore, boolean divider) {}

    private static final List<Chapter> CHAPTERS = buildChapters();

    private int selectedChapter = 0;
    private double scrollOffset = 0.0D;
    private double sidebarScroll = 0.0D;
    private int totalContentHeight = 0;
    private String searchQuery = "";

    private int bookLeft;
    private int bookTop;
    private int bookWidth;
    private int bookHeight;
    private int sidebarWidth;
    private int contentLeft;
    private int contentTop;
    private int contentWidth;
    private int contentHeight;

    private EditBox searchBox;
    private List<DisplayLine> cachedLines = List.of();

    public HorizonCodexScreen() {
        super(Component.literal("Horizon Builders Codex"));
    }

    public static void open() {
        Minecraft.getInstance().gui.setScreen(new HorizonCodexScreen());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        this.bookWidth = Mth.clamp(this.width - 36, 360, 620);
        this.bookHeight = Mth.clamp(this.height - 28, 220, 390);
        this.bookLeft = (this.width - this.bookWidth) / 2;
        this.bookTop = (this.height - this.bookHeight) / 2;

        this.sidebarWidth = Mth.clamp((int) (this.bookWidth * 0.28F), 118, 162);
        this.contentLeft = this.bookLeft + this.sidebarWidth + 10;
        this.contentTop = this.bookTop + 42;
        this.contentWidth = this.bookWidth - this.sidebarWidth - 24;
        this.contentHeight = this.bookHeight - 74;

        // Top-right Search Bar
        int searchW = Mth.clamp(this.contentWidth - 88, 110, 210);
        int searchX = this.bookLeft + this.bookWidth - searchW - 10;
        int searchY = this.bookTop + 11;
        this.searchBox = new EditBox(this.font, searchX, searchY, searchW, 18, Component.literal("Search Codex"));
        this.searchBox.setMaxLength(48);
        this.searchBox.setValue(this.searchQuery);
        this.searchBox.setHint(Component.literal("Search mods, items, recipes..."));
        this.searchBox.setResponder(q -> {
            this.searchQuery = q;
            this.scrollOffset = 0.0D;
            rebuildLines();
        });
        this.addRenderableWidget(this.searchBox);

        // Footer Navigation Buttons
        int footerY = this.bookTop + this.bookHeight - 25;
        this.addRenderableWidget(Button.builder(Component.literal("< Prev"), b -> switchChapter(-1))
                .bounds(this.contentLeft, footerY, 64, 18)
                .build());
        this.addRenderableWidget(Button.builder(Component.literal("Next >"), b -> switchChapter(1))
                .bounds(this.contentLeft + 70, footerY, 64, 18)
                .build());
        this.addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
                .bounds(this.bookLeft + this.bookWidth - 68, footerY, 58, 18)
                .build());

        rebuildLines();
    }

    private void switchChapter(int delta) {
        if (!searchQuery.isBlank()) {
            searchBox.setValue("");
            searchQuery = "";
        }
        selectedChapter = (selectedChapter + delta + CHAPTERS.size()) % CHAPTERS.size();
        scrollOffset = 0.0D;
        playClick();
        rebuildLines();
    }

    private void selectChapter(int index) {
        if (index < 0 || index >= CHAPTERS.size()) {
            return;
        }
        if (!searchQuery.isBlank()) {
            searchBox.setValue("");
            searchQuery = "";
        }
        selectedChapter = index;
        scrollOffset = 0.0D;
        playClick();
        rebuildLines();
    }

    private void playClick() {
        if (this.minecraft != null && this.minecraft.player != null) {
            this.minecraft.player.playSound(SoundEvents.BOOK_PAGE_TURN, 0.7F, 1.1F);
        }
    }

    private void rebuildLines() {
        List<DisplayLine> out = new ArrayList<>();
        int wrapW = Math.max(120, this.contentWidth - 14);
        String q = this.searchQuery.trim().toLowerCase(Locale.ROOT);

        if (!q.isEmpty()) {
            addWrapped(out, "Search Results for \"" + this.searchQuery.trim() + "\"", COLOR_GOLD, wrapW, 0);
            int matches = 0;
            for (Chapter ch : CHAPTERS) {
                for (Entry e : ch.entries()) {
                    String hay = (ch.fullTitle() + " " + e.heading() + " " + e.badge() + " " + e.body()).toLowerCase(Locale.ROOT);
                    if (hay.contains(q)) {
                        matches++;
                        out.add(new DisplayLine(FormattedCharSequence.EMPTY, 0, 4, true));
                        addWrapped(out, "[" + ch.shortTitle() + "] " + e.heading(), e.headingColor(), wrapW, 4);
                        if (!e.badge().isEmpty()) {
                            addWrapped(out, e.badge(), COLOR_MUTED, wrapW, 1);
                        }
                        addWrapped(out, e.body(), COLOR_TEXT, wrapW, 2);
                    }
                }
            }
            if (matches == 0) {
                out.add(new DisplayLine(FormattedCharSequence.EMPTY, 0, 8, true));
                addWrapped(out, "No mods or features matched your search. Try terms like 'keyblade', 'schematic', 'ore', 'emc', 'boss', 'fish', or 'twilight'.", COLOR_MUTED, wrapW, 6);
            }
        } else {
            Chapter ch = CHAPTERS.get(selectedChapter);
            addWrapped(out, ch.fullTitle(), COLOR_GOLD, wrapW, 0);
            addWrapped(out, ch.subtitle(), COLOR_SUNSET, wrapW, 2);

            for (Entry e : ch.entries()) {
                out.add(new DisplayLine(FormattedCharSequence.EMPTY, 0, 5, true));
                addWrapped(out, e.heading(), e.headingColor(), wrapW, 5);
                if (!e.badge().isEmpty()) {
                    addWrapped(out, e.badge(), COLOR_MINT, wrapW, 1);
                }
                addWrapped(out, e.body(), COLOR_TEXT, wrapW, 2);
            }
        }

        this.cachedLines = out;
        int y = 0;
        for (DisplayLine line : out) {
            y += line.extraPadBefore();
            y += line.divider() ? 4 : 11;
        }
        this.totalContentHeight = y + 10;
        clampScroll();
    }

    private void addWrapped(List<DisplayLine> out, String text, int color, int wrapWidth, int firstPad) {
        String[] paragraphs = text.split("\n");
        boolean first = true;
        for (String para : paragraphs) {
            List<FormattedCharSequence> split = this.font.split(Component.literal(para), wrapWidth);
            if (split.isEmpty()) {
                out.add(new DisplayLine(FormattedCharSequence.EMPTY, color, first ? firstPad : 3, false));
                first = false;
                continue;
            }
            for (FormattedCharSequence seq : split) {
                out.add(new DisplayLine(seq, color, first ? firstPad : 0, false));
                first = false;
            }
        }
    }

    private void clampScroll() {
        int maxScroll = Math.max(0, this.totalContentHeight - this.contentHeight);
        this.scrollOffset = Mth.clamp(this.scrollOffset, 0.0D, maxScroll);
        int sidebarAvail = Math.max(40, this.bookHeight - 44);
        int maxSidebarScroll = Math.max(0, CHAPTERS.size() * getTabHeight() - sidebarAvail);
        this.sidebarScroll = Mth.clamp(this.sidebarScroll, 0.0D, maxSidebarScroll);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseX >= this.bookLeft && mouseX <= this.bookLeft + this.sidebarWidth
                && mouseY >= this.bookTop + 36 && mouseY <= this.bookTop + this.bookHeight) {
            this.sidebarScroll -= scrollY * 18.0D;
            clampScroll();
            return true;
        }
        if (mouseX >= this.contentLeft - 4 && mouseX <= this.bookLeft + this.bookWidth
                && mouseY >= this.contentTop && mouseY <= this.contentTop + this.contentHeight) {
            this.scrollOffset -= scrollY * 22.0D;
            clampScroll();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        if (event.button() == 0) {
            int tabLeft = this.bookLeft + 6;
            int tabRight = this.bookLeft + this.sidebarWidth - 4;
            int tabTop = this.bookTop + 38;
            int tabBottom = this.bookTop + this.bookHeight - 6;
            int tabH = getTabHeight();
            if (mx >= tabLeft && mx <= tabRight && my >= tabTop && my <= tabBottom) {
                int idx = (int) ((my - tabTop + this.sidebarScroll) / tabH);
                if (idx >= 0 && idx < CHAPTERS.size()) {
                    selectChapter(idx);
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private int getTabHeight() {
        return 18;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // Dim backdrop
        graphics.fill(0, 0, this.width, this.height, COLOR_BACKDROP);

        // Main Twilight Gold & Deep Violet Codex Frame
        graphics.fill(bookLeft - 2, bookTop - 2, bookLeft + bookWidth + 2, bookTop + bookHeight + 2, COLOR_FRAME_OUTER);
        graphics.fill(bookLeft - 1, bookTop - 1, bookLeft + bookWidth + 1, bookTop + bookHeight + 1, COLOR_FRAME_INNER);
        graphics.fill(bookLeft, bookTop, bookLeft + bookWidth, bookTop + bookHeight, COLOR_PANEL_RIGHT);

        // Header bar
        graphics.fill(bookLeft, bookTop, bookLeft + bookWidth, bookTop + 34, COLOR_HEADER_BG);
        graphics.fill(bookLeft, bookTop + 34, bookLeft + bookWidth, bookTop + 35, COLOR_FRAME_OUTER);

        // Header title
        graphics.text(
                this.font,
                Component.literal("✦ HORIZON BUILDERS CODEX"),
                bookLeft + 10,
                bookTop + 8,
                COLOR_GOLD,
                true
        );
        graphics.text(
                this.font,
                Component.literal("v1.16.4 • MC 26.3 • 121 Mods"),
                bookLeft + 10,
                bookTop + 20,
                COLOR_SUNSET,
                false
        );

        // Left Sidebar background & divider
        graphics.fill(bookLeft, bookTop + 35, bookLeft + sidebarWidth, bookTop + bookHeight, COLOR_PANEL_LEFT);
        graphics.fill(bookLeft + sidebarWidth, bookTop + 35, bookLeft + sidebarWidth + 1, bookTop + bookHeight, COLOR_RULE);

        // Render Scrollable Chapter Tabs
        int tabLeft = bookLeft + 6;
        int tabRight = bookLeft + sidebarWidth - 6;
        int tabTop = bookTop + 38;
        int tabBottom = bookTop + bookHeight - 6;
        int tabH = getTabHeight();
        boolean searching = !this.searchQuery.isBlank();

        graphics.enableScissor(bookLeft + 2, tabTop, bookLeft + sidebarWidth - 1, tabBottom);
        for (int i = 0; i < CHAPTERS.size(); i++) {
            int ty = tabTop + i * tabH - (int) Math.round(this.sidebarScroll);
            if (ty + tabH < tabTop || ty > tabBottom) {
                continue;
            }
            boolean active = !searching && i == selectedChapter;
            boolean hovered = mouseX >= tabLeft && mouseX <= tabRight && mouseY >= Math.max(ty, tabTop) && mouseY < Math.min(ty + tabH - 1, tabBottom);
            int bg = active ? COLOR_TAB_ACTIVE : (hovered ? COLOR_TAB_HOVER : COLOR_TAB_IDLE);
            graphics.fill(tabLeft, ty, tabRight, ty + tabH - 2, bg);
            String title = CHAPTERS.get(i).shortTitle();
            boolean isDeepGuide = title.startsWith("★");
            if (active) {
                graphics.fill(tabLeft, ty, tabLeft + 3, ty + tabH - 2, COLOR_GOLD);
            } else if (isDeepGuide) {
                graphics.fill(tabLeft, ty, tabLeft + 2, ty + tabH - 2, COLOR_MINT);
            }
            int textColor = active ? COLOR_GOLD : (hovered ? COLOR_TEXT : (isDeepGuide ? COLOR_MINT : COLOR_MUTED));
            String label = this.font.plainSubstrByWidth(title, (tabRight - tabLeft) - 10);
            int textY = ty + Math.max(2, (tabH - 2 - 8) / 2);
            graphics.text(this.font, label, tabLeft + 6, textY, textColor, active);
        }
        graphics.disableScissor();

        // Subtle sidebar scrollbar when needed
        int sidebarAvail = Math.max(40, tabBottom - tabTop);
        int totalSideH = CHAPTERS.size() * tabH;
        int maxSideScroll = Math.max(0, totalSideH - sidebarAvail);
        if (maxSideScroll > 0) {
            int sx = bookLeft + sidebarWidth - 4;
            int thumbH = Mth.clamp((int) ((float) sidebarAvail * sidebarAvail / totalSideH), 16, sidebarAvail);
            int thumbY = tabTop + (int) ((this.sidebarScroll / maxSideScroll) * (sidebarAvail - thumbH));
            graphics.fill(sx, tabTop, sx + 2, tabBottom, 0x33000000);
            graphics.fill(sx, thumbY, sx + 2, thumbY + thumbH, COLOR_FRAME_OUTER);
        }

        // Render Scrollable Content Panel
        graphics.enableScissor(contentLeft - 2, contentTop, contentLeft + contentWidth + 8, contentTop + contentHeight);
        int drawY = contentTop - (int) Math.round(scrollOffset);
        for (DisplayLine line : cachedLines) {
            drawY += line.extraPadBefore();
            if (line.divider()) {
                if (drawY >= contentTop - 6 && drawY <= contentTop + contentHeight + 6) {
                    graphics.fill(contentLeft, drawY + 1, contentLeft + contentWidth - 8, drawY + 2, COLOR_RULE);
                }
                drawY += 4;
            } else {
                if (drawY >= contentTop - 12 && drawY <= contentTop + contentHeight + 12) {
                    graphics.text(this.font, line.text(), contentLeft, drawY, line.color(), false);
                }
                drawY += 11;
            }
        }
        graphics.disableScissor();

        // Scrollbar indicator
        int maxScroll = Math.max(0, totalContentHeight - contentHeight);
        if (maxScroll > 0) {
            int trackX = contentLeft + contentWidth + 1;
            int trackTop = contentTop + 2;
            int trackH = contentHeight - 4;
            graphics.fill(trackX, trackTop, trackX + 4, trackTop + trackH, 0x44000000);
            int thumbH = Mth.clamp((int) ((float) contentHeight * trackH / totalContentHeight), 18, trackH);
            int thumbY = trackTop + (int) ((scrollOffset / maxScroll) * (trackH - thumbH));
            graphics.fill(trackX, thumbY, trackX + 4, thumbY + thumbH, COLOR_FRAME_OUTER);
        }

        // Footer chapter counter
        int footerY = bookTop + bookHeight - 20;
        String pageLabel = searching
                ? "Search Mode — clear box for chapters"
                : "Chapter " + (selectedChapter + 1) + " / " + CHAPTERS.size() + " • Scroll to read";
        graphics.text(this.font, pageLabel, contentLeft + 142, footerY, COLOR_MUTED, false);

        // Render child widgets (Search EditBox + Prev/Next/Close Buttons)
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    private static List<Chapter> buildChapters() {
        List<Chapter> list = new ArrayList<>();

        // 1. Welcome & Quick Start
        list.add(new Chapter(
                "Welcome & Start",
                "Welcome to Horizon Builders!",
                "121 Mods • Minecraft 26.3 (NeoForge) • Exploration, Bosses, Building, Tech & Kingdom Hearts",
                List.of(
                        new Entry("How to Use This Codex", COLOR_CYAN, "Always Craftable: 1 Book + 1 Amethyst Shard",
                                "Click any chapter tab on the left or type any mod, item, or mechanic into the Search box at the top-right.\n"
                                + "This pack blends epic bosses, Kingdom Hearts Keyblades, Super Monkey Balls, Extreme Gear Hoverboards, schematics & building tools, ProjectE (Covalence), Mekanism, AE2, cooking & fishing, and cozy multiplayer."),
                        new Entry("Essential Keybinds & Controls", COLOR_GOLD, "Conflict-Free Preset Auto-Applied • /horizonkeys audit | apply",
                                "• M / J / N / Z / Y — Xaero's World Map / Waypoints / New Waypoint / Enlarge / Minimap Settings\n"
                                + "• ' / ; — Open Parties & Claims Menu / Party Screen\n"
                                + "• B / U / 0 — Open Sophisticated Backpack / Backpack Block Interaction / Open Curios\n"
                                + "• V / F6 / F7 / F10 — Simple Voice Chat Menu / Mute / Disable / Hide Icons\n"
                                + "• Home / End / Arrows — Simple Schematics Menu / Preview Tool / Step & Issues\n"
                                + "• ` / Insert / - / Delete — Effortless Building Radial / Modifiers / Undo / Redo\n"
                                + "• , / . / Num* / Num- — Building Wands Menu (all settings!) / Mode / Rotate / Undo\n"
                                + "• K / C / I / F8 / F9 / F12 — Skill Tree / Cycle Trades / Shaders / Toggle / Reload / AntOS\n"
                                + "• H / O / G / R / X / PgUp / PgDn / Backspace — Covalence Hub / Transmutation Tablet / Mode / Projectile / Boots / Charge / Extra / Helmet\n"
                                + "• \\ / = / Num6 / Num7 / Num8 — Mekanism Module Tweaker / Item Mode / Chest / Feet / HUD\n"
                                + "• Middle-Click (GUI) — Inventory Sorter (Alt+Middle-Click in Sophisticated Storage) | R / U / A (GUI) — JEI | G (GUI) — GuideME (Alt+G Covalence Guide)\n"
                                + "• Hold Sneak + Mine Ore — Ore Vein Miner | Hold Space Mid-Air (Oathkeeper/Ultima) — KH Glide | Shift+Right-Click empty hands — Carry On"),
                        new Entry("Day 1 Quick-Start Checklist", COLOR_LILAC, "Start right in Twilight Town!",
                                "1. Explore Twilight Town's Moogle Smithy & Usual Spot Inn — grab starter supplies from the barrel and set your spawn in a bed.\n"
                                + "2. Climb the iconic Clock Tower to the sunset perch for a hidden welcome chest (including a Paopu Fruit!).\n"
                                + "3. Craft a Material Compass + Prospector's Ore Lens to find diamonds & modded ores fast.\n"
                                + "4. Forge the Kingdom Key, build an AE2/Storage Drawers hub, or roll downhill in a Super Monkey Ball!")
                )
        ));

        // 2. Twilight Town Spawn
        list.add(new Chapter(
                "Twilight Town",
                "Twilight Town — Expanded Starting City",
                "Inspired by Kingdom Hearts • Expanded 69×69 Walled Town • Guaranteed Sunny / Temperate Spawn",
                List.of(
                        new Entry("No More Freezing / Arctic Spawns", COLOR_SUNSET, "Automatic World-Gen Spawn Finder",
                                "Whenever a brand-new world is created, Horizon Pack Core searches outward from (0, 0) for a lush, temperate, snow-free Overworld biome (Plains, Meadow, Cherry Grove, Forest, or Savanna) and moves world spawn right into Twilight Town's Grand Central Plaza."),
                        new Entry("Grand Landmarks & Full-Stand Market", COLOR_GOLD, "69×69 Walled Hub • Multiplayer Day-1 Ready!",
                                "• Grand Station Heights Clock Tower (North): Soaring 11×11, 38-block brick & sandstone tower with 5×5 glowing clock dials on all 4 sides, spiral stairs, sunset overlook balcony & Welcome Perch Chest (Paopu Fruit + Golden Bananas!).\n"
                                + "• Grand Twilight Market Trading Hall (South-East): Expanded 23×15 covered market arcade with 12 FULL villager stalls (2 Librarians, Cleric, Fletcher, Cartographer, Farmer, Armorer, Toolsmith, Weaponsmith, Mason, Butcher & Shepherd — all 12 populated with persistent villagers!), Central Emerald Pedestal for a Trading Post, Village Bell, chests & starter Emeralds barrel!\n"
                                + "• Expanded Moogle Synthesis & Smithy Guildhouse (North-East): Full multiplayer workshop (double Furnaces, Blast Furnaces, Smokers, Anvils, Crafting Tables, Smithing, Stonecutter, Grindstone, Loom, Cartography) + 2 starter barrels & chests.\n"
                                + "• Expanded 'The Usual Spot' Twilight Inn (North-West): Cozy inn with 6 colorful Beds for multiplayer Night-1 spawn, Campfire hearth, Smokers, Bookshelves & bakery pantry barrels.\n"
                                + "• Town Warehouse, Mature Crop Garden, Animal Pens & Tram Stop: Communal Storage House (12 double chests + barrels), irrigated mature Crop & Berry Garden (Wheat, Carrots, Potatoes, Beetroots, Sugar Cane, Pumpkins, Melons & Sweet Berries + stocked Harvest Barrel), 4-Pen Animal Farm populated with Cows, Sheep, Pigs & Chickens (+ starter Golden Animal Lasso & feed barrel!), and Covered Sunset Tram Common with a pre-placed live Waystone ready for instant fast travel!\n"
                                + "• Yen Sid's Arcane Enchanting Pavilion & Grand Sandlot Arena (South-West): Max Level 30 Enchanting Table ringed by 28 Bookshelves + Lapis/XP barrel + Brewing Stand, plus an enlarged 11×11 Sandlot Struggle Arena, Sunset Koi Garden & 4 Corner Watchtowers!"),
                        new Entry("Indestructible Sanctuary Ward (Mob-Proof & Blast-Proof!)", COLOR_LILAC, "Automatic 73×73 Indestructible Safe Zone",
                                "Twilight Town is shielded by an active 73×73 Indestructible Sanctuary Ward covering every plaza, district, wall, watchtower, roof & overhead airspace:\n"
                                + "• 100% Explosion & Super Weapon Proof: Deflects TNT, Creepers, Withers, End Crystals, Orbital Strike Cannons, Wither Railguns & Aether Cannons — protects both blocks AND villagers/animals inside town!\n"
                                + "• 100% Grief-Proof: Blocks fire, lava, TNT placement, Enderman/mob griefing, farmland trampling, and accidental survival block breaking (you can still harvest crops & pick up Waystones/Trading Posts/Gravestones!).\n"
                                + "• 100% Mob-Proof: Blocks all hostile spawns (including Phantoms & patrols) and repels hostile mobs at the perimeter."),
                        new Entry("Commands & Config", COLOR_CYAN, "Configurable in horizoncore-local.toml",
                                "• /twilighttown locate — Shows the exact coordinates of your world's Twilight Town, Ward & Indestructible status.\n"
                                + "• /twilighttown ward — Shows the Sanctuary Ward safe-zone bounds and active status.\n"
                                + "• /twilighttown protect <on|off> (OP) — Toggle indestructible block/explosion protection live anytime (Creative mode always allows editing).\n"
                                + "• /twilighttown terraform (OP) — Re-terraforms the smooth 360° meadow apron & gateway roads around Twilight Town and sweeps any loose ground items.\n"
                                + "• /twilighttown build (OP) — Finds a flat temperate meadow, builds & terraforms Twilight Town cleanly, and sets World Spawn.")
                )
        ));

        // 3. Keyblades, Glide & Dual-Wield
        list.add(new Chapter(
                "Keyblades & Glide",
                "Kingdom Hearts Keyblades, Glide & Dual-Wield",
                "Horizon Pack Core • Enchantable Swords + Magic Skills + KH Glide + 'Two Become One'",
                List.of(
                        new Entry("Kingdom Key & Paopu Fruit", COLOR_GOLD, "Starter Keyblade • Right-Click: Curaga & Aero Guard",
                                "• Kingdom Key (Iron Sword + Gold Block + 3 Iron + Amethyst + Lapis): 7.5 dmg, 1.7 speed. Right-Click heals 3 hearts, extinguishes fire, and knocks back mobs (10s CD).\n"
                                + "• Paopu Fruit (Golden Apple + 4 Glow Berries + 4 Sugar): Grants Regen II, Absorption II & Luck II — also used to forge Oathkeeper."),
                        new Entry("Oathkeeper (Light) & KH Glide", COLOR_CYAN, "Hold Space Mid-Air: KH Glide (Zero Fall Damage!)",
                                "• Recipe: Kingdom Key + Paopu Fruit + 2 Quartz Blocks + 2 Sea Lanterns + 2 Diamonds + 2 Amethyst Blocks.\n"
                                + "• 9.0 dmg, 1.8 speed. Right-Click: Light Firaga & Flowmotion (16-block piercing beam + Speed II / Haste II, 7s CD).\n"
                                + "• Hold Space while airborne to smoothly glide forward with glowing golden-cyan trails and zero fall damage!"),
                        new Entry("Oblivion (Dark)", COLOR_LILAC, "Fire-Resistant • Right-Click: Dark Warp Strike",
                                "• Recipe: Kingdom Key + 2 Crying Obsidian + Echo Shard + 2 Netherite Scrap + 2 Amethyst Blocks + Ender Pearl.\n"
                                + "• 10.5 dmg, 1.55 speed. Right-Click: 10-block shadow blink + 10-dmg AOE slash + Weakness II + Absorption (8s CD)."),
                        new Entry("Dual-Wield: Oathkeeper + Oblivion", COLOR_SUNSET, "Hold One in Main Hand & One in Offhand!",
                                "Unlocks 'Two Become One' synergy abilities:\n"
                                + "• Passive Synch Blade Aura: Speed I, Haste I & Jump Boost I + orbiting Light/Dark sparkles.\n"
                                + "• Passive Twin-Slash: Melee hits trigger +4 bonus magic dmg, 3s ignite & Weakness I.\n"
                                + "• Upgraded Twilight Superglide: Fastest glide with twin Light & Dark spiral trails.\n"
                                + "• Right-Click ★ Twilight Finale ★ (12s CD): 12-block warp dash + departure/arrival cross-slashes + 3 fanning Firaga bolts + heal/buffs.\n"
                                + "• Sneak + Right-Click ★ Final Form: Keyblade Storm ★ (15s CD): 5-second 4-arm orbiting Light & Dark vortex shredding nearby enemies!"),
                        new Entry("Ultima Weapon & Orichalcum+", COLOR_GOLD, "Endgame Keyblade • Hold Space: KH Superglide",
                                "• Orichalcum+: Netherite Ingot + 4 Diamonds + 2 Gold Blocks + 2 Amethyst Blocks.\n"
                                + "• Ultima Weapon: Oathkeeper + Oblivion + Nether Star + 4 Orichalcum+ + 2 Diamond Blocks (13.0 dmg, 4096 durability, fire-resistant).\n"
                                + "• Right-Click ★ Trinity Limit ★ (14s CD): 10-block radiant shockwave (16 AOE dmg), +4 hearts heal, Resistance/Strength/Speed II.")
                )
        ));

        // 4. Endgame Super Weapons (Unique 1-Per-World Trial Relics!)
        list.add(new Chapter(
                "Super Weapons",
                "Unique Super Weapons & World Trials",
                "STRICTLY 1 OF EACH PER WORLD! Conquer 4 Trial Bosses across Overworld, Nether & The End (/trials)",
                List.of(
                        new Entry("How to Find & Conquer the 4 Trials", COLOR_GOLD, "Command: /trials (shows coordinates & claim status for all 4!)",
                                "Super Weapons CANNOT be crafted — only ONE of each exists per world! Run /trials to see each Sanctum's dimension & coordinates. Travel there to spawn the Trial Arena, Right-Click the central Lodestone Altar to awaken the Guardian Boss, and defeat it to claim the world's ONLY copy!"),
                        new Entry("Overworld Trial: Aether Nova Cannon", COLOR_CYAN, "Sky Spire of the Aether • Boss: Aether Sentinel (260 HP)",
                                "Radiant plasma railgun & mountain-tunneling wave cannon (Sneak+Right-Click cycles modes):\n"
                                + "• Hyper Plasma Beam: 80-block piercing golden-cyan railgun + lightning + nova blast.\n"
                                + "• Bunker Buster Wave: Blasts a 5-wide, 28-deep tunnel straight through mountains!\n"
                                + "• Tactical Nova (No Grief): 80m piercing beam + 65 AOE dmg & lightning with zero block grief."),
                        new Entry("Nether Trial: Wither Railgun Cannon", COLOR_LILAC, "Obsidian Citadel of Ruin • Boss: Overlord Malakor (320 HP)",
                                "Unlimited handheld Wither artillery! Sneak + Right-Click switches modes:\n"
                                + "• Blue Wither Railgun: Supersonic Dangerous Blue Wither Skull (breaks obsidian & stone).\n"
                                + "• Wither Salvo: 5-skull rapid barrage spread (center Blue Skull!).\n"
                                + "• Tactical Wither Beam (No Grief): 48-block piercing Wither III beam (42 dmg, zero block grief)."),
                        new Entry("The End Trial I: Hyper-Velocity Pearl & Mob Cannon", COLOR_MINT, "Void Singularity Sanctum • Boss: Nullweaver (300 HP)",
                                "An Orbital Strike Cannon powered by Quantum Ender Pearls! Sneak + Right-Click ANY mob to load its mob data:\n"
                                + "• Orbital Mob-Pearl Barrage: Aim up to 160m & Right-Click to paint a purple-cyan orbital laser and rain down 8 Quantum Ender Pearls from the sky, each bursting to materialize your loaded mob across the strike zone!\n"
                                + "• Quantum Warp Shot: Zero-gravity 250-block instant personal warp pearl (zero fall damage, zero pearls consumed).\n"
                                + "• Gravity Vortex Shot: Fires a singularity pearl that pulls mobs inward then launches them sky-high."),
                        new Entry("The End Trial II: Orbital Strike Designator", COLOR_SUNSET, "Orbital Command Spire • Boss: Architect Prime (400 HP)",
                                "Reusable handheld Orbital Strike Cannon! Aim up to 160 blocks away & Right-Click to lock an intensifying 2-second sky-to-ground orbital laser:\n"
                                + "• Nuke Strike: Massive orbital crater + ring blast shockwaves + 80 AOE dmg + thunder.\n"
                                + "• Stab Bore (Classic OSC): Drills a 5x5 shaft 48 blocks straight down + 120 direct boss dmg.\n"
                                + "• Tactical Strike (No Grief): Full orbital beam & 90 AOE boss-melting shockwave with ZERO blocks broken!")
                )
        ));

        // 5. Soulslike Boss Weapons & Greater Greatswords
        list.add(new Chapter(
                "Soulslike Weapons",
                "Soulslike Boss Weapons & Greater Greatswords",
                "Lord Soul Boss Drops + 5 Custom Weapon-Art Relics + 20 Greater Greatswords (Crisp Vanilla Combat!)",
                List.of(
                        new Entry("Lord Souls (Boss Catalyst)", COLOR_GOLD, "Drops from Vanilla, Trial & Modded Bosses!",
                                "• Defeat the Wither (1x), Ender Dragon (2x), Warden (1x), Elder Guardian (1x), Super Weapon Trial Guardians (1x), or ANY modded boss (Twilight Forest, Antarchy, World Bosses, BOMD, Mutant Monsters) to claim Lord Souls!\n"
                                + "• Forge Lord Souls into the 5 Soulslike Boss Weapons below, or Sneak + Right-Click a spare Lord Soul to absorb it for +150 XP, +6 hearts heal, Regen II & Absorption II!"),
                        new Entry("Moonlight Greatsword & Crucible Greatsword", COLOR_CYAN, "All 5 Weapons are Enchantable Swords (#minecraft:swords)",
                                "• Moonlight Greatsword (Lord Soul + 3 Diamond Blocks + 2 Sea Lanterns + 2 Amethyst Blocks + Blaze Rod): 10.5 dmg. Chills foes (+2.5 magic dmg at night/End). Right-Click Moonlight Wave (6s CD): 20-block piercing arcane crescent arc (13 magic dmg + Slowness II)!\n"
                                + "• Crucible Greatsword (Lord Soul + 2 Netherite Ingots + 2 Magma Blocks + 2 Crying Obsidian + 2 Blaze Rods): 11.5 dmg. Ignites targets & grants Fire Res. Right-Click Flame Pillar Eruption (7s CD — 3.5s in The Nether!): 7 erupting Hellfire Pillars (14 dmg + launch)!"),
                        new Entry("Bloodlust Katana, Darkin Scythe & Stormbreaker Hammer", COLOR_SUNSET, "Bleed Hemorrhage, Soul Lifesteal & Triple Thunderbolts",
                                "• Bloodlust Katana (Lord Soul + Netherite + 4 Redstone Blocks + 2 Echo Shards + Iron Sword): Ultra-fast 2.0 speed! Every 3rd hit triggers HEMORRHAGE (12% max HP burst + heal 1.5 hearts). Right-Click Crimson Flurry Dash: 9-block slicing shadow-crimson lunge!\n"
                                + "• Darkin Scythe (Lord Soul + 2 Netherite + 2 Crying Obsidian + Soul Lantern + Blaze Rod): +1.5 HP lifesteal & Wither on hit. Right-Click Reaper's Whirlwind: 6.5-block pull cyclone (13 dmg + Wither II + heals 2 HP per target)!\n"
                                + "• Mjolnir, Stormbreaker Hammer (Lord Soul + 2 Diamond Blocks + Gold Block + 2 Lightning Rods + Blaze Rod): 12.5 dmg, 25% chain lightning on hit. Right-Click Call of the Storm: 3 thunderbolts along a 16-block arc (16 AOE dmg + Speed II & Strength I)!"),
                        new Entry("Greater Greatswords (20 Oversized Blades!)", COLOR_LILAC, "4 Upgrade Tiers • Craft & Loot Across the World",
                                "Adds 20 oversized legendary greatswords across 4 progression tiers — discover rare blades in treasure chests, craft & upgrade them up to legendary tier, and pair them with crisp vanilla combat (no clunky stamina/HUD overhaul)!")
                )
        ));

        // 6. Ore Lens & Compass
        list.add(new Chapter(
                "Ore Lens & Mining",
                "Prospector's Ore Lens, Material Compass & Mining",
                "Find Any Vanilla or Modded Ore, Biome, or Structure Effortlessly",
                List.of(
                        new Entry("Prospector's Ore Lens (See-Through Highlighter)", COLOR_CYAN, "Recipe: Spyglass + 4 Gold + 2 Amethyst Shards + 2 Glowstone Dust",
                                "• Right-Click: Pulses a 24-block scan highlighting up to 256 nearby ores directly through walls for 12s with color-coded 3D glowing outlines (Cyan = Diamond, Crimson = Ancient Debris, Green = Emerald, Gold = Gold, Purple = Modded Ores).\n"
                                + "• Outlines vanish immediately when you mine the block.\n"
                                + "• Default = All Ores (vanilla + modded via #c:ores). Sneak + Right-Click any block to filter to that block/ore family, or Sneak + Right-Click air to cycle 11 presets!"),
                        new Entry("Material Compass (Long-Range 64-Block Finder)", COLOR_GOLD, "Recipe: Compass + 4 Copper Ingots + 4 Amethyst Shards",
                                "• Sneak + Right-Click any block (vanilla OR modded) to attune, or Sneak + Right-Click air to cycle 16 presets.\n"
                                + "• Right-Click to scan a 64-block radius: the 32-frame needle locks onto the nearest vein with distance, heading, elevation & guide particles."),
                        new Entry("Nature's Compass, Explorer's Compass, Vein Miner & FallingTree", COLOR_MINT, "Fast Gathering & World Exploration",
                                "• Nature's Compass: Locate any vanilla, Terralith, or Biomes O' Plenty biome.\n"
                                + "• Explorer's Compass: Locate any vanilla or modded structure (villages, temples, dungeons, taverns).\n"
                                + "• Ore Vein Miner: Hold Sneak while mining with a pickaxe to mine entire connected ore veins.\n"
                                + "• FallingTree: Chop a whole tree from a single log block with rapid leaf decay.")
                )
        ));

        // 5. Schematics & Building
        list.add(new Chapter(
                "Schematics & Build",
                "Terraforming, Simple Schematics & Builder's Toolkit",
                "Gaia's Terraformer Staff, .litematic/.schem/.nbt Blueprints & Fast Survival Construction",
                List.of(
                        new Entry("Gaia's Terraformer Staff (Easier Terraforming!)", COLOR_MINT, "Recipe: Amethyst + 2 Gold + Iron Shovel + Iron Pickaxe + 2 Copper + 2 Sticks",
                                "Survival-friendly terraforming brush with 5 modes + 10-step Undo (/terraundo)!\n"
                                + "• Right-Click Block: Apply active brush mode at target spot (radius 2 / 3 / 5 / 7 / 9 blocks).\n"
                                + "• Sneak + Right-Click Air: Cycle Brush Mode (Flatten/Level -> Excavate/Clear -> Raise/Mound -> Smooth/Blend -> Surface Paint/Turf).\n"
                                + "• Sneak + Right-Click Block: Cycle Brush Radius (2 -> 3 -> 5 -> 7 -> 9).\n"
                                + "• Modes: FLATTEN shaves hills above clicked Y & fills gaps at Y from inventory/offhand; EXCAVATE clears natural terrain & magnetizes drops straight to inventory; RAISE sculpts smooth organic hills from offhand/inventory blocks; SMOOTH blends jagged cliffs & pits; SURFACE PAINT turns top exposed terrain into your offhand block (or lush Grass Block if empty!).\n"
                                + "• Safety & Undo: Never breaks chests, machines, spawners, bedrock, or Twilight Town's Sanctuary Ward! Run /terraundo anytime to cleanly revert up to 10 brush strokes."),
                        new Entry("Simple Schematics", COLOR_CYAN, "Keys: [Home] Browser / Settings • [End] Move / Rotate / Mirror",
                                "• Supports Litematica (.litematic v1-v7), WorldEdit/Sponge (.schem), Vanilla (.nbt), and legacy (.schematic) files — including modded blocks!\n"
                                + "• Drop schematic files into your schematics/ folder, press Home to pick one, and position the holographic in-world preview using End + Ctrl-Scroll (Up/Down to step, Left/Right for issues).\n"
                                + "• Survival Schematic Printer (4 Iron + 4 Redstone + Crafting Table): Bind a schematic and let it build block-by-block from nearby chests & your inventory with a full Materials List!\n"
                                + "• Creative Mode: Paste whole builds instantly with 10-step Undo."),
                        new Entry("Building Wands & Effortless Building", COLOR_GOLD, "Fast Survival Construction",
                                "• Building Wands: Extend walls/floors/columns in one click + craftable Blueprints to copy, replace, and paste structures.\n"
                                + "• Effortless Building: Real-time mirrors, arrays, circles, diagonal lines, Undo/Redo, and Randomizer Bags for textured walls."),
                        new Entry("Macaw's Suite, Rechiseled & Chisels & Bits", COLOR_LILAC, "Thousands of Architectural & Micro-Blocks",
                                "• Macaw's Suite: Roofs, Furniture, Doors, Windows, Bridges, and Fences & Walls (including 26.3 Poplar).\n"
                                + "• Rechiseled + Fusion Connected Textures: Hundreds of carved stone, brick, tile & pillar variants.\n"
                                + "• Chisels & Bits: Carve and assemble 1/16th-scale custom micro-blocks for fine details."),
                        new Entry("61 Builder's QoL Recipes (Auto-Loaded)", COLOR_MINT, "Built into Horizon Pack Core",
                                "• 2 Vertical Slabs -> 1 Full Block (all woods including Poplar, stones, copper, bricks, etc.).\n"
                                + "• Bulk Craft: 2 Diorite + 2 Bone Meal -> 4 Calcite; 2 Andesite + 2 Cobbled Deepslate -> 4 Tuff; 2 Basalt + 2 Cobble -> 4 Blackstone; 2 Mud + 2 Sand -> 4 Clay.\n"
                                + "• Stonecutter: Cobblestone -> Gravel -> Sand. Reversible Quartz/Amethyst/Wool -> String. 8 Logs -> 4 Chests; 2 Logs -> 16 Sticks; Smelt Rotten Flesh -> Leather.")
                )
        ));

        // 6. Monkey Balls & Hoverboards
        list.add(new Chapter(
                "Monkey Balls & Gear",
                "Super Monkey Balls, Hoverboards & Travel",
                "Arcade Rolling Physics, Sonic Riders Extreme Gear, Paragliders & Waystones",
                List.of(
                        new Entry("Super Monkey Balls & Golden Banana", COLOR_SUNSET, "4 Rideable Translucent Spheres • Zero Fall Damage!",
                                "• AiAi (Red - Balanced), MeeMee (Pink - High Bounce & Agile), Baby (Light Blue - Fastest Speedster), GonGon (Green - Heavy Ramming & Knockback).\n"
                                + "• Controls: Right-Click to hop in, WASD to roll with downhill momentum, Space to Bounce Hop, Ctrl+W for Spin Dash & ★ MONKEY BOWLING! ★, Shift to pack back up.\n"
                                + "• Golden Banana (2 Gold Nuggets + 2 Glow Berries + 2 Sugar + Apple -> 2): Right-Click while rolling for ★ BANANA TURBO ★!"),
                        new Entry("Extreme Gear Hoverboards (3 Tiers)", COLOR_CYAN, "Sonic Riders Standing Surfer Stance + Air Gauge",
                                "• Blue Star (Water-Skim, 100 Air) -> Amethyst Surge (150 Air) -> Hyper Nova (Water + Lava Skim + Fire Res, 220 Air).\n"
                                + "• Controls: WASD to carve, Ctrl+W for Air Boost Dash, Space to Air Jump & land ★ EXTREME TRICK! +AIR ★ refills, Shift to scoop up.\n"
                                + "• Compressed Air Cells (3 Copper + Wind Charge + Amethyst -> 4): Restore +65 Air mid-ride."),
                        new Entry("Paragliders & Waystones", COLOR_MINT, "Soaring & Fast Travel",
                                "• Paragliders: Breath of the Wild-style Paraglider & Deku Leaf for mountain glides and campfire updrafts.\n"
                                + "• Waystones: Discoverable & craftable teleportation stones, Warp Scrolls, and Warp Stones across dimensions.")
                )
        ));

        // 7. Enchanting & Trading
        list.add(new Chapter(
                "Enchanting & Trade",
                "Enchanting Mastery & Villager Trading Hall",
                "Zero-RNG Enchanting, Gold [MAX] Badges & Instant 8-Stall Trading Hall",
                List.of(
                        new Entry("Max-Level Enchantment Visualizer & Mastery Tome", COLOR_GOLD, "Horizon Pack Core",
                                "• Every MAX-LEVEL enchant glows gold (★ Sharpness V [MAX]); over-max glows purple; partial enchants show (3/5); maxed gear gets ★ FULLY MAXED ★ + golden fanfare!\n"
                                + "• Tome of Enchantment Mastery (Book + 4 Lapis + 2 Amethyst + 2 Gold): Combine in an Anvil or Offhand + Right-Click to upgrade EVERY non-max enchant by +1 level (capped XP cost)."),
                        new Entry("Enchanting Infuser, Easy Magic, Easy Anvils & More", COLOR_LILAC, "No More RNG Roulette or 'Too Expensive!'",
                                "• Enchanting Infuser: Pick the exact enchantments you want directly for fair XP.\n"
                                + "• Easy Magic: Reroll table choices & keep items/lapis inside.\n"
                                + "• Easy Anvils: Removes 'Too Expensive!' cap & prior-work penalties; repair anvils with Iron Blocks.\n"
                                + "• Dis-Enchanting Table: Strip enchants off looted gear onto books.\n"
                                + "• Expanded Enchantments + Enchantment Descriptions: Adds Lifesteal, Auto-Smelt, Tank, Elytra upgrades & full tooltips."),
                        new Entry("Full-Stand Trading Halls & Guaranteed Cleric XP Bottles", COLOR_CYAN, "12 Full Stands in Twilight Town • 8 Full Stands in Charter • Master Cleric Guarantee",
                                "• Twilight Town's Grand Twilight Market now spawns with ALL 12 villager stalls populated (2 Librarians, Cleric, Fletcher, Cartographer, Farmer, Armorer, Toolsmith, Weaponsmith, Mason, Butcher & Shepherd) + Central Emerald Pedestal for a Trading Post!\n"
                                + "• Guild Trading Hall Charter (2 Logs + Paper + 2 Bookshelves + Emerald Block + 3 Stone Bricks): Sneak+Right-Click to preview 11×15, Right-Click to build a covered 8-stall trading hall with ALL 8 stalls pre-populated with villagers!\n"
                                + "• Guaranteed Master Cleric Bottles o' Enchanting: Every Master-level (Lvl 5) Cleric is guaranteed to offer Bottles o' Enchanting (3 Emeralds -> 1 Bottle o' Enchanting) IN ADDITION to End Remastered's Evil Eye / Ender Pearl trades — never overwritten by RNG!\n"
                                + "• Easy Villagers + Trade Cycling + Trading Post: Pick up villagers as items, 1-click reroll trades (C), and trade with every stall from one Trading Post block.")
                )
        ));

        // 8. Bosses & Dimensions
        list.add(new Chapter(
                "Bosses & Worlds",
                "Bosses, Adventure Dimensions & Overhauls",
                "Antarchy, World Bosses, Twilight Forest, Incendium, Nullscape & End Remastered",
                List.of(
                        new Entry("Antarchy (3 Dimensions + 8 Bosses)", COLOR_SUNSET, "Includes AntOS Computer Quests & Guidebook",
                                "Adds 3 massive ant-portal dimensions (Elythia, inverted-gravity Thoraxis, and Cavaryn), 50+ mobs, 8 epic bosses (King, Queen, Kraken, Brutalfly & more), absurd gear, and Big Bertha. Craft the AntOS Computer for full Antarchy quests!"),
                        new Entry("World Bosses, BoMD Reforged & Mutant Monsters", COLOR_GOLD, "Epic Encounters Across Every Dimension",
                                "• World Bosses: Custom shrines, ritual summons, raid rewards, trophies, and a final Primordial Boss.\n"
                                + "• Bosses of Mass Destruction Reforged: 4 iconic arena bosses — Night Lich, Obsidilith, Nether Gauntlet, and Void Blossom.\n"
                                + "• Mutant Monsters: Overworld mutant bosses (Creeper, Zombie, Skeleton, Enderman, Snow Golem, Spider Pig) & Chemical X."),
                        new Entry("The Twilight Forest & Boss Resurrection", COLOR_MINT, "Classic Progression Dimension",
                                "Build a 2x2 water pool surrounded by flowers and toss in a Diamond to enter The Twilight Forest: Naga, Lich, Hydra, Ur-Ghast, Snow Queen & more — plus Boss Resurrection pedestals so friends can refight bosses anytime!"),
                        new Entry("Worldgen, Nether & End Overhauls", COLOR_CYAN, "Terralith • Tectonic • Biomes O' Plenty • Incendium • Nullscape",
                                "• Overworld: Terralith (90+ biomes), Tectonic (epic mountains & deep rivers), Biomes O' Plenty, Dungeons and Taverns, Towns and Towers, Structory.\n"
                                + "• Incendium: Massive Nether overhaul (height 192, 8 biomes, 9 castles/structures, mini-bosses).\n"
                                + "• Nullscape + End Remastered + True Ending: Collect 12 unique Eyes to enter an overhauled floating-island End and face a multi-phase Ender Dragon!")
                )
        ));

        // 9. Weapons, Armor & Trims
        list.add(new Chapter(
                "Weapons & Armor",
                "Weapons, Armor Sets & Custom Armor Trims",
                "Crisp Vanilla Combat + Rich Progression Tiers & 3D Animated Armor",
                List.of(
                        new Entry("More Gears, Immersive Armors & Armor of the Ages", COLOR_GOLD, "Huge Variety of Playstyles & Set Perks",
                                "• More Gears: Bronze, Steel, Ruby, Echoite (Deep Dark), Titanium & unbreakable Enderite gear, Enderite Trident & Unbreakable Enderite Elytra.\n"
                                + "• Immersive Armors: Craftable armor sets with unique abilities (Steampunk, Warrior, Heavy, Robe, Slime, Divine, Prismarine, Wither, Bone).\n"
                                + "• Armor of the Ages: Rich 3D animated historical sets (Samurai, Medieval, Mayan & more)."),
                        new Entry("Advanced Netherite, Mythic Upgrades & Forbidden & Arcanus", COLOR_LILAC, "Endgame Forging & Unbreakable Gear",
                                "• Advanced Netherite: Upgrade Netherite with Iron, Gold, Emerald & Diamond tiers.\n"
                                + "• Mythic Upgrades: Rare gems (Ruby, Sapphire, Jade, Topaz, Ametrine, Aquamarine) with combat perks.\n"
                                + "• Forbidden & Arcanus: Multiblock Hephaestus Forge rituals, Draco Arcanus armor & Eternal Stellas (make any item unbreakable!)."),
                        new Entry("Full Armor & Elytra Trims Suite", COLOR_CYAN, "Stackable & Custom Trims",
                                "• Elytra Trims: Apply trims, banners, dyes & glow ink to Elytras.\n"
                                + "• Stackable Trims + Stackable Elytra Trims: Layer multiple trim patterns/colors on one piece.\n"
                                + "• Distracting Trims: Gold-trimmed armor pacifies Piglins.\n"
                                + "• Armor Trim Template: Design and save your own custom trim patterns in-game!")
                )
        ));

        // 10. ★ AE2 Step-by-Step Guide
        list.add(new Chapter(
                "★ AE2 Guide",
                "Applied Energistics 2 — Step-by-Step Guide",
                "Digital Storage, DISK Drives (No Type Limit!), Channels, Autocrafting & Infinite Wireless",
                List.of(
                        new Entry("Step 1: Meteors, Presses & Certus Quartz", COLOR_CYAN, "Craft a Meteorite Compass (4 Iron + 1 Compass)",
                                "1. Follow the Meteorite Compass to a Sky Stone Meteorite and break the Mysterious Cube in the center — it drops all 4 Inscriber Presses (Calculation, Engineering, Logic, Silicon).\n"
                                + "2. Collect Certus Quartz & Budding Certus Quartz inside the meteor! Place powered Crystal Growth Accelerators next to Budding Quartz for fast automated crystal farming."),
                        new Entry("Step 2: Charger, Fluix Crystals & Power", COLOR_GOLD, "Water Mixing: Charged Certus + Redstone + Nether Quartz",
                                "1. Craft a Charger (power it with Mekanism/Powah FE or a wooden Crank) to turn Certus Quartz into Charged Certus Quartz.\n"
                                + "2. Toss 1 Charged Certus Quartz + 1 Redstone + 1 Nether Quartz into a puddle of Water -> transforms into 2 Fluix Crystals!\n"
                                + "3. Connect ANY FE power cable (Mekanism Universal Cable / Powah! Energy Cable) into an Energy Acceptor to power your whole ME network."),
                        new Entry("Step 3: First ME Network (Use DISK Drives!)", COLOR_MINT, "PRO TIP: AE2 Objects DISK Cells have NO 63-item-type limit!",
                                "1. Place an Energy Acceptor + ME Drive + ME Crafting Terminal connected with ME Glass/Fluix Cables.\n"
                                + "2. Standard ME Item Storage Cells hold 63 unique item types — instead, craft DISK Drives (1k to 256k DISK) from AE2 Objects! DISK cells store UNLIMITED unique item types cleanly.\n"
                                + "3. Also attach an ME Storage Bus to a Storage Drawers Controller or Sophisticated Storage Controller to view all bulk chests right inside your ME Terminal!"),
                        new Entry("Step 4: Channels & The ME Controller", COLOR_SUNSET, "Normal Cable = 8 Channels • Dense Cable = 32 Channels",
                                "• Without an ME Controller, an entire network supports max 8 devices (Drives, Terminals, Buses, Pattern Providers).\n"
                                + "• Craft an ME Controller (Sky Stone + Fluix + Engineering Processor; build hollow frames up to 7x7x7). Every face outputs 32 channels over Dense Cables!\n"
                                + "• Use Smart Cables to visually see exactly how many channels are in use on each line."),
                        new Entry("Step 5: Autocrafting & Processing Automation", COLOR_LILAC, "Crafting CPU + Pattern Providers + Molecular Assemblers",
                                "1. Build a rectangular Crafting CPU multiblock (Crafting Storage + Crafting Co-Processing Units + optional Crafting Monitor).\n"
                                + "2. Place ME Pattern Providers touching Molecular Assemblers (for crafting table recipes) OR touching Mekanism/Powah machines (for smelting/infusing — set the machine's side to Auto-Eject back into the Pattern Provider!).\n"
                                + "3. Encode recipes at an ME Pattern Encoding Terminal onto Blank Patterns and insert them into the Pattern Provider."),
                        new Entry("Step 6: Infinite Cross-Dimension Wireless", COLOR_CYAN, "AEInfinityBooster Addon Included!",
                                "Place an ME Wireless Access Point on your network, link a Wireless Crafting Terminal inside it, and drop in an Infinity Range Card (unlimited distance) + Dimension Card (access your full ME network from the Nether, End, Twilight Forest & Antarchy!).")
                )
        ));

        // 11. ★ Mekanism Step-by-Step Guide
        list.add(new Chapter(
                "★ Mekanism Guide",
                "Mekanism 26.3 — Step-by-Step Guide",
                "Osmium, Metallurgic Infuser, 2x-5x Ore Processing, Digital Miner, Fission, MekaSuit & Fusion",
                List.of(
                        new Entry("Step 1: Osmium, Free Power & Metallurgic Infuser", COLOR_CYAN, "PRO TIP: Enrich Coal/Redstone/Diamond first for 8x output!",
                                "1. Mine Osmium Ore (use Prospector's Ore Lens!) and craft a Heat Generator or Wind Generator (place Wind Generators high up at Y=150+ for huge free FE!) plus Basic Universal Cables.\n"
                                + "2. Craft a Metallurgic Infuser:\n"
                                + "   • Iron + Redstone -> Enriched Alloy\n"
                                + "   • Osmium + Redstone -> Basic Control Circuit\n"
                                + "   • Iron + Coal -> Enriched Iron -> + Coal -> Steel Dust -> smelt to Steel!\n"
                                + "3. ALWAYS run Redstone, Coal, Diamond & Obsidian through an Enrichment Chamber first — Enriched items give 80 mB instead of 10 mB (8x cheaper!)."),
                        new Entry("Step 2: Factories, Upgrades & Configurator", COLOR_GOLD, "Shift+Scroll with Configurator to switch Item/Energy/Gas modes",
                                "• Right-click any Mekanism machine with Basic -> Advanced -> Elite -> Ultimate Tier Installers to upgrade it into a Factory (up to 9 parallel slots at once!).\n"
                                + "• Install 8x Speed Upgrades + 8x Energy Upgrades (+ Muffling Upgrades) in every machine!\n"
                                + "• Use the Configurator (Shift+Right-Click pipe ends) to toggle Pull / Push / Normal on Logistical Transporters, Mechanical Pipes & Pressurized Tubes."),
                        new Entry("Step 3: Ore Multiplication (2x -> 3x -> 4x -> 5x!)", COLOR_MINT, "See next chapter '★ Mekanism Chem' for exact reactions!",
                                "• 2x (Early): Enrichment Chamber -> Energized Smelter.\n"
                                + "• 3x (Mid): Electrolytic Separator (Water -> Hydrogen + Oxygen) -> pump Oxygen into Purification Chamber (Raw Ore -> Clumps) -> Crusher -> Enrichment Chamber -> Smelter.\n"
                                + "• 4x (Late): Thermal Evaporation Plant (Water -> Brine) -> Electrolytic Separator (Chlorine) -> Chemical Infuser (HCl Gas) -> Chemical Injection Chamber (Shards) -> 3x chain.\n"
                                + "• 5x (Endgame): Sulfuric Acid -> Chemical Dissolution Chamber -> Chemical Washer -> Chemical Crystallizer -> 4x chain!"),
                        new Entry("Step 4: Ethylene Power, Digital Miner & QIO", COLOR_LILAC, "Best Mid-Game Power & Quarry",
                                "• Ethylene Gas-Burning Generator: Crusher (crops -> Bio Fuel) -> Pressurized Reaction Chamber (+ Water + Hydrogen) -> Ethylene Gas -> Gas-Burning Generator produces massive FE!\n"
                                + "• Digital Miner: Set radius (up to 32), Y-range, and add a Tag Filter 'c:ores' — extracts every ore directly without wrecking the landscape!\n"
                                + "• QIO Storage: Endgame wireless billion-item storage (QIO Drive Array + Dashboard + Portable Dashboard)."),
                        new Entry("Step 5: Fission Reactor, Polonium & MekaSuit", COLOR_SUNSET, "CRITICAL: Never let a Fission Reactor run out of Water!",
                                "1. Build a hollow Fission Reactor (Casing + Reactor Glass + Fuel Assemblies + Control Rods + 4 Ports: Coolant In, Fuel In, Steam Out, Waste Out).\n"
                                + "2. Pump abundant Water (Eternal Sink/Electric Pumps) before activating! Pipe Steam into an Industrial Turbine for massive FE.\n"
                                + "3. Pipe Radioactive Waste via Pressurized Tubes to a Solar Neutron Activator (sunlight!) -> Polonium -> PRC -> Polonium Pellets to forge the invincible MekaSuit & Meka-Tool!"),
                        new Entry("Step 6: Fusion Reactor & Antimatter (SPS)", COLOR_GOLD, "Infinite Endgame Power",
                                "Pump Deuterium (Electric Pump w/ Filter Upgrade -> Heavy Water -> Separator) + Tritium (Thermal Evap -> Liquid Lithium -> Solar Neutron Activator) into a Fusion Reactor and fire a 400 MFE Laser Amplifier pulse into the Laser Focus Matrix to ignite infinite clean power!")
                )
        ));

        // 12. ★ Mekanism Chemical Reactions Reference
        list.add(new Chapter(
                "★ Mekanism Chem",
                "Mekanism — Chemical Reactions & Chains Guide",
                "Complete Machine-by-Machine Reference: HCl, Sulfuric Acid, Ethylene/HDPE, Fissile Fuel, Polonium, Antimatter & Fusion",
                List.of(
                        new Entry("1. Electrolytic Splits & Infuser Enrichment", COLOR_CYAN, "Foundation Reactions Used by Almost Every Chain",
                                "• Electrolytic Separator (Water): 2 mB Water -> 2 mB Hydrogen (H2) + 1 mB Oxygen (O2)\n"
                                + "• Electrolytic Separator (Brine): 10 mB Brine -> 1 mB Sodium (Na) + 1 mB Chlorine (Cl)\n"
                                + "• Electrolytic Separator (Heavy Water): 2 mB Heavy Water -> 2 mB Deuterium + 1 mB Oxygen\n"
                                + "• TIP: Always set unused side tank to 'Dump Excess' (NOT 'Dump'!) so the separator never stalls when one output fills!\n"
                                + "• Metallurgic Infuser (ALWAYS Enrich first -> 80 mB vs 10 mB):\n"
                                + "   - Enriched Carbon + Iron -> Enriched Iron -> + Carbon -> Steel Dust -> Steel\n"
                                + "   - Enriched Redstone + Iron -> Infused Alloy | + Osmium -> Basic Control Circuit\n"
                                + "   - Enriched Diamond + Infused Alloy -> Reinforced Alloy\n"
                                + "   - Enriched Refined Obsidian + Reinforced Alloy -> Atomic Alloy\n"
                                + "   - Enriched Tin (10 mB) + 3 Copper -> 4 Bronze"),
                        new Entry("2. Hydrogen Chloride (HCl) & 4x Ore Chain", COLOR_MINT, "Thermal Evap -> Separator -> Chemical Infuser -> Injection",
                                "• Step A — Brine: Thermal Evaporation Plant (build 4x4 base, up to 18 tall, heated by Solar/Resistive Heater): Water -> Brine\n"
                                + "• Step B — Chlorine: Electrolytic Separator: Brine -> Chlorine + Sodium (dump excess Sodium or save for coolant!)\n"
                                + "• Step C — HCl Gas: Chemical Infuser: 1 mB Hydrogen + 1 mB Chlorine -> 1 mB Hydrogen Chloride (HCl)\n"
                                + "• 4x Ore Chain: 3 Raw Ore + HCl -> [Chemical Injection Chamber] -> 8 Shards -> (+ O2 in Purification Chamber) -> 8 Clumps -> [Crusher] -> 8 Dirty Dust -> [Enrichment Chamber] -> 8 Dust -> [Smelter] -> 8 Ingots!"),
                        new Entry("3. Sulfuric Acid (H2SO4) & 5x Ore Slurry Chain", COLOR_GOLD, "Sulfur -> SO2 -> SO3 + Water Vapor -> Sulfuric Acid",
                                "• Sulfur Sources: Crusher (Gunpowder -> Sulfur) OR PRC (1 Coal/Charcoal + 100 mB Water + 100 mB Oxygen -> 1 Sulfur Dust + 100 mB Hydrogen) OR Nether Sulfur!\n"
                                + "• Step A — SO2: Chemical Oxidizer: 1 Sulfur Dust -> 100 mB Sulfur Dioxide (SO2)\n"
                                + "• Step B — SO3: Chemical Infuser: 2 mB SO2 + 1 mB Oxygen -> 2 mB Sulfur Trioxide (SO3)\n"
                                + "• Step C — Water Vapor: Rotary Condensentrator (DECONDENSENTRATING mode!): Water (fluid) -> Water Vapor (gas)\n"
                                + "• Step D — H2SO4: Chemical Infuser: 1 mB Sulfur Trioxide + 1 mB Water Vapor -> 1 mB Sulfuric Acid (H2SO4)\n"
                                + "• 5x Ore Chain: 3 Raw Ore + 200 mB Sulfuric Acid -> [Chemical Dissolution Chamber] -> 2000 mB Dirty Slurry -> (+ Water in Chemical Washer) -> 2000 mB Clean Slurry -> [Chemical Crystallizer] -> 10 Crystals -> feed into 4x Injection (+HCl) -> 3x Purification (+O2) -> Crusher -> Enrichment -> Smelter (10 Ingots per 3 Raw Ore = 3.33x Raw / 5x Ore Block!)"),
                        new Entry("4. Bio-Fuel, Ethylene Power & HDPE Plastic", COLOR_LILAC, "Best Mid-Game Power + Needed for Mulch, MekaSuit & Rockets",
                                "• Step A — Bio Fuel: Crusher (Melon Slices, Potatoes, Apples, Saplings, Wheat -> 2 to 5 Bio Fuel each)\n"
                                + "• Step B — Ethylene Gas: Pressurized Reaction Chamber (PRC #1):\n"
                                + "   2 Bio Fuel + 10 mB Water + 100 mB Hydrogen -> 1 Substrate + 100 mB Ethylene Gas\n"
                                + "• Power Route: Pipe Ethylene Gas directly into a Gas-Burning Generator (massive steady FE!)\n"
                                + "• Plastic Route:\n"
                                + "   1. Rotary Condensentrator (CONDENSENTRATING mode!): Ethylene Gas -> Liquid Ethylene\n"
                                + "   2. PRC #2: 1 Substrate + 50 mB Liquid Ethylene + 10 mB Oxygen -> 1 HDPE Pellet\n"
                                + "   3. Enrichment Chamber: 3 HDPE Pellets -> 1 HDPE Sheet!"),
                        new Entry("5. Fissile Fuel Chain (Uranium -> UF6 -> Fission)", COLOR_SUNSET, "Uranium + Fluorite + Sulfuric Acid -> Fissile Fuel",
                                "• Branch A (Uranium Oxide):\n"
                                + "   1. Enrichment Chamber: 2 Uranium Ingots (or 1 Raw/Dust) -> Yellow Cake Uranium\n"
                                + "   2. Chemical Oxidizer: 1 Yellow Cake Uranium -> 250 mB Uranium Oxide (UO2)\n"
                                + "• Branch B (Hydrofluoric Acid):\n"
                                + "   3. Chemical Dissolution Chamber: 1 Fluorite + 200 mB Sulfuric Acid -> 200 mB Hydrofluoric Acid (HF)\n"
                                + "• Combine & Centrifuge:\n"
                                + "   4. Chemical Infuser: 1 mB Uranium Oxide + 1 mB Hydrofluoric Acid -> 2 mB Uranium Hexafluoride (UF6)\n"
                                + "   5. Isotopic Centrifuge: 1 mB Uranium Hexafluoride -> 1 mB Fissile Fuel!\n"
                                + "• Pipe Fissile Fuel into your Fission Reactor Fuel Port via Pressurized Tubes!"),
                        new Entry("6. Nuclear Waste, Polonium, Plutonium & Antimatter", COLOR_SUNSET, "NEVER break a tube/barrel containing Radioactive Gas!",
                                "• Fission Reactor: Fissile Fuel + Water -> Steam (pipe to Turbine) + Nuclear Waste (pipe via Pressurized Tubes)\n"
                                + "• Polonium (for MekaSuit & SPS): Solar Neutron Activator (direct sky access, Overworld/End): 10 mB Nuclear Waste -> 1 mB Polonium\n"
                                + "• Plutonium (for Reprocessed Fissile Fuel & Pellets): Isotopic Centrifuge: 10 mB Nuclear Waste -> 1 mB Plutonium\n"
                                + "• Pellets (PRC): 1 Fluorite Dust + 1000 mB Water + 1000 mB Polonium (or Plutonium) -> 1 Pellet + 1000 mB Spent Nuclear Waste\n"
                                + "• Spent Nuclear Waste: Pipe into Radioactive Waste Barrels (decays safely over time — never break them while full!)\n"
                                + "• Antimatter (Supercritical Phase Shifter / SPS): 1000 mB Polonium + 400 MFE -> 1 mB Antimatter -> [Chemical Crystallizer] (1000 mB -> 1 Antimatter Pellet) -> fuels the Antiprotonic Nucleosynthesizer!"),
                        new Entry("7. Fusion Reactor Fuel (Deuterium, Tritium & D-T)", COLOR_GOLD, "Infinite Clean Power — Zero Radioactive Waste!",
                                "• Deuterium: Place an Electric Pump with a Filter Upgrade over an infinite Water source -> Heavy Water -> [Electrolytic Separator] -> Deuterium (+ Oxygen)\n"
                                + "• Tritium:\n"
                                + "   1. Thermal Evaporation Plant #2: Brine -> Liquid Lithium\n"
                                + "   2. Rotary Condensentrator (Decondensentrating): Liquid Lithium -> Lithium Gas\n"
                                + "   3. Solar Neutron Activator (sunlight!): 1 mB Lithium Gas -> 1 mB Tritium\n"
                                + "• D-T Fuel (Ignition + Max Output): Chemical Infuser: 1 mB Deuterium + 1 mB Tritium -> 2 mB D-T Fuel\n"
                                + "• Ignition: Fill a Hohlraum with 1000 mB D-T Fuel, put it in the Fusion Reactor Controller, charge a Laser Amplifier to 400+ MFE aimed at the Laser Focus Matrix, trigger redstone, and keep Deuterium + Tritium flowing!"),
                        new Entry("8. Sodium Coolant Loop & Pipe Cheatsheet", COLOR_CYAN, "High-Burn-Rate Fission Cooling + Quick Pipe Reference",
                                "• Sodium Fission Loop (3x safer high burn rates):\n"
                                + "   Brine -> Separator -> Sodium Gas -> Rotary Condensentrator (Condensentrate) -> Liquid Sodium -> Fission Reactor -> Superheated Sodium -> Thermoelectric Boiler (+ Water) -> Steam (to Turbine) + Cooled Sodium (loops back to Reactor!)\n"
                                + "• Quick Mekanism Pipe Guide (Shift+Right-Click end with Configurator to Pull/Push):\n"
                                + "   - Pressurized Tubes: ALL Gases, Slurries, Infuse Types, Pigments & Radioactive Chemicals\n"
                                + "   - Mechanical Pipes: Fluids (Water, Brine, Heavy Water, Steam Fluid, Liquid Lithium/Ethylene/Sodium)\n"
                                + "   - Universal Cables: Forge Energy (FE) | Logistical Transporters: Items | Thermodynamic Conductors: Heat\n"
                                + "   - Rotary Condensentrator Toggle: 'Decondensentrating' = Fluid -> Gas | 'Condensentrating' = Gas -> Fluid!")
                )
        ));

        // 12. ★ Powah! & ProjectE (Covalence) Guide
        list.add(new Chapter(
                "★ Powah & ProjectE",
                "Powah! & Covalence (ProjectE + ProjectEX) Guide",
                "Energizing Orb, Zero-Fuel Thermo Power, Wireless Charging, EMC Farms & Power Flowers",
                List.of(
                        new Entry("Powah! Step 1: Energizing Orb & Tier Progression", COLOR_GOLD, "Starter -> Basic -> Hardened -> Blazing -> Niotic -> Spirited -> Nitro",
                                "1. Place an Energizing Orb with 2-4 Energizing Rods aimed at it (connect Rods to any FE power cable — higher-tier rods craft dramatically faster!).\n"
                                + "2. Key Energizing Recipes:\n"
                                + "   • Iron + Gold -> Energized Steel (Hardened tier)\n"
                                + "   • Blaze Rod -> Blazing Crystal (Blazing tier)\n"
                                + "   • Diamond -> Niotic Crystal | Emerald -> Spirited Crystal\n"
                                + "   • Nether Star + 2 Redstone Blocks + 1 Blazing Crystal Block -> Nitro Crystal!"),
                        new Entry("Powah! Step 2: Best Easy Power & Wireless Charging", COLOR_CYAN, "Silent, Infinite, Zero-Fuel Power + Cross-Dimension Charging",
                                "• Best Set-and-Forget Power: Place a Nitro/Spirited Thermo Generator directly on top of a Blazing Crystal Block (or Magma/Lava) and pipe in Water — infinite zero-fuel FE forever!\n"
                                + "• Ender Cells & Ender Gates: Bind wireless energy channels across your entire base & dimensions.\n"
                                + "• Player Transmitter (+ Dimensional Binding Card): Automatically keeps your MekaSuit, tools, and inventory charged from anywhere in any dimension!"),
                        new Entry("Covalence (ProjectE+EX) Step 1: Transmutation & EMC", COLOR_LILAC, "Equivalent Exchange for MC 26.3",
                                "1. Craft the Philosopher's Stone (4 Glowstone + 4 Redstone + 1 Diamond) -> use it to craft the Transmutation Table (and later the portable Transmutation Tablet).\n"
                                + "2. Drop items into the burn slot to learn their pattern and bank their EMC value. Pull out unlimited copies of any learned block or ingot anytime!"),
                        new Entry("Covalence Step 2: Power Flowers, Gem Armor & AE2 Links", COLOR_MINT, "Passive Millions of EMC/sec + Infinite AE2 Autocrafting",
                                "• Upgrade Energy Collectors (MK1-MK16) + Antimatter Relays and combine them into compact ProjectEX Power Flowers for passive hands-free EMC generation!\n"
                                + "• Craft Dark Matter -> Red Matter -> Gem Armor for endgame flight & protection.\n"
                                + "• Pro Tip: Connect a Personal or Team EMC Link to an AE2 Storage Bus so your ME network can pull infinite EMC items directly for autocrafting!")
                )
        ));

        // 13. ★ Occultism, Hephaestus Forge & Skills Guide
        list.add(new Chapter(
                "★ Occultism & Forge",
                "Occultism Rituals, Hephaestus Forge & Skill Trees",
                "Spirit Pentacles, 6x Ore Crushing, Unbreakable Eternal Stellas & RPG Progression",
                List.of(
                        new Entry("Occultism Step 1: Third Eye & Dictionary of Spirits", COLOR_SUNSET, "Start by breaking tall grass for Demon's Dream Seeds!",
                                "1. Grow Demon's Dream Fruit and eat one to gain Third Eye — while active, special Otherstone and Otherworld Trees reveal themselves in the world so you can harvest them!\n"
                                + "2. Craft the Dictionary of Spirits (Book + Demon's Dream Fruit). Inside ANY ritual page, click the Eye/Visualize button to project a 3D hologram right in the world showing where to draw Chalk & place Candles/Skulls/Sacrificial Bowls!"),
                        new Entry("Occultism Step 2: 6x Ore Crushers & Dimensional Miners", COLOR_GOLD, "Up to 6x Raw Ore Dust Multiplication!",
                                "• Craft White -> Gold -> Purple -> Red Chalk to unlock higher-tier rituals.\n"
                                + "• Summon Foliot (2x) -> Djinni (3x) -> Afrit (4x) -> Marid (6x!) Crusher Spirits — drop raw ores near them and they crush every raw ore into up to 6 dusts!\n"
                                + "• Build a Dimensional Mineshaft + Miner Spirit Lamp to mine infinite vanilla & modded ores passively from another dimension."),
                        new Entry("Forbidden & Arcanus: Hephaestus Forge & Eternal Stellas", COLOR_LILAC, "Make ANY Weapon, Keyblade, Tool or Armor 100% Unbreakable!",
                                "1. Build the 9x9 Polished Darkstone base (4 Arcane Chiseled Polished Darkstone + 9 Chiseled Arcane Polished Darkstone + Polished Darkstone tiles; check JEI for the exact 9x9 layout).\n"
                                + "2. Place a Smithing Table in the center and Right-Click it with Mundabitur Dust -> transforms into the Hephaestus Forge!\n"
                                + "3. Surround with Darkstone Pedestals, fill Aureal/Souls/Blood/XP, and strike with a Blacksmith Gavel to forge Eternal Stellas — combine an Eternal Stella with ANY gear to make it permanently UNBREAKABLE!"),
                        new Entry("Pufferfish's Skills & Stronger Skill Tree", COLOR_CYAN, "Permanent Passive RPG Upgrades",
                                "Open your Skill Tree screen as you fight, mine, and explore to spend earned skill points on permanent Melee, Ranged, Health, Strength, Luck & Mobility boosts!")
                )
        ));

        // 12. Cooking, Farming & Fishing
        list.add(new Chapter(
                "Cook, Farm & Fish",
                "Animals, Farming, Cooking & Aquaculture 2",
                "Easier Animals (Golden Lasso & Pasture Horn), Farmer's Delight, Kitchens & Biome Fishing",
                List.of(
                        new Entry("Easier Animals: Golden Lasso & Shepherd's Pasture Horn", COLOR_GOLD, "Horizon Pack Core • Summon & Pocket-Transport Any Animal!",
                                "• Shepherd's Pasture Horn (3 Copper + Wheat + Amethyst + Emerald): Sneak+Right-Click to pick from 10 farm & pet animals (Cow, Sheep, Pig, Chicken, Rabbit, Horse, Bee, Wolf, Cat, Mooshroom); Right-Click ground with 4x matching feed (Wheat, Carrots, Seeds, Apples, Flowers, Bones, Fish, Red Mushrooms) to summon a friendly animal on the spot!\n"
                                + "• Golden Animal Lasso (4 String + 4 Gold + Amethyst — plus 1 free in Twilight Town's Animal Pen barrel!): Right-Click ANY passive/tamed animal (vanilla or modded) to pocket it with full wool color, horse stats, saddle, collar & custom name preserved; Right-Click any block to release it anywhere (works across Waystones & dimensions!).\n"
                                + "• Twilight Town Animal Pens & Mature Crops: Start with live Cows, Sheep, Pigs, Chickens & mature Wheat, Carrots, Potatoes, Beetroots, Sugar Cane, Pumpkins, Melons & Sweet Berries right at spawn!"),
                        new Entry("Aquaculture 2 (Overhauled Fishing)", COLOR_CYAN, "30+ Biome Fish & Neptunium Gear",
                                "Fish up 30+ biome-specific fish across vanilla and modded biomes, customize Iron/Gold/Diamond/Neptunium rods with hooks & bobbers in a Tackle Box, open Lockboxes & Treasure Chests, and forge Neptunium armor & tools!"),
                        new Entry("Farmer's Delight Neoforged", COLOR_SUNSET, "Cooking Pot, Skillet, Crops & Placeable Feasts",
                                "Grow tomatoes, onions, cabbages & rice on Rich Soil; cook hearty meals in a Cooking Pot or Skillet for Nourishment & Comfort buffs; and place multi-serving Feasts for friends!"),
                        new Entry("Cooking & Farming for Blockheads", COLOR_MINT, "Multiblock Kitchens & Seed Market",
                                "• Cooking for Blockheads: Connect a Cooking Table, Fridge, Oven, Sink & Spice Rack to craft any meal in 1 click using ingredients from your whole kitchen.\n"
                                + "• Farming for Blockheads: Place a Market merchant to buy any vanilla or modded seed/sapling right at your base.")
                )
        ));

        // 13. Storage, Maps & Co-op
        list.add(new Chapter(
                "Storage & Co-op",
                "Storage, Death Recovery, Maps & Multiplayer",
                "Backpacks, Gravestones, Shared World Map, Teams & Proximity Voice",
                List.of(
                        new Entry("Gravestone Mod & Storage Suite", COLOR_GOLD, "Never Lose Gear • Massive Organization",
                                "• Gravestone Mod: Death creates an engraved tombstone storing all items + gives an Obituary with exact coordinates.\n"
                                + "• Sophisticated Backpacks & Storage: Wearable Curios backpacks with magnet, auto-feed, smelting, crafting & stack upgrades + huge chests/barrels.\n"
                                + "• Storage Drawers: Clean visual wall storage for bulk building materials."),
                        new Entry("JEI, Jade & Inventory Quality of Life", COLOR_CYAN, "Smooth Everyday Crafting",
                                "• JEI: Search every item, recipe & Mekanism/AE2 machine.\n"
                                + "• Jade: Top-center HUD tooltip showing blocks, crops, machines, EMC & mobs.\n"
                                + "• Inventory Sorter (Middle-Click any inventory, chest, or modded container to sort cleanly!), Carry On (Sneak+Right-Click empty hands to pick up chests/mobs), Mouse Tweaks, Crafting Tweaks, Inventory Essentials & AppleSkin."),
                        new Entry("Multiplayer: Lootr, Teams, Shared Map & Voice Chat", COLOR_LILAC, "Built for Playing With Friends",
                                "• Lootr: Every dungeon, structure, village, End City & modded loot chest/barrel is instanced per player — nobody ever misses out on loot!\n"
                                + "• Open Parties and Claims: Create/join teams (/openpac-parties), ally friends, and claim chunks directly on Xaero's World Map.\n"
                                + "• Unified Xaero Worldmap: Automatically shares explored map regions across everyone on the server!\n"
                                + "• Simple Voice Chat: In-game proximity voice chat & groups (UDP port 24454).")
                )
        ));

        return list;
    }
}
