package wtf.reversed.toolbox.compress.lzma;

public final class LiteralDecoder {
    private static final int CONTEXT_SIZE = 0x300;

    private final short[] probs;
    private final int lc;
    private final int posMask;

    public LiteralDecoder(int lc, int lp) {
        this.lc = lc;
        this.posMask = (1 << lp) - 1;
        this.probs = new short[CONTEXT_SIZE << (lc + lp)];
        RangeDecoder.initBitModels(probs);
    }

    byte decode(RangeDecoder rangeDecoder, int pos, byte prevByte) {
        int offset = contextOffset(pos, prevByte);

        int symbol = 1;
        while (symbol < 0x100) {
            symbol = (symbol << 1) | rangeDecoder.decodeBit(probs, offset + symbol);
        }
        return (byte) symbol;
    }

    byte decodeMatched(RangeDecoder rangeDecoder, int pos, byte prevByte, byte matchByte) {
        int offset = contextOffset(pos, prevByte);
        int match = Byte.toUnsignedInt(matchByte);

        int symbol = 1;
        while (symbol < 0x100) {
            match <<= 1;
            int matchBit = (match >>> 8) & 1;
            int bit = rangeDecoder.decodeBit(probs, offset + ((1 + matchBit) << 8) + symbol);
            symbol = (symbol << 1) | bit;
            if (bit != matchBit) {
                break;
            }
        }

        while (symbol < 0x100) {
            symbol = (symbol << 1) | rangeDecoder.decodeBit(probs, offset + symbol);
        }

        return (byte) symbol;
    }

    private int contextOffset(int pos, byte prevByte) {
        return CONTEXT_SIZE * (((pos & posMask) << lc) + (Byte.toUnsignedInt(prevByte) >>> (8 - lc)));
    }
}
