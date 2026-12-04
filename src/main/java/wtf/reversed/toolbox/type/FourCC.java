package wtf.reversed.toolbox.type;

import wtf.reversed.toolbox.io.*;
import wtf.reversed.toolbox.util.*;

import java.io.*;
import java.nio.*;
import java.nio.charset.*;

public record FourCC(int value) {
    public FourCC {
        for (int i = 0; i < 4; i++) {
            Check.argument(isPrint(value >>> (i * 8) & 0xFF),
                "FourCC must only contain printable ASCII characters");
        }
    }

    public static FourCC read(BinaryReader reader) throws IOException {
        var order = reader.order();
        var result = new FourCC(reader.order(ByteOrder.LITTLE_ENDIAN).readInt());
        reader.order(order);
        return result;
    }

    public static FourCC parse(String s) {
        Check.argument(s.length() == 4, "FourCC must be 4 characters long");

        int result = 0;
        for (int i = 0; i < 4; i++) {
            char c = s.charAt(i);
            Check.argument(isPrint(c), "FourCC must only contain printable ASCII characters");
            result = result >>> 8 | c << 24;
        }
        return new FourCC(result);
    }

    private static boolean isPrint(int cp) {
        return cp >= ' ' && cp <= '~';
    }

    public void write(BinaryWriter writer) throws IOException {
        var order = writer.order();
        writer.order(ByteOrder.LITTLE_ENDIAN).writeInt(value);
        writer.order(order);
    }

    @Override
    public String toString() {
        byte[] chars = new byte[4];
        for (int i = 0; i < 4; i++) {
            chars[i] = (byte) (value >>> (i * 8));
        }
        return new String(chars, StandardCharsets.ISO_8859_1);
    }
}
