package wtf.reversed.toolbox.compress.lzma;

public final class DistanceDecoder {
    private static final int SLOT_BITS = 6;
    private static final int SLOT_TREES = 4;

    private static final int FIRST_EXTRA_BITS_SLOT = 4;
    private static final int FIRST_DIRECT_SLOT = 14;
    private static final int FULLY_MODELED_DISTANCES = 1 << (FIRST_DIRECT_SLOT / 2);
    private static final int ALIGN_BITS = 4;

    private final short[] slotTrees = new short[SLOT_TREES << SLOT_BITS];
    private final short[] extraBitTrees = new short[FULLY_MODELED_DISTANCES - FIRST_DIRECT_SLOT];
    private final short[] alignTree = new short[1 << ALIGN_BITS];

    public DistanceDecoder() {
        RangeDecoder.initBitModels(slotTrees);
        RangeDecoder.initBitModels(extraBitTrees);
        RangeDecoder.initBitModels(alignTree);
    }

    int decode(RangeDecoder rangeDecoder, int length) {
        int slot = rangeDecoder.decodeBitTree(slotTrees, slotTreeIndex(length) << SLOT_BITS, SLOT_BITS);
        if (slot < FIRST_EXTRA_BITS_SLOT) {
            return slot;
        }

        int extraBits = (slot >> 1) - 1;
        int base = (2 | (slot & 1)) << extraBits;
        if (slot < FIRST_DIRECT_SLOT) {
            return base + rangeDecoder.decodeReverseBitTree(extraBitTrees, base - slot - 1, extraBits);
        }
        int direct = rangeDecoder.decodeDirectBits(extraBits - ALIGN_BITS) << ALIGN_BITS;
        return base + direct + rangeDecoder.decodeReverseBitTree(alignTree, 0, ALIGN_BITS);
    }

    private int slotTreeIndex(int length) {
        return length < SLOT_TREES ? length : SLOT_TREES - 1;
    }
}
