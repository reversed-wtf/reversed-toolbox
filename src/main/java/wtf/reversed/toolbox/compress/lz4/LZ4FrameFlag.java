package wtf.reversed.toolbox.compress.lz4;

import wtf.reversed.toolbox.util.*;

public enum LZ4FrameFlag implements FlagEnum {
    DICTIONARY_ID(1 << 0),
    CONTENT_CHECKSUM(1 << 2),
    CONTENT_SIZE(1 << 3),
    BLOCK_CHECKSUM(1 << 4),
    BLOCK_INDEPENDENCE(1 << 5),
    ;

    private final int value;

    LZ4FrameFlag(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }
}
