package xyz.etworks.marshintine;

import xyz.etworks.marshintine.MarshintineGameApp.ItemDrop;
import xyz.etworks.marshintine.MarshintineGameApp.MobEntity;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;
import static xyz.etworks.marshintine.MarshintineGameApp.*;

/**
 * Input handling extraction: installs the GLFW keyboard, character, scroll, cursor and mouse-button
 * callbacks. Menu/chat routing stays here while world state lives on {@link MarshintineGameApp},
 * world persistence on {@link MarshintineWorldLifecycle}.
 */
public final class MarshintineInputHandler {
    /**
     * v0.1.66: whether right-clicking with this item puts it in the world as a block. Every id below 156 used to count,
     * so a Highland Apple (24) held when not hungry, a stick, an ingot, bread or a sword was placed as a broken block.
     * Now only real blocks are: the registry's block items, Rose Dust (35, laid as a trail) and Sweet Roseberries
     * (102, planted as a bush).
     */
    /** Ground a berry bush grows in: grass, dirt (tilled soil included) and moss (v0.1.66). */
    static boolean berryGround(int id) { return id == GRASS || id == DIRT || id == LUSH_MOSS; }

    static boolean placesAsBlock(int id) {
        if (MarshintineBeds.isBed(id)) return true;   /* v0.1.205 the coloured beds (728 and up) could not be placed */
        if (MarshintineFlatBlocks.isFlat(id)) return true;   // v0.1.170 the Flattening: a flattened block is placed as itself
        if (id <= 0 || id > 255) return false;
        if (id == 35 || id == 102) return true;
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id);
        return d == null ? id < 156 : d.block;
    }


    private MarshintineInputHandler() {}

    public static void install(long window, MarshintineGameApp app) {
            org.lwjgl.glfw.GLFWKeyCallbackI keyInner = (win, key, scancode, action, mods) -> {
                // OPTIONS_KEY_REBIND: while a Controls button waits for a key, the next press is the new binding
                if (MarshintineSettingsScreen.captureKey(key, action)) return;
                // v0.1.8: F6 opens the SOCIAL screen (chat mesh, friends, co-op); while open it takes every key
                if (action != GLFW_RELEASE && app.social.open) { app.social.key(key); return; }
                if (action == GLFW_PRESS && key == GameOptions.Key.SOCIAL.code && app.menu.screen == BetaMenuSystem.Screen.IN_GAME && !app.chat.chatOpen) { app.social.toggle(); return; }
                // v0.1.5: an open book takes every key (typing, Backspace, Enter, page turns; ESC closes and saves)
                if (app.menu.screen == BetaMenuSystem.Screen.BOOK_UI) { app.menu.book.key(key, action); if (app.menu.book.closeRequested) app.closeBook(); return; }
                if (app.menu.screen == BetaMenuSystem.Screen.SIGN_UI) { app.signs.key(key, action); if (app.signs.closeRequested) app.closeSignEditor(); return; }
                if (app.menu.screen == BetaMenuSystem.Screen.SKIN_WARDROBE && (action == GLFW_PRESS || action == GLFW_REPEAT) && key != GLFW_KEY_ESCAPE) { app.menu.workshop.key(app.menu, key, glfwGetKey(win, GLFW_KEY_LEFT_CONTROL) == GLFW_PRESS || glfwGetKey(win, GLFW_KEY_RIGHT_CONTROL) == GLFW_PRESS || glfwGetKey(win, GLFW_KEY_LEFT_SUPER) == GLFW_PRESS || glfwGetKey(win, GLFW_KEY_RIGHT_SUPER) == GLFW_PRESS); return; }   /* v0.1.198 Skin Workshop keys */
                if (app.menu.screen == BetaMenuSystem.Screen.CORE_UI && app.menu.coreEditor != null) { boolean ctl = glfwGetKey(win, GLFW_KEY_LEFT_CONTROL) == GLFW_PRESS || glfwGetKey(win, GLFW_KEY_RIGHT_CONTROL) == GLFW_PRESS || glfwGetKey(win, GLFW_KEY_LEFT_SUPER) == GLFW_PRESS || glfwGetKey(win, GLFW_KEY_RIGHT_SUPER) == GLFW_PRESS; app.menu.coreEditor.key(key, action, ctl, glfwGetKey(win, GLFW_KEY_LEFT_SHIFT) == GLFW_PRESS); if (app.menu.coreEditor.closeRequested) app.closeCoreEditor(); return; }   /* v0.1.197 */
                if (app.menu.screen == BetaMenuSystem.Screen.VOID_TERMINAL) { MarshintineVoidNet.key(key, action); if (MarshintineVoidNet.closeRequested) app.closeVoidTerminal(); return; }   // v0.1.25
                if (app.menu.screen == BetaMenuSystem.Screen.CATALOG) { app.menu.catalog.key(key, action, key == GameOptions.Key.INVENTORY.code); if (app.menu.catalog.closeRequested) app.closeCatalog(); return; }   // v0.1.6
                // CHAT_KEY_ROUTER: Enter sends/runs command, Backspace deletes, ESC closes app.chat cleanly
                if (app.chat.isOpen()) {
                    if (action == GLFW_PRESS || action == GLFW_REPEAT) {
                        if (key == GLFW_KEY_ESCAPE && action == GLFW_PRESS) {
                            app.chat.chatOpen = false;
                            return;
                        }
                        if (key == GLFW_KEY_BACKSPACE) {
                            app.chat.backspace();
                            return;
                        }
                        if ((key == GLFW_KEY_ENTER || key == GLFW_KEY_KP_ENTER) && action == GLFW_PRESS) {
                            app.chat.submit(app.playerName, app.commandHost());
                            return;
                        }
                    }
                    return;
                }
                // v0.1.27: keys bound to attack / use / pick act like those mouse buttons; toggle sneak and sprint
                boolean play = app.menu.screen == BetaMenuSystem.Screen.IN_GAME && app.cursorLocked && !MarshintineSettingsScreen.open && !MarshintineVideoOptions.open && !BetterStatsTracker.statsOpen;
                if (play) MarshintineControls.toggleHook(key, action);
                if (MarshintineControls.keyAction(play, win, key, action, mods)) return;
                if (action == GLFW_PRESS || action == GLFW_REPEAT) {
                    if (key == GameOptions.Key.PERSPECTIVE.code && action == GLFW_PRESS && app.menu.screen == BetaMenuSystem.Screen.IN_GAME) app.thirdPerson = !app.thirdPerson;
                    else if (key == GameOptions.Key.JOURNAL.code && action == GLFW_PRESS && app.menu.screen == BetaMenuSystem.Screen.IN_GAME && !app.chat.isOpen()) { RecipeUnlockJournal.journalOpen = !RecipeUnlockJournal.journalOpen; } else if (key == GameOptions.Key.COMPENDIUM.code && action == GLFW_PRESS && app.menu.screen == BetaMenuSystem.Screen.IN_GAME && !app.chat.isOpen()) { MarshintineCompendium.open = !MarshintineCompendium.open; }   // v0.1.20 Highland Compendium
                    else if (MarshintineCompendium.open && (key == GLFW_KEY_LEFT || key == GLFW_KEY_RIGHT) && action == GLFW_PRESS) { MarshintineCompendium.turnPage(key == GLFW_KEY_LEFT ? -1 : 1); }
                    else if (key == GameOptions.Key.STATS.code && action == GLFW_PRESS && app.menu.screen == BetaMenuSystem.Screen.IN_GAME && !app.chat.isOpen()) { BetterStatsTracker.statsOpen = !BetterStatsTracker.statsOpen; app.cursorLocked = !BetterStatsTracker.statsOpen; glfwSetInputMode(win, GLFW_CURSOR, app.cursorLocked ? GLFW_CURSOR_DISABLED : GLFW_CURSOR_NORMAL); } else if (key == GLFW_KEY_F7 && action == GLFW_PRESS) { app.colorGradeMode = (app.colorGradeMode + 1) % 4; String[] mNames = {"VIBRANT HIGHLANDS", "GOLDEN HOUR", "ROSE NOCTURNE", "CLASSIC BETA"}; app.chat.addMessage("SHADER PRESET: " + mNames[app.colorGradeMode]); } else if (key == GameOptions.Key.HIDE_HUD.code && action == GLFW_PRESS) app.hideHud = !app.hideHud; else if (key == GameOptions.Key.SCREENSHOT.code && action == GLFW_PRESS) { int[] sw = new int[1], sh = new int[1]; glfwGetFramebufferSize(win, sw, sh); String saved = ScreenshotCapture.saveFramebuffer(sw[0], sh[0]); if (saved != null) app.chat.addMessage("SAVED SCREENSHOT: " + saved); } else if (key == GameOptions.Key.DEBUG.code && action == GLFW_PRESS) app.menu.showF3 = !app.menu.showF3; else if (key == GLFW_KEY_G && action == GLFW_PRESS && glfwGetKey(win, GameOptions.Key.DEBUG.code) == GLFW_PRESS) app.showChunkBorders = !app.showChunkBorders; else if (key == GLFW_KEY_P && action == GLFW_PRESS && glfwGetKey(win, GameOptions.Key.DEBUG.code) == GLFW_PRESS) { MarshintineFieldNotes.cycle(); app.menu.showF3 = true; }   /* v0.1.196 Field Notes pages */ else if (key >= GLFW_KEY_0 && key <= GLFW_KEY_9 && action == GLFW_PRESS && app.menu.showF3 && GameOptions.fieldNotesPage == 3 && glfwGetKey(win, GameOptions.Key.DEBUG.code) == GLFW_PRESS) MarshintineProfiler.select(key - GLFW_KEY_0);   /* v0.1.197 open a slice of the frame wheel */
                    else if (key == GLFW_KEY_BACKSPACE) app.menu.handleBackspace();
                    else if ((key == GameOptions.Key.CHAT.code || key == GameOptions.Key.COMMAND.code) && action == GLFW_PRESS && app.menu.screen == BetaMenuSystem.Screen.IN_GAME && !app.chat.isOpen()) { MarshintineControls.clearLatches(); app.chat.openChat(key == GameOptions.Key.COMMAND.code ? "/" : ""); }
                }
                if (key == GameOptions.Key.DROP.code && action == GLFW_PRESS && app.menu.screen == BetaMenuSystem.Screen.IN_GAME && !app.chat.isOpen() && !app.spectator) {
                    int dId = app.menu.invIds[app.selectedSlot];
                    int dCnt = app.menu.invCounts[app.selectedSlot];
                    if (dId != 0 && dCnt > 0) {
                        boolean dropAll = (glfwGetKey(win, GLFW_KEY_LEFT_CONTROL) == GLFW_PRESS || glfwGetKey(win, GLFW_KEY_RIGHT_CONTROL) == GLFW_PRESS);
                        int toDrop = dropAll ? dCnt : 1;
                        double radY = Math.toRadians(app.yaw);
                        double ox = app.px + Math.sin(radY) * 1.15, oz = app.pz - Math.cos(radY) * 1.15;
                        for (int k = 0; k < toDrop; k++) {
                            ItemDrop dropped = new ItemDrop(dId, ox + (app.worldRng.nextDouble() - 0.5) * 0.25, app.py + 1.1, oz + (app.worldRng.nextDouble() - 0.5) * 0.25);
                            dropped.tag = app.menu.invTags[app.selectedSlot];   // books keep their pages (v0.1.5)
                            app.drops.add(dropped);
                        }
                        app.menu.invCounts[app.selectedSlot] -= toDrop;
                        if (app.menu.invCounts[app.selectedSlot] <= 0) { app.menu.invCounts[app.selectedSlot] = 0; app.menu.invIds[app.selectedSlot] = 0; app.menu.invTags[app.selectedSlot] = 0; }   // v0.1.91: no wear left behind
                        SoundEngine.playPop(); app.swingTimer = 1.0f;
                    }
                    return;
                }
                if (action == GLFW_PRESS && (app.menu.screen == BetaMenuSystem.Screen.INVENTORY || app.menu.screen == BetaMenuSystem.Screen.CRAFTING_TABLE) && !app.menu.jei.searchFocused && app.menu.handleCraftingTweaksKey(key, app.selectedSlot)) return;
                // INVENTORY_KEY: E opens the backpack in-game and closes any open container screen.
                if (key == GameOptions.Key.INVENTORY.code && action == GLFW_PRESS && !MarshintineSettingsScreen.open && !MarshintineVideoOptions.open && !MarshintineLoadingScreen.active) {
                    BetaMenuSystem.Screen sc = app.menu.screen;
                    if (sc == BetaMenuSystem.Screen.IN_GAME) {
                        if (app.spectator) return;   // v0.1.70: no inventory or catalog while spectating
                        if (app.creative && app.sleepingTimer == 0f) { app.openCatalog(); return; }   // v0.1.6 creative catalog
                        if (app.sleepingTimer == 0f) {
                            RecipeUnlockJournal.journalOpen = false; BetterStatsTracker.statsOpen = false;
                            app.menu.jei.searchFocused = false;
                            app.menu.screen = BetaMenuSystem.Screen.INVENTORY; app.cursorLocked = false;
                            glfwSetInputMode(win, GLFW_CURSOR, GLFW_CURSOR_NORMAL); app.firstMouse = true;
                        }
                        return;
                    }
                    boolean typingSearch = ((sc == BetaMenuSystem.Screen.INVENTORY || sc == BetaMenuSystem.Screen.CRAFTING_TABLE) && app.menu.jei.searchFocused) || (sc == BetaMenuSystem.Screen.ANVIL_UI && app.menu.anvilNaming);   /* v0.1.162 typing a name */
                    if (!typingSearch && (sc == BetaMenuSystem.Screen.INVENTORY || sc == BetaMenuSystem.Screen.CRAFTING_TABLE || sc == BetaMenuSystem.Screen.CHEST_UI || sc == BetaMenuSystem.Screen.KILN_UI || sc == BetaMenuSystem.Screen.ENCHANT_UI || sc == BetaMenuSystem.Screen.TINKER_UI || sc == BetaMenuSystem.Screen.ANVIL_UI || sc == BetaMenuSystem.Screen.LOOM_UI || sc == BetaMenuSystem.Screen.SMITH_UI || sc == BetaMenuSystem.Screen.MASON_UI)) {
                        app.menu.returnAllGridItems(); app.menu.screen = BetaMenuSystem.Screen.IN_GAME; app.cursorLocked = true;
                        glfwSetInputMode(win, GLFW_CURSOR, GLFW_CURSOR_DISABLED); app.firstMouse = true;
                        return;
                    }
                }
                if (key == GLFW_KEY_ESCAPE && action == GLFW_PRESS) {
                    if (MarshintineSettingsScreen.open) { MarshintineSettingsScreen.back(); return; } if (MarshintineVideoOptions.open) { MarshintineVideoOptions.open = false; return; }
                    if (RecipeUnlockJournal.journalOpen) { RecipeUnlockJournal.journalOpen = false; return; }
                    if (MarshintineCompendium.open) { MarshintineCompendium.open = false; return; }   // v0.1.20
                    if (app.menu.screen == BetaMenuSystem.Screen.MULTIPLAYER) { MarshintineMultiplayer.close(); app.menu.screen = BetaMenuSystem.Screen.TITLE; return; }
                    if (app.menu.screen == BetaMenuSystem.Screen.MODS) { app.menu.screen = BetaMenuSystem.Screen.TITLE; return; }
                    if (BetterStatsTracker.statsOpen) { BetterStatsTracker.statsOpen = false; app.cursorLocked = true; glfwSetInputMode(win, GLFW_CURSOR, GLFW_CURSOR_DISABLED); app.firstMouse = true; return; }
                    if (app.menu.screen == BetaMenuSystem.Screen.IN_GAME) { app.worldLifecycle.saveActiveRealm(); app.menu.screen = BetaMenuSystem.Screen.PAUSED; app.cursorLocked = false; glfwSetInputMode(win, GLFW_CURSOR, GLFW_CURSOR_NORMAL); }
                    else if (app.menu.screen == BetaMenuSystem.Screen.PAUSED || app.menu.screen == BetaMenuSystem.Screen.INVENTORY || app.menu.screen == BetaMenuSystem.Screen.CRAFTING_TABLE || app.menu.screen == BetaMenuSystem.Screen.CHEST_UI || app.menu.screen == BetaMenuSystem.Screen.KILN_UI || app.menu.screen == BetaMenuSystem.Screen.ENCHANT_UI || app.menu.screen == BetaMenuSystem.Screen.TINKER_UI || app.menu.screen == BetaMenuSystem.Screen.ANVIL_UI || app.menu.screen == BetaMenuSystem.Screen.WAYSTONE_UI || app.menu.screen == BetaMenuSystem.Screen.LOOM_UI || app.menu.screen == BetaMenuSystem.Screen.SMITH_UI || app.menu.screen == BetaMenuSystem.Screen.MASON_UI) {
                        app.menu.returnAllGridItems(); app.menu.screen = BetaMenuSystem.Screen.IN_GAME; app.cursorLocked = true; glfwSetInputMode(win, GLFW_CURSOR, GLFW_CURSOR_DISABLED); app.firstMouse = true;
                    }
                } else if (key == GLFW_KEY_R && action == GLFW_PRESS && app.menu.screen == BetaMenuSystem.Screen.IN_GAME && app.creative) {   // v0.1.27: creative only (was a free teleport in survival)
                     app.px = app.spawnX; app.py = app.spawnY; app.pz = app.spawnZ; app.vy = 0; }
                else if (action == GLFW_PRESS && !MarshintineSettingsScreen.open && GameOptions.hotbarSlotFor(key) >= 0 && !(app.menu.showF3 && GameOptions.fieldNotesPage == 3 && glfwGetKey(win, GameOptions.Key.DEBUG.code) == GLFW_PRESS)) app.selectedSlot = GameOptions.hotbarSlotFor(key);   /* v0.1.197 not while F3 picks a wheel slice */
            };
            MarshintineControls.keyInner = keyInner::invoke;   // v0.1.27: mouse buttons bound to key actions come in here too
            glfwSetKeyCallback(window, keyInner::invoke);
            glfwSetCharCallback(window, (win, codepoint) -> { if (app.social.open) { app.social.typeChar(codepoint); return; } if (app.chat.chatOpen) app.chat.typeChar(codepoint); else if (app.menu.screen == BetaMenuSystem.Screen.BOOK_UI) app.menu.book.typeChar(codepoint); else if (app.menu.screen == BetaMenuSystem.Screen.SIGN_UI) app.signs.typeChar(codepoint); else if (app.menu.screen == BetaMenuSystem.Screen.CORE_UI && app.menu.coreEditor != null) app.menu.coreEditor.typeChar(codepoint); else app.menu.handleCharInput(codepoint); });
            glfwSetScrollCallback(window, (win, xoff, yoff) -> { if (app.menu.screen == BetaMenuSystem.Screen.CORE_UI && app.menu.coreEditor != null) { app.menu.coreEditor.scroll(yoff); return; } if (app.menu.screen == BetaMenuSystem.Screen.SKIN_WARDROBE) { app.menu.workshop.scroll(yoff); return; }   /* v0.1.198 */   /* v0.1.197 */ if (app.menu.screen != BetaMenuSystem.Screen.IN_GAME) { double[] cx = new double[1], cy = new double[1]; int[] ww = new int[1], wh = new int[1]; glfwGetCursorPos(win, cx, cy); glfwGetWindowSize(win, ww, wh); MarshintineHiDpi.inUi(cx, cy, ww, wh); app.menu.handleScroll(cx[0], cy[0], ww[0], wh[0], yoff); return; } if (app.menu.invIds[app.selectedSlot] == MarshintineVerticality.DEPTH_SLICE_MAP && glfwGetKey(win, GLFW_KEY_LEFT_SHIFT) == GLFW_PRESS) { app.sliceOffset = Math.max(-256, Math.min(256, app.sliceOffset + (yoff > 0 ? 4 : -4))); return; } int steps = MarshintineControls.scrollSteps(yoff); if (steps != 0 && app.spectator) { app.spectatorSpeed = MarshintineSpectator.stepSpeed(app.spectatorSpeed, steps); app.spectatorToast = 1.6f; return; }   /* v0.1.70: the wheel sets the fly speed */ if (steps != 0) app.selectedSlot = Math.floorMod(app.selectedSlot - steps, 9); });   // v0.1.27 touchpad-friendly
            glfwSetCursorPosCallback(window, (win, xpos, ypos) -> {
                app.menu.mouseX = MarshintineHiDpi.ux(xpos); app.menu.mouseY = MarshintineHiDpi.ux(ypos);
                if (!app.cursorLocked && MarshintineSettingsScreen.open) { app.firstMouse = true; if (glfwGetMouseButton(win, GLFW_MOUSE_BUTTON_LEFT) == GLFW_PRESS) { int[] ww = new int[1], wh = new int[1]; glfwGetWindowSize(win, ww, wh); MarshintineSettingsScreen.handleDrag(MarshintineHiDpi.ux(xpos), MarshintineHiDpi.ux(ypos), MarshintineHiDpi.uw(ww[0]), MarshintineHiDpi.uw(wh[0])); } else MarshintineSettingsScreen.releaseDrag(); return; }
                if (!app.cursorLocked) { app.firstMouse = true; boolean lDown = glfwGetMouseButton(win, GLFW_MOUSE_BUTTON_LEFT) == GLFW_PRESS, rDown = glfwGetMouseButton(win, GLFW_MOUSE_BUTTON_RIGHT) == GLFW_PRESS; if (lDown || rDown) {
                         int[] ww = new int[1], wh = new int[1]; glfwGetWindowSize(win, ww, wh); app.menu.shiftDown = (glfwGetKey(win, GLFW_KEY_LEFT_SHIFT) == GLFW_PRESS || glfwGetKey(win, GLFW_KEY_RIGHT_SHIFT) == GLFW_PRESS); app.menu.handleDrag(MarshintineHiDpi.ux(xpos), MarshintineHiDpi.ux(ypos), MarshintineHiDpi.uw(ww[0]), MarshintineHiDpi.uw(wh[0]), rDown); } else app.menu.resetDrag(); return; }
                if (app.firstMouse) { app.lastMouseX = xpos; app.lastMouseY = ypos; app.firstMouse = false; return; }
                double dx = Math.max(-45.0, Math.min(45.0, xpos - app.lastMouseX));
                double dy = Math.max(-45.0, Math.min(45.0, ypos - app.lastMouseY));
                float turn = GameOptions.mouseDegreesPerPixel();
                app.yaw = (app.yaw + (float) (dx * turn)) % 360f;
                app.pitch = Math.max(-89f, Math.min(89f, app.pitch + (float) (dy * turn * (GameOptions.invertMouseY ? -1 : 1))));
                app.lastMouseX = xpos; app.lastMouseY = ypos;
            });
            org.lwjgl.glfw.GLFWMouseButtonCallbackI mouseInner = (win, button, action, mods) -> {
                // PAUSED_MENU_ROUTER & Settings click handler
                if (button == GLFW_MOUSE_BUTTON_LEFT && action == GLFW_RELEASE) MarshintineSettingsScreen.releaseDrag();
                if (button == GLFW_MOUSE_BUTTON_LEFT && action == GLFW_PRESS) {
                    int[] wwR = new int[1], whR = new int[1]; glfwGetWindowSize(window, wwR, whR);
                    double[] mxR = new double[1], myR = new double[1]; glfwGetCursorPos(window, mxR, myR); MarshintineHiDpi.inUi(mxR, myR, wwR, whR);
                    if (app.social.open) { app.social.click(mxR[0], myR[0], wwR[0], whR[0]); return; }   // v0.1.8
                    if (MarshintineSettingsScreen.open) {
                        if (MarshintineSettingsScreen.handleClick(mxR[0], myR[0], wwR[0], whR[0], window)) return;
                    }
                    if (app.menu.screen == BetaMenuSystem.Screen.PAUSED) {
                        int cxP = wwR[0] / 2, cyP = whR[0] / 2;
                        if (mxR[0] >= cxP - 160 && mxR[0] <= cxP + 160) {
                            if (myR[0] >= cyP - 64 && myR[0] <= cyP - 30) {
                                app.menu.screen = BetaMenuSystem.Screen.IN_GAME; app.cursorLocked = true; app.firstMouse = true;
                                glfwSetInputMode(window, GLFW_CURSOR, GLFW_CURSOR_DISABLED); return;
                            }
                            if (myR[0] >= cyP - 22 && myR[0] <= cyP + 12) {
                                MarshintineSettingsScreen.openMain(); return;
                            }
                            if (myR[0] >= cyP + 104 && myR[0] <= cyP + 138) { app.social.openChat(); return; }   // IRC chat from the pause menu
                            if (myR[0] >= cyP + 146 && myR[0] <= cyP + 180) { if (MarshintineGameRules.currentDir != null) app.menu.openGameRules(false); return; }   /* v0.1.168 */
                            if (myR[0] > cyP + 12 && myR[0] < cyP + 20 || myR[0] > cyP + 54 && myR[0] < cyP + 62 || myR[0] > cyP + 96 && myR[0] < cyP + 104 || myR[0] > cyP - 30 && myR[0] < cyP - 22) return;   // v0.1.17: gaps between buttons do nothing
                            if (myR[0] >= cyP + 62 && myR[0] <= cyP + 96) {
                                app.worldLifecycle.saveForQuitToTitle(); app.menu.screen = BetaMenuSystem.Screen.TITLE; app.cursorLocked = false;
                                glfwSetInputMode(window, GLFW_CURSOR, GLFW_CURSOR_NORMAL); return;
                            }
                        }
                    }
                }
                BetaMenuSystem.Screen prevScr = app.menu.screen;
                if (MarshintineVideoOptions.open) { if (button == GLFW_MOUSE_BUTTON_LEFT && action == GLFW_PRESS) { double[] cx = new double[1], cy = new double[1]; int[] ww = new int[1], wh = new int[1]; glfwGetCursorPos(win, cx, cy); glfwGetWindowSize(win, ww, wh); MarshintineHiDpi.inUi(cx, cy, ww, wh); MarshintineVideoOptions.handleClick(cx[0], cy[0], ww[0], wh[0], () -> { for (var ch : app.chunkWorld.chunks.values()) ch.dirty = true; }); } return; } if (app.menu.screen != BetaMenuSystem.Screen.IN_GAME) {
                    if ((button == GLFW_MOUSE_BUTTON_LEFT || button == GLFW_MOUSE_BUTTON_RIGHT) && action == GLFW_RELEASE) app.menu.resetDrag();   /* v0.1.153 a drag ends when the button comes up */
                    if ((button == GLFW_MOUSE_BUTTON_LEFT || button == GLFW_MOUSE_BUTTON_RIGHT) && action == GLFW_PRESS) {
                        double[] cx = new double[1], cy = new double[1]; int[] ww = new int[1], wh = new int[1];
                        glfwGetCursorPos(win, cx, cy); glfwGetWindowSize(win, ww, wh); MarshintineHiDpi.inUi(cx, cy, ww, wh);
                        app.menu.shiftDown = (glfwGetKey(win, GLFW_KEY_LEFT_SHIFT) == GLFW_PRESS || glfwGetKey(win, GLFW_KEY_RIGHT_SHIFT) == GLFW_PRESS); app.menu.handleClick(cx[0], cy[0], ww[0], wh[0], button == GLFW_MOUSE_BUTTON_RIGHT, new BetaMenuSystem.RealmLauncher() {
                            @Override public void launchRealm(BetaMenuSystem.RealmEntry realm) { app.worldLifecycle.launchRealm(realm, win); }
                            @Override public void joinMultiplayer(String ip, String realmName, long seed) { app.worldLifecycle.joinMultiplayer(ip, realmName, seed, win); }
                            @Override public void openToLan() { try { if (app.net != null) { app.net.startHosting(25575); app.chat.addMessage(app.net.isHosting() ? "LAN HOSTING ACTIVE ON PORT " + app.net.getActivePort() : "COULD NOT OPEN A LAN PORT (25575/25576 IN USE)"); } } catch (Exception e) { app.chat.addMessage("COULD NOT OPEN TO LAN: " + e.getMessage()); } }
                            @Override public void quitGame() { app.net.stop(); glfwSetWindowShouldClose(win, true); }
                        }); if (app.menu.screen == BetaMenuSystem.Screen.BOOK_UI && app.menu.book.closeRequested) app.closeBook(); if (app.menu.screen == BetaMenuSystem.Screen.SIGN_UI && app.signs.closeRequested) app.closeSignEditor(); if (app.menu.screen == BetaMenuSystem.Screen.CORE_UI && app.menu.coreEditor != null && app.menu.coreEditor.closeRequested) app.closeCoreEditor(); if (app.menu.coreRunRequested) { app.menu.coreRunRequested = false; app.runCoreNow(); }
                        if (prevScr == BetaMenuSystem.Screen.SKIN_WARDROBE && app.menu.screen == BetaMenuSystem.Screen.TITLE) { glDeleteTextures(app.skinTexId); app.skinTexId = app.loadPngTexture(app.menu.skinFile); }
                    }
                    return;
                }
                if (!app.cursorLocked && action == GLFW_PRESS) { app.cursorLocked = true; glfwSetInputMode(win, GLFW_CURSOR, GLFW_CURSOR_DISABLED); app.firstMouse = true; return; }
                if (app.spectator && app.menu.screen == BetaMenuSystem.Screen.IN_GAME) return;   // v0.1.70: a spectator hits, places and uses nothing
                if (button == GLFW_MOUSE_BUTTON_LEFT && action == GLFW_PRESS) {
                    app.swingTimer = 1.0f;
                    if (app.airshipLeftClick()) return;   // v0.1.26 airships
                    if (app.boatLeftClick()) return;   // v0.1.5: hitting a currach
                    if (app.machines.leftClick()) return;   // v0.1.7: hitting a minecart
                    MobEntity aimed = app.aimedMob(3.5); int heldHit = MarshintineToolWear.heldOrHand(app.selectedSlot);   // v0.1.91: a broken blade hits like a fist
                    if (InfernalChampionSystem.playerHit(app, heldHit, 3.5)) return;   /* v0.1.211 champions can be fought */
                    if (aimed != null) {
                        // Shears (or a bare hand) shear an unsheared Baa as before; anything else is an attack (v0.1.4)
                        if (aimed.kind == MarshintinePassiveMobs.BAA && !aimed.sheared && !aimed.baby && (heldHit == SHEARS || heldHit == 0)) { MobEntity m = aimed;  m.sheared = true; int wCnt = (app.menu.invIds[app.selectedSlot] == SHEARS ? 2 : 1) + ("SHARPNESS".equals(ToolAttributeSystem.slotEnchantName.get(app.selectedSlot)) ? 1 + (ToolAttributeSystem.slotEnchantLevel.getOrDefault(app.selectedSlot, 1) / 2) : 0) + app.gear.extraWool(); for (int wc = 0; wc < wCnt; wc++) app.drops.add(new ItemDrop(WOOL, m.x, m.y + 0.8, m.z)); BetterStatsTracker.sheepSheared++; SoundEngine.playBlock(WOOL, true); m.vy = 4.2; return; }
                        app.attackMob(aimed, heldHit); return;
                    }
                }
                            if (button == GLFW_MOUSE_BUTTON_MIDDLE && action == GLFW_PRESS && app.menu.screen == BetaMenuSystem.Screen.IN_GAME && app.targetBlock != null) {
                    int pickFlat = app.chunkWorld.getFlatIfLoaded(app.targetBlock[0], app.targetBlock[1], app.targetBlock[2]);   /* v0.1.170 a flattened block picks itself */
                    if (pickFlat != 0) {
                        for (int s = 0; s < 9; s++) if (app.menu.invIds[s] == pickFlat && app.menu.invCounts[s] > 0) { app.selectedSlot = s; SoundEngine.playPop(); return; }
                        for (int s = 9; s < 36; s++) if (app.menu.invIds[s] == pickFlat && app.menu.invCounts[s] > 0) {
                            int tmpId = app.menu.invIds[app.selectedSlot], tmpCnt = app.menu.invCounts[app.selectedSlot], tmpTag = app.menu.invTags[app.selectedSlot];
                            app.menu.invIds[app.selectedSlot] = pickFlat; app.menu.invCounts[app.selectedSlot] = app.menu.invCounts[s]; app.menu.invTags[app.selectedSlot] = app.menu.invTags[s];
                            app.menu.invIds[s] = tmpId; app.menu.invCounts[s] = tmpCnt; app.menu.invTags[s] = tmpTag;
                            SoundEngine.playPop(); return;
                        }
                        if (app.creative) { app.menu.invIds[app.selectedSlot] = pickFlat; app.menu.invCounts[app.selectedSlot] = 64; app.menu.invTags[app.selectedSlot] = 0; SoundEngine.playPop(); }
                        return;
                    }
                    byte pb = app.chunkWorld.getBlock(app.targetBlock[0], app.targetBlock[1], app.targetBlock[2]);
                    if (pb == BED_HEAD) pb = BED;
                    if (pb == DOOR_OPEN) pb = DOOR_CLOSED;
                    if (pb == FENCE_GATE_OPEN) pb = FENCE_GATE;
                    if (pb != 0 && pb != 6 && pb != 14) {
                        for (int s = 0; s < 9; s++) if (app.menu.invIds[s] == pb && app.menu.invCounts[s] > 0) { app.selectedSlot = s; SoundEngine.playPop(); return; }
                        for (int s = 9; s < 36; s++) if (app.menu.invIds[s] == pb && app.menu.invCounts[s] > 0) {
                            int tmpId = app.menu.invIds[app.selectedSlot]; int tmpCnt = app.menu.invCounts[app.selectedSlot];
                            app.menu.invIds[app.selectedSlot] = app.menu.invIds[s]; app.menu.invCounts[app.selectedSlot] = app.menu.invCounts[s];
                            app.menu.invIds[s] = tmpId; app.menu.invCounts[s] = tmpCnt;
                            SoundEngine.playPop(); return;
                        }
                    }
                }
                if (button == GLFW_MOUSE_BUTTON_RIGHT && action == GLFW_PRESS) {
                    int heldItem = MarshintineToolWear.heldOrHand(app.selectedSlot);   // v0.1.91: a broken tool does nothing special
                    // COMPANIONS: sneak + right-click tames (Golden Roast 47 / Loch Trout 46) or cycles FOLLOW / STAY / FETCH
                    if (glfwGetKey(win, GLFW_KEY_LEFT_SHIFT) == GLFW_PRESS) {
                        String petMsg = MarshintineCompanionEngine.tryTameOrCommandCompanion(app.px, app.py, app.pz, app.menu, app.selectedSlot);
                        if (petMsg != null) { SoundEngine.playPop(); app.chat.addMessage(petMsg); app.swingTimer = 1.0f; return; }
                    }
                    if (MarshintineBreeding.rightClick(app)) return;   /* v0.1.203 feed an animal its food: grow the young, ready the grown to breed */
                    if (MarshintineFauna.rightClick(app)) return;   /* v0.1.203 win a wildcat over with fish; sit or stand */
                    if (MarshintineLeads.rightClick(app, glfwGetKey(win, GLFW_KEY_LEFT_SHIFT) == GLFW_PRESS)) return;   /* v0.1.201 leads, knots and garrons */
                    if (MarshintineWayfinderCompass.rightClick(app, glfwGetKey(win, GLFW_KEY_LEFT_SHIFT) == GLFW_PRESS)) return;
                    if (MarshintineGoats.rightClick(app)) return;   /* v0.1.210 blow a horn, drink from a horn */   /* v0.1.205 turn the needle; sneak to set your mark */
                    if (MarshintineRopes.rightClick(app, glfwGetKey(win, GLFW_KEY_LEFT_SHIFT) == GLFW_PRESS)) return;   /* v0.1.204 spans: rope and chain fences, string lights */
                    if (app.wolfRightClick()) return;   // v0.1.5: tame, sit, feed or dye a wolf's collar
                    if (app.airshipRightClick()) return;   // v0.1.26 airships: helm, hold, launch
                    if (app.boatRightClick()) return;   // v0.1.5: place, board or leave a currach
                    if (app.verticalityRightClick(glfwGetKey(win, GLFW_KEY_LEFT_SHIFT) == GLFW_PRESS)) return;   // v0.1.18 rope, grapple, waystone lifts
                    if (app.machines.rightClick(win)) return;
                    if (MarshintineBaa.rightClick(app)) return;   // [[Baa Added Ideas]]: stew pots and lifts
                    if (MarshintineLamps.rightClick(app)) return;   /* v0.1.151 candles and burnt-out torches */
                    if (app.veil.rightClick()) return;   // v0.1.9: portals, cauldrons, potions, splash vials, master runestones   // v0.1.7: minecarts, rockets, name tags, charges, sensors, machines
                    if (app.riftRecall()) return;   // v0.1.80 back to the Rift Anchor
                    if (app.shrineRightClick()) return;   // v0.1.75 an offering at a shrine
                    if (app.lopanRightClick()) return;   // v0.1.73 Purified Water from a Fountain of Elders
                    if (app.farmRightClick()) return;   // v0.1.71 the farm (before eating, so neeps and tatties plant)
                    if (app.larderRightClick()) return;   /* v0.1.185 the cooking pot, plates, setting food down (before eating) */
                    if (MarshintineBees.rightClick(app)) return;   /* v0.1.150 honey bottles, bee jars, breeding, harvesting hives */
                    if (MarshintineWaystations.rightClick(app)) { app.swingTimer = 1.0f; return; }   /* v0.1.146 waystations and warp scrolls (before books, so a scroll in hand binds) */
                    if (app.phaseCRightClick(win)) return;   // v0.1.5: throw eggs, read books, pin the map, eat or place cake
                    // v0.1.5: food fills the hunger bar (values from data/marshintine_items.rbis); berries still plant on a block
                    if (app.useCanister()) return;   /* v0.1.112 heart canisters */
                    if (app.targetBlock != null && MarshintineSmokeworks.isWorkshop(app.chunkWorld.getFlatIfLoaded(app.targetBlock[0], app.targetBlock[1], app.targetBlock[2]))
                            && app.logicRightClick(0, app.targetBlock[0], app.targetBlock[1], app.targetBlock[2])) return;   /* v0.1.177 raw meat goes into the smokehouse, not your mouth */
                    if (MarshintineFood.isFood(heldItem) && !(heldItem == 102 && app.targetBlock != null) && app.eatHeld()) return;
                    // SUBSYSTEMS: fishing and animal husbandry (no target block needed)
                    if (MarshintineUndercityPower.rightClick(app)) { app.swingTimer = 1.0f; return; }
                    if (MarshintineInk.rightClick(app)) return;   /* v0.1.161 glow ink, wax and every dye on signs */
                    if (MarshintineWriting.rightClick(app)) { app.swingTimer = 1.0f; return; }   /* v0.1.143 dyed signs and the Writer's Table */
                    if (MarshintineLibrary.rightClick(app, glfwGetKey(win, GLFW_KEY_LEFT_SHIFT) == GLFW_PRESS)) { app.swingTimer = 1.0f; return; }   /* v0.1.142 chiseled bookshelves and lecterns */   /* v0.1.137 breakers, the Starcradle and the ticket gates */
                    if (MarshintineSubsystemOrchestrator.handleRightClickAny(app)) { app.swingTimer = 1.0f; return; }
            if (MarshintineMasonryPlay.rightClick(app, glfwGetKey(win, GLFW_KEY_LEFT_SHIFT) == GLFW_PRESS)) return;   /* v0.1.160 chisels, the Bit Pouch, templates, shaped blocks and the benches */
            if (app.targetBlock != null) {
                        byte hitBlock = app.chunkWorld.getBlock(app.targetBlock[0], app.targetBlock[1], app.targetBlock[2]);
                        // SUBSYSTEMS: waystones, berry foraging and farming
                        if (MarshintineSubsystemOrchestrator.handleRightClickBlock(app, app.targetBlock[0], app.targetBlock[1], app.targetBlock[2], hitBlock)) { app.swingTimer = 1.0f; return; }
                        if (heldItem == LOG_TURNER && app.targetBlock != null) {
                            byte tb = app.chunkWorld.getBlock(app.targetBlock[0], app.targetBlock[1], app.targetBlock[2]);
                            if (tb == LOG) { app.chunkWorld.setBlock(app.targetBlock[0], app.targetBlock[1], app.targetBlock[2], PLANKS); SoundEngine.playBlock(LOG, false); return; }
                            if (tb == PLANKS) { app.chunkWorld.setBlock(app.targetBlock[0], app.targetBlock[1], app.targetBlock[2], LOG); SoundEngine.playBlock(LOG, false); return; }
                        }
                        if (heldItem == LOOT_BAG && app.menu.invCounts[app.selectedSlot] != 0) {
                            app.menu.invCounts[app.selectedSlot]--; if (app.menu.invCounts[app.selectedSlot] == 0) app.menu.invIds[app.selectedSlot] = 0;
                            byte[] lootPool = {ROSE_GOLD, COBALT_INGOT, AMETHYST_GEM, ROSE_CRYSTAL, BOTTLED_CLOUD, 47, ROSE_CHARM};
                            byte r1 = lootPool[app.worldRng.nextInt(lootPool.length)], r2 = lootPool[app.worldRng.nextInt(lootPool.length)];
                            app.menu.giveOrDrop(r1, 3); app.menu.giveOrDrop(r2, 2);
                            SoundEngine.playPop(); SoundEngine.playHighlandMelody(); app.swingTimer = 1.0f;
                            app.chat.addMessage("LOOT BAG OPENED: +3 " + BetaMenuSystem.blockFullName(r1) + " & +2 " + BetaMenuSystem.blockFullName(r2));
                            return;
                        }
                        if (heldItem == MarshintineWorldStart.LAVA_BUCKET && app.placeBlock != null) {   // v0.1.69: pour the lava out
                            int lx = app.placeBlock[0], ly = app.placeBlock[1], lz = app.placeBlock[2];
                            if (MarshintineWorldStart.pourLava(app.chunkWorld, lx, ly, lz)) {
                                app.net.sendBlock(lx, ly, lz, WATER); app.menu.invIds[app.selectedSlot] = BUCKET_EMPTY;
                                SoundEngine.playFizz(); app.swingTimer = 1.0f;
                            }
                            return;
                        }
                        if (heldItem == BUCKET_EMPTY) {
                            double radY = Math.toRadians(app.yaw), radP = Math.toRadians(app.pitch);
                            for (double d = 0.5; d <= 4.5; d += 0.35) {
                                int wx = (int) Math.floor(app.px + Math.sin(radY) * Math.cos(radP) * d);
                                int wy = (int) Math.floor(app.py + 1.5 - Math.sin(radP) * d);
                                int wz = (int) Math.floor(app.pz - Math.cos(radY) * Math.cos(radP) * d);
                                byte scoop = (wy > InfiniteChunkWorld.MIN_Y && wy < InfiniteChunkWorld.MAX_Y) ? app.chunkWorld.getBlock(wx, wy, wz) : AIR;
                                if (MarshintineWaterlogging.isVariant(scoop)) { // empty a waterlogged block: it turns dry
                                    int dryB = MarshintineWaterlogging.dryOf(scoop);
                                    app.chunkWorld.setBlock(wx, wy, wz, dryB); app.net.sendBlock(wx, wy, wz, dryB);
                                    app.menu.invIds[app.selectedSlot] = BUCKET_WATER;
                                    SoundEngine.playBlock(WATER, false); app.swingTimer = 1.0f; return;
                                }
                                if (scoop != WATER && scoop != AIR && !MarshintineBlockProps.letsFallingBlockThrough(scoop)) break; // the view ray hit something solid
                                if (scoop == WATER && MarshintineLava.isLava(app.chunkWorld, wx, wy, wz)) {   // v0.1.69: buckets scoop lava sources
                                    if (MarshintineWorldStart.scoopLava(app.chunkWorld, wx, wy, wz)) {
                                        app.net.sendBlock(wx, wy, wz, AIR); app.menu.invIds[app.selectedSlot] = MarshintineWorldStart.LAVA_BUCKET;
                                        SoundEngine.playFizz(); app.swingTimer = 1.0f; return;
                                    }
                                    break;   // flowing lava cannot be scooped
                                }
                                if (scoop == WATER && app.chunkWorld.getFluidLevel(wx, wy, wz) == 0) { // sources only
                                    app.chunkWorld.setBlock(wx, wy, wz, AIR); app.net.sendBlock(wx, wy, wz, AIR);
                                    app.menu.invIds[app.selectedSlot] = BUCKET_WATER;
                                    SoundEngine.playBlock(WATER, false); app.swingTimer = 1.0f; return;
                                }
                            }
                        } else if (heldItem == BUCKET_WATER && MarshintineWaterlogging.isWaterloggable(hitBlock)) {
                            // Pouring onto a slab, fence, stairs, wall or lantern waterlogs it
                            int tx = app.targetBlock[0], ty = app.targetBlock[1], tz = app.targetBlock[2];
                            int wetB = MarshintineWaterlogging.wetOf(hitBlock);
                            app.chunkWorld.setBlock(tx, ty, tz, wetB); app.net.sendBlock(tx, ty, tz, wetB);
                            app.menu.invIds[app.selectedSlot] = BUCKET_EMPTY;
                            SoundEngine.playBlock(WATER, false); app.swingTimer = 1.0f; return;
                        } else if (heldItem == BUCKET_WATER && app.placeBlock != null) {
                            // placeBlock is the open cell in front of the targeted face (targetBlock only has x,y,z)
                            int wx = app.placeBlock[0], wy = app.placeBlock[1], wz = app.placeBlock[2];
                            byte atPour = app.chunkWorld.getBlock(wx, wy, wz);
                            if (wy > InfiniteChunkWorld.MIN_Y && wy < InfiniteChunkWorld.MAX_Y && (atPour == AIR || (atPour == WATER && app.chunkWorld.getFluidLevel(wx, wy, wz) != 0))) {
                                app.chunkWorld.setWater(wx, wy, wz, 0); app.net.sendBlock(wx, wy, wz, WATER);
                                app.menu.invIds[app.selectedSlot] = BUCKET_EMPTY;
                                SoundEngine.playBlock(WATER, false); app.swingTimer = 1.0f; return;
                            }
                        }
                        if (heldItem == LOOT_BAG && app.menu.invCounts[app.selectedSlot] != 0) {
                            app.menu.invCounts[app.selectedSlot]--; if (app.menu.invCounts[app.selectedSlot] == 0) app.menu.invIds[app.selectedSlot] = 0;
                            byte[] lootPool = {ROSE_GOLD, COBALT_INGOT, AMETHYST_GEM, ROSE_CRYSTAL, BOTTLED_CLOUD, 47, ROSE_CHARM};
                            byte r1 = lootPool[app.worldRng.nextInt(lootPool.length)], r2 = lootPool[app.worldRng.nextInt(lootPool.length)];
                            app.menu.giveOrDrop(r1, 3); app.menu.giveOrDrop(r2, 2);
                            SoundEngine.playPop(); SoundEngine.playHighlandMelody(); app.swingTimer = 1.0f;
                            app.chat.addMessage("LOOT BAG OPENED: +3 " + BetaMenuSystem.blockFullName(r1) + " & +2 " + BetaMenuSystem.blockFullName(r2));
                            return;
                        }
                        if (heldItem == MarshintineWorldStart.LAVA_BUCKET && app.placeBlock != null) {   // v0.1.69: pour the lava out
                            int lx = app.placeBlock[0], ly = app.placeBlock[1], lz = app.placeBlock[2];
                            if (MarshintineWorldStart.pourLava(app.chunkWorld, lx, ly, lz)) {
                                app.net.sendBlock(lx, ly, lz, WATER); app.menu.invIds[app.selectedSlot] = BUCKET_EMPTY;
                                SoundEngine.playFizz(); app.swingTimer = 1.0f;
                            }
                            return;
                        }
                        if (heldItem == BUCKET_EMPTY) {
                            double radY = Math.toRadians(app.yaw), radP = Math.toRadians(app.pitch);
                            for (double d = 0.5; d <= 4.5; d += 0.35) {
                                int wx = (int) Math.floor(app.px + Math.sin(radY) * Math.cos(radP) * d);
                                int wy = (int) Math.floor(app.py + 1.5 - Math.sin(radP) * d);
                                int wz = (int) Math.floor(app.pz - Math.cos(radY) * Math.cos(radP) * d);
                                byte scoop = (wy > InfiniteChunkWorld.MIN_Y && wy < InfiniteChunkWorld.MAX_Y) ? app.chunkWorld.getBlock(wx, wy, wz) : AIR;
                                if (MarshintineWaterlogging.isVariant(scoop)) { // empty a waterlogged block: it turns dry
                                    int dryB = MarshintineWaterlogging.dryOf(scoop);
                                    app.chunkWorld.setBlock(wx, wy, wz, dryB); app.net.sendBlock(wx, wy, wz, dryB);
                                    app.menu.invIds[app.selectedSlot] = BUCKET_WATER;
                                    SoundEngine.playBlock(WATER, false); app.swingTimer = 1.0f; return;
                                }
                                if (scoop != WATER && scoop != AIR && !MarshintineBlockProps.letsFallingBlockThrough(scoop)) break; // the view ray hit something solid
                                if (scoop == WATER && MarshintineLava.isLava(app.chunkWorld, wx, wy, wz)) {   // v0.1.69: buckets scoop lava sources
                                    if (MarshintineWorldStart.scoopLava(app.chunkWorld, wx, wy, wz)) {
                                        app.net.sendBlock(wx, wy, wz, AIR); app.menu.invIds[app.selectedSlot] = MarshintineWorldStart.LAVA_BUCKET;
                                        SoundEngine.playFizz(); app.swingTimer = 1.0f; return;
                                    }
                                    break;   // flowing lava cannot be scooped
                                }
                                if (scoop == WATER && app.chunkWorld.getFluidLevel(wx, wy, wz) == 0) { // sources only
                                    app.chunkWorld.setBlock(wx, wy, wz, AIR); app.net.sendBlock(wx, wy, wz, AIR);
                                    app.menu.invIds[app.selectedSlot] = BUCKET_WATER;
                                    SoundEngine.playBlock(WATER, false); app.swingTimer = 1.0f; return;
                                }
                            }
                        } else if (heldItem == BUCKET_WATER && MarshintineWaterlogging.isWaterloggable(hitBlock)) {
                            // Pouring onto a slab, fence, stairs, wall or lantern waterlogs it
                            int tx = app.targetBlock[0], ty = app.targetBlock[1], tz = app.targetBlock[2];
                            int wetB = MarshintineWaterlogging.wetOf(hitBlock);
                            app.chunkWorld.setBlock(tx, ty, tz, wetB); app.net.sendBlock(tx, ty, tz, wetB);
                            app.menu.invIds[app.selectedSlot] = BUCKET_EMPTY;
                            SoundEngine.playBlock(WATER, false); app.swingTimer = 1.0f; return;
                        } else if (heldItem == BUCKET_WATER && app.placeBlock != null) {
                            // placeBlock is the open cell in front of the targeted face (targetBlock only has x,y,z)
                            int wx = app.placeBlock[0], wy = app.placeBlock[1], wz = app.placeBlock[2];
                            byte atPour = app.chunkWorld.getBlock(wx, wy, wz);
                            if (wy > InfiniteChunkWorld.MIN_Y && wy < InfiniteChunkWorld.MAX_Y && (atPour == AIR || (atPour == WATER && app.chunkWorld.getFluidLevel(wx, wy, wz) != 0))) {
                                app.chunkWorld.setWater(wx, wy, wz, 0); app.net.sendBlock(wx, wy, wz, WATER);
                                app.menu.invIds[app.selectedSlot] = BUCKET_EMPTY;
                                SoundEngine.playBlock(WATER, false); app.swingTimer = 1.0f; return;
                            }
                        }
                        if (heldItem == LONGBOW) {
                            int aSlot = -1;
                            for (int ai = 0; ai != 36; ai++) if (app.menu.invIds[ai] == ARROW && app.menu.invCounts[ai] != 0) { aSlot = ai; break; }
                            if (aSlot != -1) {
                                app.menu.invCounts[aSlot]--; if (app.menu.invCounts[aSlot] == 0) app.menu.invIds[aSlot] = 0;
                                double radY = Math.toRadians(app.yaw), radP = Math.toRadians(app.pitch);
                                int ss = app.heldEnch(MarshintineEnchants.STARSHOT); double sp = 28.0 * MarshintineSkyRelics.starshotSpeed(ss);   /* v0.1.107 Starshot */
                                app.arrows.add(new double[]{app.px, app.py + 1.5, app.pz, Math.sin(radY) * Math.cos(radP) * sp, -Math.sin(radP) * sp, -Math.cos(radY) * Math.cos(radP) * sp, 0.0, app.heldEnch(MarshintineEnchants.POWER), ss, app.heldEnch(MarshintineEnchants.SKYFORGED)});   // v0.1.92: [7] Power
                                MarshintineToolWear.use(app.selectedSlot, 1);   // the bow wears a little
                                SoundEngine.playPop(); app.swingTimer = 1.0f;
                            } else app.chat.addMessage("OUT OF ROSE ARROWS!");
                            return;
                        }
                        if (heldItem == PICKARANG && !app.pickarangActive) {
                            double radY = Math.toRadians(app.yaw), radP = Math.toRadians(app.pitch);
                            app.prX = app.px; app.prY = app.py + 1.45; app.prZ = app.pz;
                            app.prVx = Math.sin(radY) * Math.cos(radP) * 18.0;
                            app.prVy = -Math.sin(radP) * 18.0;
                            app.prVz = -Math.cos(radY) * Math.cos(radP) * 18.0;
                            app.pickarangActive = true; app.pickarangTime = 0f; app.swingTimer = 1.0f;
                            SoundEngine.playBlock(PLANKS, false); return;
                        }
                        if (heldItem == BOTTLED_CLOUD) {
                            double radY = Math.toRadians(app.yaw), radP = Math.toRadians(app.pitch);
                            int cx = (int) Math.floor(app.px + Math.sin(radY) * Math.cos(radP) * 3.2);
                            int cy = (int) Math.floor(app.py + 1.5 - Math.sin(radP) * 3.2);
                            int cz = (int) Math.floor(app.pz - Math.cos(radY) * Math.cos(radP) * 3.2);
                            if (cy > InfiniteChunkWorld.MIN_Y && cy < InfiniteChunkWorld.MAX_Y - 1 && app.chunkWorld.getBlock(cx, cy, cz) == AIR && !app.collidesBoxAt(cx, cy, cz)) {
                                app.chunkWorld.setBlock(cx, cy, cz, SKY_CLOUD); app.net.sendBlock(cx, cy, cz, SKY_CLOUD);
                                SoundEngine.playBlock(WOOL, false); app.swingTimer = 1.0f; BetterStatsTracker.blocksPlaced++;
                                app.menu.invCounts[app.selectedSlot]--; if (app.menu.invCounts[app.selectedSlot] == 0) app.menu.invIds[app.selectedSlot] = 0;
                            }
                            return;
                        }
                        if (hitBlock == STOOL) {
                            app.px = app.targetBlock[0] + 0.5; app.py = app.targetBlock[1] + 0.52; app.pz = app.targetBlock[2] + 0.5;
                            app.vx = 0; app.vy = 0; app.vz = 0; app.onGround = true;
                            app.chat.addMessage("RESTING ON TIMBER STOOL"); return;
                        }
                        if (hitBlock == JUKEBOX) {   // v0.1.12 music discs
                            MarshintineJukebox.use(app, app.targetBlock[0], app.targetBlock[1], app.targetBlock[2]);
                            app.swingTimer = 1.0f; return;
                        }
                        if (hitBlock == TINY_POTATO) {
                            SoundEngine.playPop(); app.swingTimer = 1.0f;
                            app.chat.addMessage("TINY POTATO LOVES YOU <3");
                            return;
                        }
                        if (hitBlock == ROSE_FLOWER && heldItem == SHEARS) { ToolAttributeSystem.damageTool(app.selectedSlot, SHEARS);
                            app.drops.add(new ItemDrop(ROSE_FLOWER, app.targetBlock[0] + 0.5, app.targetBlock[1] + 0.3, app.targetBlock[2] + 0.5));
                            SoundEngine.playBlock(GRASS, false); app.swingTimer = 1.0f; return;
                        }
                        if (app.decorRightClick(win, hitBlock & 0xFF)) return;   // v0.1.13 frames, racks, armor stands, barrels and crates
                        if (hitBlock == CAMPFIRE) { app.campfireRightClick(app.targetBlock[0], app.targetBlock[1], app.targetBlock[2]); return; }   // v0.1.5 slow cooking
                        if (MarshintineSigns.isSign(hitBlock) && MarshintineInk.waxed(MarshintineSigns.key(app.targetBlock[0], app.targetBlock[1], app.targetBlock[2])) && !(heldItem == SIGNPOST && glfwGetKey(win, GLFW_KEY_LEFT_SHIFT) == GLFW_PRESS)) { app.chat.addMessage("THIS SIGN IS SEALED WITH WAX"); return; }   /* v0.1.161 */
                        if (MarshintineSigns.isSign(hitBlock) && !(heldItem == SIGNPOST && glfwGetKey(win, GLFW_KEY_LEFT_SHIFT) == GLFW_PRESS)) {   // v0.1.5: edit the sign's text
                            int sf = MarshintineSigns.isWallSign(hitBlock) ? (hitBlock & 0xFF) - 221 : 4;
                            app.openSignEditor(app.targetBlock[0], app.targetBlock[1], app.targetBlock[2], sf); return;
                        }
                        if (hitBlock == FENCE_GATE || hitBlock == FENCE_GATE_OPEN) {
                            app.chunkWorld.setBlock(app.targetBlock[0], app.targetBlock[1], app.targetBlock[2], hitBlock == FENCE_GATE ? FENCE_GATE_OPEN : FENCE_GATE);
                            SoundEngine.playBlock(PLANKS, false); app.swingTimer = 1.0f; return;
                        }
                        if (hitBlock == DOOR_CLOSED || hitBlock == DOOR_OPEN) {
                            byte next = (hitBlock == DOOR_CLOSED) ? DOOR_OPEN : DOOR_CLOSED;
                            app.chunkWorld.setBlock(app.targetBlock[0], app.targetBlock[1], app.targetBlock[2], next);
                            if (app.chunkWorld.getBlock(app.targetBlock[0], app.targetBlock[1] + 1, app.targetBlock[2]) == hitBlock) app.chunkWorld.setBlock(app.targetBlock[0], app.targetBlock[1] + 1, app.targetBlock[2], next);
                            if (app.chunkWorld.getBlock(app.targetBlock[0], app.targetBlock[1] - 1, app.targetBlock[2]) == hitBlock) app.chunkWorld.setBlock(app.targetBlock[0], app.targetBlock[1] - 1, app.targetBlock[2], next);
                            SoundEngine.playBlock(PLANKS, false); return;
                        }
                        if (app.logicRightClick(hitBlock & 0xFF, app.targetBlock[0], app.targetBlock[1], app.targetBlock[2])) return;   // v0.1.6 buttons, repeaters, trapdoors
                        if (hitBlock == LEVER_OFF || hitBlock == LEVER_ON) {
                            byte nextL = (hitBlock == LEVER_OFF) ? LEVER_ON : LEVER_OFF;
                            app.chunkWorld.setBlock(app.targetBlock[0], app.targetBlock[1], app.targetBlock[2], nextL);
                            SoundEngine.playBlock(STONE, false);
                            return;
                        }
                        if (MarshintineSkyForge.isForge(hitBlock, app.chunkWorld.getMeta(app.targetBlock[0], app.targetBlock[1], app.targetBlock[2]))) { app.menu.skyForge = true; app.menu.screen = BetaMenuSystem.Screen.ANVIL_UI; app.cursorLocked = false; glfwSetInputMode(win, GLFW_CURSOR, GLFW_CURSOR_NORMAL); app.firstMouse = true; return; }   /* v0.1.108 the Sky Forge shares the anvil's screen */
                        if (MarshintineAnvil.isAnvil(hitBlock, app.chunkWorld.getMeta(app.targetBlock[0], app.targetBlock[1], app.targetBlock[2]))) { app.menu.skyForge = false; app.menu.screen = BetaMenuSystem.Screen.ANVIL_UI; app.cursorLocked = false; glfwSetInputMode(win, GLFW_CURSOR, GLFW_CURSOR_NORMAL); app.firstMouse = true; return; }   // v0.1.92 the anvil
                        if (hitBlock == CRAFTING_TABLE) { app.menu.screen = BetaMenuSystem.Screen.CRAFTING_TABLE; app.cursorLocked = false; glfwSetInputMode(win, GLFW_CURSOR, GLFW_CURSOR_NORMAL); app.firstMouse = true; return; }
                        if (MarshintineGlassworks.useOn(app)) return;   /* v0.1.171 Beeswax or an axe on copper bars */
                        if (hitBlock == CHEST && MarshintineChests.isBand(app.menu.invIds[app.selectedSlot] & 0xFFFF) && app.menu.invCounts[app.selectedSlot] > 0) {   /* v0.1.166 a band raises a chest a tier */
                            int band = app.menu.invIds[app.selectedSlot] & 0xFFFF, n = app.creative ? 99 : app.menu.invCounts[app.selectedSlot];
                            int took = MarshintineChests.upgrade(app.chestCells, app.targetBlock[0], app.targetBlock[1], app.targetBlock[2], band, n);
                            if (took > 0) { if (!app.creative) for (int k = 0; k < took; k++) app.consumeHeld(); SoundEngine.playBlock((byte) 25, false); SoundEngine.playChime(0.9, 0.5f); app.swingTimer = 1f; }
                            else app.chat.addMessage(took < 0 ? "A DOUBLE CHEST NEEDS A BAND FOR EACH HALF" : "THIS BAND GOES ON A " + (MarshintineChests.TIER_NAMES[MarshintineChests.bandTier(band) - 1].isEmpty() ? "PLAIN OAK " : MarshintineChests.TIER_NAMES[MarshintineChests.bandTier(band) - 1]) + "CHEST");
                            return; }
                        if (hitBlock == CHEST || hitBlock == 27) { app.menu.chestOpenKey = hitBlock == CHEST ? MarshintineStorage.chestKey(app.targetBlock[0], app.targetBlock[1], app.targetBlock[2]) : null; app.menu.chestPage = 0; app.rollLootForChest(app.targetBlock[0], app.targetBlock[1], app.targetBlock[2]); app.menu.chestTitle = "STORAGE CHEST"; app.menu.activeChestKey = MarshintineStorage.chestKey(app.targetBlock[0], app.targetBlock[1], app.targetBlock[2]); app.menu.screen = BetaMenuSystem.Screen.CHEST_UI; app.cursorLocked = false; glfwSetInputMode(win, GLFW_CURSOR, GLFW_CURSOR_NORMAL); app.firstMouse = true; return; }
                        if (hitBlock == ROSE_KILN) { MarshintineKilns.open(app.menu, MarshintineStorage.chestKey(app.targetBlock[0], app.targetBlock[1], app.targetBlock[2])); app.menu.screen = BetaMenuSystem.Screen.KILN_UI;   /* v0.1.164 this kiln's own slots */ app.cursorLocked = false; glfwSetInputMode(win, GLFW_CURSOR, GLFW_CURSOR_NORMAL); app.firstMouse = true; return; } if (hitBlock == ENCHANT_TABLE) { final int[] altarAt = app.targetBlock.clone(); app.menu.onBound = () -> MarshintineParticleFx.burst("marshintine:altar_bind", altarAt[0] + 0.5, altarAt[1] + 1.2, altarAt[2] + 0.5); app.menu.enchantPower = BookshelfPowerSystem.calculatePower(app.chunkWorld, app.targetBlock[0], app.targetBlock[1], app.targetBlock[2]); app.menu.screen = BetaMenuSystem.Screen.ENCHANT_UI; app.cursorLocked = false; glfwSetInputMode(win, GLFW_CURSOR, GLFW_CURSOR_NORMAL); app.firstMouse = true; return; } if (hitBlock == TINKER_STATION) { app.menu.screen = BetaMenuSystem.Screen.TINKER_UI; app.cursorLocked = false; glfwSetInputMode(win, GLFW_CURSOR, GLFW_CURSOR_NORMAL); app.firstMouse = true; return; }
                        if ((hitBlock == BED || hitBlock == BED_HEAD) && app.bedSheetUse()) return;   /* v0.1.153 a banner laid as the bedsheet (sneak with an empty hand to take it back) */
                        if (MarshintineDecor.isSmithing(hitBlock, app.chunkWorld.getMeta(app.targetBlock[0], app.targetBlock[1], app.targetBlock[2]))) { app.menu.screen = BetaMenuSystem.Screen.SMITH_UI; app.cursorLocked = false; glfwSetInputMode(win, GLFW_CURSOR, GLFW_CURSOR_NORMAL); app.firstMouse = true; return; }   /* v0.1.154 */
                        if (MarshintineDecor.isLoom(hitBlock, app.chunkWorld.getMeta(app.targetBlock[0], app.targetBlock[1], app.targetBlock[2]))) { app.menu.screen = BetaMenuSystem.Screen.LOOM_UI; app.cursorLocked = false; glfwSetInputMode(win, GLFW_CURSOR, GLFW_CURSOR_NORMAL); app.firstMouse = true; return; }   /* v0.1.153 */
                        if (hitBlock == BED || hitBlock == BED_HEAD) {
                            if (app.veil != null && app.veil.dimension != MarshintineMistyVeil.OVERWORLD) {   /* v0.1.118: a respawn point outside the Highlands sent you to the wrong world */
                                if (!MarshintineDayCycle.canSleep(app.worldTicks)) { app.chat.addMessage("YOUR RESPAWN POINT STAYS IN THE HIGHLANDS"); return; }
                                app.chat.addMessage("YOU REST, BUT YOUR RESPAWN POINT STAYS IN THE HIGHLANDS");
                                app.vx = 0; app.vy = 0; app.vz = 0; app.sleepingTimer = 2.2f; app.bedSleepYaw = app.yaw; app.sleepStartTicks = (float) app.worldTicks; return;
                            }
                            app.spawnX = app.targetBlock[0] + 0.5; app.spawnY = app.targetBlock[1] + 0.05; app.spawnZ = app.targetBlock[2] + 0.5;
                            if (!MarshintineDayCycle.canSleep(app.worldTicks)) { app.chat.addMessage("RESPAWN POINT SET - YOU CAN ONLY SLEEP AT NIGHT"); return; }   // visual polish
                            app.chat.addMessage("RESPAWN POINT SET AT HIGHLAND BED");
                            app.px = app.spawnX; app.py = app.spawnY; app.pz = app.spawnZ;
                            app.vx = 0; app.vy = 0; app.vz = 0; app.sleepingTimer = 2.2f; app.bedSleepYaw = app.yaw; app.sleepStartTicks = (float) app.worldTicks; return;
                        }
                    }
                    // Ids 156+ are only placed when the registry says they are blocks (and must fit an unsigned byte)
                    if (heldItem == SIGNPOST && app.signPlace()) return;
                    if (app.placeLogic(heldItem)) return;   // v0.1.6 Marshdust parts, doors, trapdoors, lily pads   // v0.1.5: signpost on top, wall sign on a side, then edit
                    boolean placeable = placesAsBlock(heldItem);
                    if (app.placeBlock != null && heldItem != 0 && placeable && app.menu.invCounts[app.selectedSlot] != 0) {
                        int bx = app.placeBlock[0], by = app.placeBlock[1], bz = app.placeBlock[2];
                        if (by > InfiniteChunkWorld.MIN_Y && by < InfiniteChunkWorld.MAX_Y && !app.collidesBoxAt(bx, by, bz)) {
                            if (heldItem == BED || MarshintineBeds.isBed(heldItem)) {   /* v0.1.153 the coloured beds too */
                                int dir = Math.floorMod((int) Math.round(app.yaw / 90.0), 4);
                                int hx = bx + (dir == 1 ? 1 : (dir == 3 ? -1 : 0)), hz = bz + (dir == 2 ? 1 : (dir == 0 ? -1 : 0));
                                if (app.chunkWorld.getBlock(hx, by, hz) != AIR || app.collidesBoxAt(hx, by, hz)) return;
                                app.chunkWorld.setBlock(bx, by, bz, BED, MarshintineBlockStates.bedMeta(dir)); app.chunkWorld.setBlock(hx, by, hz, BED_HEAD, MarshintineBlockStates.bedMeta(dir)); MarshintineBeds.placed(bx, by, bz, hx, hz, heldItem, app.menu.invTags[app.selectedSlot]);   // visual polish: both halves know the bed's direction
                            } else if (heldItem == DOOR_CLOSED) {
                                if (by + 1 >= InfiniteChunkWorld.MAX_Y || app.chunkWorld.getBlock(bx, by + 1, bz) != AIR || app.collidesBoxAt(bx, by + 1, bz)) return;
                                app.chunkWorld.setBlock(bx, by, bz, DOOR_CLOSED); app.chunkWorld.setBlock(bx, by + 1, bz, DOOR_CLOSED);
                            } else {
                                // Placed into a water source, a slab / fence / stairs / wall / lantern becomes its waterlogged variant
                                int placed = heldItem;
                                // v0.1.66: Sweet Roseberries plant a Highland Berry Bush (101) on grass or dirt; they were set
                                // down as block 102, which has no block of its own and showed as stone
                                if (heldItem == 102) {
                                    int below = by > InfiniteChunkWorld.MIN_Y ? app.chunkWorld.getBlock(bx, by - 1, bz) & 0xFF : 0;
                                    if (!berryGround(below) || app.chunkWorld.getBlock(bx, by, bz) != AIR) return;
                                    placed = 101;
                                }
                                if (MarshintineWaterlogging.isWaterloggable(heldItem) && app.chunkWorld.getBlock(bx, by, bz) == WATER
                                        && app.chunkWorld.getFluidLevel(bx, by, bz) == 0) placed = MarshintineWaterlogging.wetOf(heldItem);
                                app.chunkWorld.setBlock(bx, by, bz, placed); app.net.sendBlock(bx, by, bz, placed);
                            } BetterStatsTracker.blocksPlaced++; app.fireBlockEvent("block_placed", app.chunkWorld.getBlock(bx, by, bz) & 0xFF, bx, by, bz, -1);
                            SoundEngine.currentEnv = SoundPhysicsEngine.analyze(app.chunkWorld, bx + 0.5, by + 0.5, bz + 0.5, app.px, app.py + 1.5, app.pz); SoundEngine.currentEnv = SoundPhysicsEngine.analyze(app.chunkWorld, bx + 0.5, by + 0.5, bz + 0.5, app.px, app.py + 1.5, app.pz); SoundEngine.playBlock(heldItem, false); app.swingTimer = 1.0f;
                            if (!app.creative) { app.menu.invCounts[app.selectedSlot]--; if (app.menu.invCounts[app.selectedSlot] == 0) app.menu.invIds[app.selectedSlot] = 0; }
                        }
                    }
                }
            };
            // v0.1.27: the GLFW callback turns in-game mouse buttons into actions (attack / use / pick) first
            MarshintineControls.inner = mouseInner::invoke;
            glfwSetMouseButtonCallback(window, (win, button, action, mods) -> {
                boolean play = app.menu.screen == BetaMenuSystem.Screen.IN_GAME && app.cursorLocked && !MarshintineSettingsScreen.open && !MarshintineVideoOptions.open && !app.social.open && !BetterStatsTracker.statsOpen;
                if (play) MarshintineControls.toggleHook(button, action);
                MarshintineControls.mouseEvent(play, win, button, action, mods);
            });
            MarshintineControls.applyRawMouse(window);
    }
}
