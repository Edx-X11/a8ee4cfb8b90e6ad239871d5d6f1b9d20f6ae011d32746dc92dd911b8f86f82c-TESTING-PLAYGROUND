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
