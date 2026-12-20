package xyz.etworks.marshintine;

public class MarshintinePipeInteractionRouter {

    public static String tryInteractPipeOrChest(InfiniteChunkWorld world, int bx, int by, int bz, BetaMenuSystem menu, int selectedSlot) {
        if (world == null || menu == null) return null;
        byte b = world.getBlock(bx, by, bz);
        int heldId = menu.invIds[selectedSlot] & 0xFFFF;

        // 1. Collect any piped items deposited into a Storage Chest (14) or Tinker Station (88) auto-crafter
        if (b == 14 || b == 88) {
            int collected = MarshintineItemPacketEntity.collectFromChest(bx, by, bz, menu);
            if (collected > 0) {
                return "[ITEM PIPES] COLLECTED x" + collected + " AUTOMATED ITEMS FROM CONTAINER!";
            }
        }

        // 2. Configure existing Pipe/Filter node or upgrade Timber Fence (65) / Slate Wall (66) into Hopper/Pipe logistics
        MarshintineItemPipeNetwork.PipeNode existing = MarshintineItemPipeNetwork.getNode(bx, by, bz);
        if (existing != null) {
            if (existing.kind == MarshintineItemPipeNetwork.NodeKind.FILTER_SORTER && heldId != 0) {
                existing.filterItemId = heldId;
                return "[FILTER SORTER] BOUND FILTER TO ITEM ID " + heldId + "!";
            }
            if (heldId == 86) {
                existing.kind = MarshintineItemPipeNetwork.NodeKind.FILTER_SORTER;
                return "[ITEM PIPES] UPGRADED TO AMETHYST FILTER SORTER!";
            }
            if (heldId == 87) {
                existing.kind = MarshintineItemPipeNetwork.NodeKind.SPEED_EXTRACTOR;
                return "[ITEM PIPES] UPGRADED TO ROSE-GOLD SPEED EXTRACTOR!";
            }
            return null;
        }

        if ((b == 65 || b == 66) && heldId == 85) {
            MarshintineItemPipeNetwork.NodeKind kind = (b == 66)
                ? MarshintineItemPipeNetwork.NodeKind.HOPPER_INTAKE
                : MarshintineItemPipeNetwork.NodeKind.CONDUIT_PIPE;
            MarshintineItemPipeNetwork.putNode(bx, by, bz, kind);
            return "[ITEM PIPES] INSTALLED " + kind.name() + " AT (" + bx + ", " + by + ", " + bz + ")!";
        }
        return null;
    }
}