# Cozy Living

*Alpha v0.1.188, "Cozy I".* Tea, a cast-iron stove, smoke drifting from chimneys, the crackle of a fire, and soft warm glows round your lights. More cozy updates follow: a gentler living world, calmer sound, and homes worth building.

![A croft at night: smoke rising from campfires and the stove pipe](../screenshots/cozy-croft-night.png)

## The Copper Kettle

*Craft: a Stick and three Copper Coins in a square (any corner). Copper Coins come from shrines and trading.*

1. Set the kettle down on a **campfire**, **magma**, **lava**, a **lit Rose Kiln** or a **Croft Stove**.
2. Use it with a **Loch Water Bucket**. The water goes in and you get the empty bucket back.
3. Put in **one sprig**. The kettle names the tea.
4. Wait. After **20 seconds** over heat, steam thickens at the spout, the kettle **whistles**, and it holds **four cups**.
5. Pour with **Teacups**, one cup each time.

Off the heat, nothing brews. An empty hand tells you how far along it is. If you break a kettle before it has brewed, you get the sprig back; brewed tea is lost.

![A copper kettle steaming on a Croft Stove](../screenshots/cozy-kettle-on-stove.png)

## Teas

*Teacups: craft two Sea Clay, one above the other, for four. Side by side, two clay still make plates.*

| Tea | Sprig | Besides warming you |
|---|---|---|
| Heather Tea | Heather Fern | — |
| Roseberry Tea | Sweet Roseberries | fills a little longer |
| Honey Tea | Honey Bottle (you keep the bottle) | mends a heart |
| Apple Tea | Highland Apple | fills you a little more |
| Glowbell Tea | Glowbell | your eyes are sharp in the dark for a minute |

You can drink tea **whenever you like**, even when you're full, and the cup comes back. Every tea keeps you **warm for four minutes**. While you're warm, the cold of high, snowy or night-time places doesn't tire you, just as if you were standing by a campfire.

## The Croft Stove

*Craft: eight Cobalt Ingots round a Highland Campfire.*

A cast-iron stove with a brass rail, the fire showing through the bars of its door, and a pipe at the back. It:

- lights the room (light level 15, warm lantern colour)
- warms you like a campfire, and its light flickers on the walls
- breathes smoke from its pipe
- heats a **Cooking Pot** or **Copper Kettle** set on its hob

It faces you when you place it.

## Fire, smoke and glow

- **Smoke columns.** Campfires and stove pipes send up tall, soft smoke that drifts with the breeze and fades slowly (with **Ambient Particles** on).
- **Crackle.** Stand within ten blocks of a fire and you'll hear it pop and crackle, louder the closer you get. Subtitles say "Fire crackles" and "Kettle whistles".
- **Light halos.** Campfires, stoves, torches, candles and kilns wear a soft warm glow, stronger at night. They're hidden behind walls and fade out when you're right on top of them. Switch them off with **Options → Effects → Light Halos**.

## Optional picture effects

Two more switches in **Options → Effects**, both **off** by default:

- **Depth of Field** (Off / Soft / Strong): what the crosshair rests on stays sharp, and things much nearer or farther soften.
- **Colour Grade** (Off / Warm / Film): warmer light, softer highlights and a little more colour. Film adds a touch of contrast and a vignette. With it on, lamps and fires bloom a little wider.

## For modders and pack makers

- Ids: 1205 Copper Kettle, 1206 Teacup, 1207–1211 teas, 1212 Croft Stove. Tiles 456–460 (copper, cast iron, glazed cup, tea, brass).
- Kettles are saved in the realm's `data/larder.txt` as `K <key> <water 0/1> <sprig> <tea> <seconds> <cups>` lines, beside the pots.
- Options: `fx.halos`, `fx.dof` (0–2), `fx.grade` (0–2) in `options.properties`.
