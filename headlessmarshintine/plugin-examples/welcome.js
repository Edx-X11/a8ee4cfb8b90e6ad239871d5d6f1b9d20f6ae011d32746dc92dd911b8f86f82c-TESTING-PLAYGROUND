// @name welcome_js
// @version 1.0.0
// @api 1
// @description Greets players, /spawn, a timed tip and a word filter (RbiJS)

const greeting = marsh.config.getString("greeting", "&6Welcome to the Highlands, %player%!");
const tip = marsh.config.getString("tip", "Tip: craft a Bothy Bed to set your spawn.");
const minutes = marsh.config.getInt("tip_minutes", 10);
const blocked = marsh.config.getString("blocked", "");

marsh.on("join", e => marsh.tell(e.player, greeting.replace("%player%", e.player)));

marsh.on("chat", e => {
  if (blocked && e.text.toLowerCase().includes(blocked)) {
    marsh.tell(e.player, "&cPlease keep it friendly.");
    e.cancel();
  }
});

marsh.command("spawn", "/spawn", false, (player, args) => "The spawn point is near 0, 0. Follow the cairns.");

marsh.every(minutes * 60 * 20, () => marsh.broadcast(tip));
