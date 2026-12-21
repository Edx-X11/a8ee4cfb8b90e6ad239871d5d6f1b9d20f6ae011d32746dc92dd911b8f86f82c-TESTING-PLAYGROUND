# Multiplayer and Networking

## Identities
Every profile is an **Ed25519** key pair; the player UUID derives from the public key. Joining a realm is a
challenge-response signed with the profile's session key. Keys are stored encrypted (DPAPI, Keychain, Secret
Service or a passphrase).

## Co-op protocol (`MarshintineCoop`, TCP 48320, protocol version 2)
Length-prefixed frames (max 4 MiB): `int length, byte type, payload`.

| Type | Name | Direction |
|---|---|---|
| 1-5 | HELLO, CHALLENGE, ANSWER, WELCOME, REJECT | handshake |
| 6, 7 | CHUNK_REQ, CHUNK | guest asks, host sends deflated sections |
| 8, 9 | BLOCK, BLOCK_REQ | host broadcasts edits; guests request them |
| 10 | POSE | positions of every player |
| 11, 13 | TIME, ENTITIES | time, weather and nearby creatures |
| 12 | CHAT | chat lines |
| 14 | STATE | a guest's saved state |
| 15, 16 | LEAVE, KICKED | |
| 17 | KV | shared records (containers, frames, racks, terrain version, world type) |
| 18, 19 | PING, PONG | round-trip time (v0.1.20) |
| 20 | ROSTER | everyone and their ping, every 2 s (v0.1.20) |
| 21 | WHISPER | private message routed by the host (v0.1.20) |

The host's world is authoritative. Inputs are bounded (frame sizes, coordinates near the player, finite numbers).
Silent links time out after 30 s. Host commands: `/list`, `/kick`, `/ban`, `/pardon`, `/tp`, `/whitelist`.

## Chat mesh (`MarshintineIrcMesh`)
Peer-to-peer, IRC-style channels over UDP, Offline by default, with rate limits and block lists. A hosted realm's
chat is bridged with `#server-<realm>`.

## LAN discovery
Hosts open to LAN broadcast `MARSHINTINE_COOP|port|realm|version` on UDP 48321 every 1.5 s; the Multiplayer screen
listens while it is open and ignores other versions.

## Dedicated server
`--server` (or the launcher's server panel) runs a headless host with no window and no avatar.

## Audit notes (v0.1.31)
- **What is signed**: `signedBytes` is the whole encoded packet with the TTL set to 0, so the X25519 key, channel,
  recipient and body are all covered; only the hop count may change in transit.
- **Replays**: a packet id is remembered for `DEDUP_MS`, and anything whose timestamp is further than that from now
  is refused, so an old packet can't come back after its id is forgotten.
- **Limits**: at most `MAX_PEERS` (512) peers and `MAX_ADDRESSES` (512) addresses; a new peer past the limit evicts
  the one heard from longest ago that isn't a friend. Per-peer chat rate: 3 lines a second, 10 in ten seconds.
- **Peer lists** only add addresses that pass `relayable`: resolved, unicast, not loopback or wildcard, port 1024..65535.
- **Status** fields are trimmed (status and realm 64, host 255, Discord 40) and a port outside 1..65535 makes the
  peer not joinable.
