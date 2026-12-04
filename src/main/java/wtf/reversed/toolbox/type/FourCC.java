package wtf.reversed.toolbox.type;

import wtf.reversed.toolbox.io.*;
import wtf.reversed.toolbox.util.*;

import java.io.*;
import java.nio.*;
import java.nio.charset.*;

/**
 * A four-character code, made of four printable ASCII characters.
 * <p>
 * The first character is stored in the lowest byte of {@code value}, so the characters appear in order when the value
 * is stored as a little-endian integer.
 *
 * @param value the four characters, packed into an integer
 */
public record FourCC(int value) {
    /**
     * @throws IllegalArgumentException if any of the four bytes is not a printable ASCII character
     */
    public FourCC {
        for (int i = 0; i < 4; i++) {
            Check.argument(isPrint(value >>> (i * 8) & 0xFF),
                "FourCC must only contain printable ASCII characters");
        }
    }

    /**
     * Reads a FourCC as four bytes in order, regardless of the reader's byte order.
     *
     * @param reader the reader to read from
     * @return the FourCC
     * @throws IOException              if reading fails
     * @throws IllegalArgumentException if any of the bytes is not a printable ASCII character
     */
    public static FourCC read(BinaryReader reader) throws IOException {
        var order = reader.order();
        try {
            return new FourCC(reader.order(ByteOrder.LITTLE_ENDIAN).readInt());
        } finally {
            reader.order(order);
        }
    }

    /**
     * Parses a FourCC from a string of exactly four printable ASCII characters.
     *
     * @param s the string to parse
     * @return the FourCC
     * @throws IllegalArgumentException if the string is not four printable ASCII characters
     */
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

    /**
     * Writes this FourCC as four bytes in order, regardless of the writer's byte order.
     *
     * @param writer the writer to write to
     * @throws IOException if writing fails
     */
    public void write(BinaryWriter writer) throws IOException {
        var order = writer.order();
        writer.order(ByteOrder.LITTLE_ENDIAN);
        try {
            writer.writeInt(value);
        } finally {
            writer.order(order);
        }
    }

    /**
     * Returns the four characters of this FourCC.
     */
    @Override
    public String toString() {
        byte[] chars = new byte[4];
        for (int i = 0; i < 4; i++) {
            chars[i] = (byte) (value >>> (i * 8));
        }
        return new String(chars, StandardCharsets.ISO_8859_1);
    }
}
