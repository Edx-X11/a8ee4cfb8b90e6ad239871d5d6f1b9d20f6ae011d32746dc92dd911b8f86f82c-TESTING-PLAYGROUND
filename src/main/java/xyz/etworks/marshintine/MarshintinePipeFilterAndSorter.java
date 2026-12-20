package xyz.etworks.marshintine;

public class MarshintinePipeFilterAndSorter {

    public static boolean acceptsItem(MarshintineItemPipeNetwork.PipeNode node, int itemId) {
        if (node == null) return false;
        if (node.kind != MarshintineItemPipeNetwork.NodeKind.FILTER_SORTER || node.filterItemId == 0) {
            return true;
        }
        return node.filterItemId == itemId;
    }
}