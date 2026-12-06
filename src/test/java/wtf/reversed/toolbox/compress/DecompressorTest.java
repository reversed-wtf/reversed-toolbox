package wtf.reversed.toolbox.compress;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.*;
import org.junit.jupiter.params.provider.*;
import wtf.reversed.toolbox.collect.*;

import java.io.*;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
abstract class DecompressorTest {
    private static final byte JUNK = (byte) 0xA5;

    private byte[] compressed;
    private byte[] decompressed;

    abstract Decompressor decompressor();

    abstract byte[] compressed() throws IOException;

    abstract byte[] decompressed() throws IOException;

    boolean rejectsTruncatedInput() {
        return true;
    }

    @BeforeAll
    void loadData() throws IOException {
        compressed = compressed();
        decompressed = decompressed();
    }

    @ParameterizedTest(name = "before={0}, after={1}")
    @CsvSource({
        "1,  0",
        "0,  1",
        "3,  5",
        "7,  9",
        "8,  8",
        "13, 17",
    })
    void decompressIgnoresSurroundingBytes(int before, int after) {
        var source = padded(compressed, before, after);
        var target = padded(new byte[decompressed.length], before, after);

        decompressor().decompress(
            Bytes.wrap(source, before, compressed.length),
            Bytes.Mutable.wrap(target, before, decompressed.length)
        );

        // Checks the output, and that the padding around it wasn't touched
        var expected = padded(decompressed, before, after);
        assertThat(Arrays.mismatch(target, expected)).as("first mismatch").isEqualTo(-1);
    }

    @Test
    void decompressRejectsTruncatedInput() {
        assumeTrue(rejectsTruncatedInput(), "format may not need its last byte");

        // The real last byte sits right after the slice, so reading past the end succeeds silently
        var src = Bytes.wrap(compressed, 0, compressed.length - 1);
        var dst = Bytes.allocate(decompressed.length);

        assertThatThrownBy(() -> decompressor().decompress(src, dst))
            .isInstanceOf(DecompressorException.class);
    }

    @Test
    void decompressRejectsShortOutput() {
        var length = decompressed.length;
        var target = new byte[length];
        Arrays.fill(target, JUNK);

        var src = Bytes.wrap(compressed);
        var dst = Bytes.Mutable.wrap(target, 0, length - 1);

        assertThatThrownBy(() -> decompressor().decompress(src, dst))
            .isInstanceOf(DecompressorException.class);
        assertThat(target[length - 1]).as("byte after dst").isEqualTo(JUNK);
    }

    private byte[] padded(byte[] data, int before, int after) {
        var result = new byte[before + data.length + after];
        Arrays.fill(result, JUNK);
        System.arraycopy(data, 0, result, before, data.length);
        return result;
    }
}
