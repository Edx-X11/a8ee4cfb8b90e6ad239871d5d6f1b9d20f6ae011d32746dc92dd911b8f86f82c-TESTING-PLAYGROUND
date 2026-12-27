package com.example.welcome;

import xyz.etworks.marshserver.api.MarshServerPlugin;
import xyz.etworks.marshserver.api.ServerContext;
import xyz.etworks.marshserver.api.ServerEvent;

/** A jar plugin: implement MarshServerPlugin and register everything in onEnable. */
public final class Welcome implements MarshServerPlugin {
    @Override
    public void onEnable(ServerContext ctx) {
        String greeting = ctx.config().getString("greeting", "&6Welcome to the Highlands, %player%!");
        String tip = ctx.config().getString("tip", "Tip: craft a Bothy Bed to set your spawn.");
        int minutes = ctx.config().getInt("tip_minutes", 10);

        ctx.on(ServerEvent.Type.JOIN, e -> ctx.tell(e.player.uuid(), greeting.replace("%player%", e.player.name())));
        ctx.command("spawn", "/spawn", false, (sender, args) -> "The spawn point is near 0, 0. Follow the cairns.");
        ctx.every(minutes * 60 * 20, () -> ctx.broadcast(tip));
        ctx.log("ready");
    }

    @Override
    public void onDisable() { }
}
