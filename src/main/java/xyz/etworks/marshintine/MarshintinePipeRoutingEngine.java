package xyz.etworks.marshintine;

import java.util.*;

public class MarshintinePipeRoutingEngine {

    private static final int[][] DIRS = {{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};

    public static void tickPipesAndPackets(float dt, InfiniteChunkWorld world) {
        if (world == null) return;

        // 1. Tick Hopper Intakes & Speed Extractors
        for (MarshintineItemPipeNetwork.PipeNode node : MarshintineItemPipeNetwork.NODES.values()) {
            if (node.cooldown > 0f) {
                node.cooldown = Math.max(0f, node.cooldown - dt);
                continue;
            }
            if (MarshintinePipeSignalValve.isValveLockedBySignal(node.x, node.y, node.z)) continue;

            if (node.kind == MarshintineItemPipeNetwork.NodeKind.HOPPER_INTAKE
             || node.kind == MarshintineItemPipeNetwork.NodeKind.SPEED_EXTRACTOR) {
                int[] pulled = MarshintineHopperIntakeEngine.tryPullFromEnvironment(world, node);
                if (pulled != null && MarshintineItemPacketEntity.PACKETS.size() < 48) {
                    int[] dest = findDestinationChestOrStation(world, node.x, node.y, node.z, pulled[0]);
                    if (dest != null) {
                        float spd = (node.kind == MarshintineItemPipeNetwork.NodeKind.SPEED_EXTRACTOR) ? 5.5f : 3.2f;
                        MarshintineItemPacketEntity.PACKETS.add(new MarshintineItemPacketEntity.ItemPacket(
                            pulled[0], pulled[1], node.x + 0.5, node.y + 0.5, node.z + 0.5,
                            dest[0], dest[1], dest[2], spd
                        ));
                        node.cooldown = (node.kind == MarshintineItemPipeNetwork.NodeKind.SPEED_EXTRACTOR) ? 0.6f : 1.4f;
                    }
                }
            }
        }

        // 2. Move in-transit ItemPackets toward their destination Chest (14) or Tinker Station (88) auto-crafter
        for (MarshintineItemPacketEntity.ItemPacket pkt : MarshintineItemPacketEntity.PACKETS) {
            double tx = pkt.targetX + 0.5, ty = pkt.targetY + 0.5, tz = pkt.targetZ + 0.5;
            double dx = tx - pkt.x, dy = ty - pkt.y, dz = tz - pkt.z;
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);

            if (dist <= 0.35) {
                MarshintineItemPacketEntity.PACKETS.remove(pkt);
                byte destBlock = world.getBlock(pkt.targetX, pkt.targetY, pkt.targetZ);
                if (destBlock == 88) {
                    int[] out = MarshintineAutoCrafterNode.transformDeliveredItem(pkt.itemId, pkt.count);
                    MarshintineItemPacketEntity.depositIntoChest(pkt.targetX, pkt.targetY, pkt.targetZ, out[0], out[1]);
                } else {
                    MarshintineItemPacketEntity.depositIntoChest(pkt.targetX, pkt.targetY, pkt.targetZ, pkt.itemId, pkt.count);
                }
            } else {
                pkt.x += (dx / dist) * pkt.speed * dt;
                pkt.y += (dy / dist) * pkt.speed * dt;
                pkt.z += (dz / dist) * pkt.speed * dt;
            }
        }
    }

    private static int[] findDestinationChestOrStation(InfiniteChunkWorld world, int sx, int sy, int sz, int itemId) {
        Set<String> visited = new HashSet<>();
        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{sx, sy, sz});
        visited.add(MarshintineItemPipeNetwork.key(sx, sy, sz));

        while (!q.isEmpty()) {
            int[] cur = q.poll();
            for (int[] d : DIRS) {
                int nx = cur[0] + d[0], ny = cur[1] + d[1], nz = cur[2] + d[2];
                String nk = MarshintineItemPipeNetwork.key(nx, ny, nz);
                if (visited.contains(nk)) continue;
                visited.add(nk);

                byte b = world.getBlock(nx, ny, nz);
                if (b == 14 || b == 88) {
                    return new int[]{nx, ny, nz};
                }
                MarshintineItemPipeNetwork.PipeNode nextNode = MarshintineItemPipeNetwork.getNode(nx, ny, nz);
                if (nextNode != null && MarshintinePipeFilterAndSorter.acceptsItem(nextNode, itemId)) {
                    q.add(new int[]{nx, ny, nz});
                }
            }
        }
        return null;
    }
}