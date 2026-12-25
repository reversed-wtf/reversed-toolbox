package wtf.reversed.toolbox.compress;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.*;
import org.junit.jupiter.params.provider.*;
import wtf.reversed.toolbox.collect.*;

import java.io.*;
import java.nio.charset.*;
import java.util.*;
import java.util.zip.*;

import static org.assertj.core.api.Assertions.*;

class DeflateDecompressorTest extends DecompressorTest {
    private static final int LENGTH = 100_000;

    private final byte[] data = generate(LENGTH);

    @Override
    Decompressor decompressor() {
        return Decompressor.deflate(false);
    }

    @Override
    byte[] compressed() {
        return deflate(data, false, null);
    }

    @Override
    byte[] decompressed() {
        return data;
    }

    @ParameterizedTest(name = "nowrap={0}")
    @ValueSource(booleans = {false, true})
    void decompressAcceptsEmptyOutput(boolean nowrap) {
        var src = Bytes.wrap(deflate(new byte[0], nowrap, null));
        var dst = Bytes.allocate(0);

        assertThatNoException().isThrownBy(() -> Decompressor.deflate(nowrap).decompress(src, dst));
    }

    @ParameterizedTest(name = "nowrap={0}")
    @ValueSource(booleans = {false, true})
    void decompressReportsInvalidData(boolean nowrap) {
        // 0xFF is a final block with the reserved block type 3, and an invalid zlib header
        var src = Bytes.wrap(new byte[]{(byte) 0xFF, 0, 0, 0});
        var dst = Bytes.allocate(16);

        assertThatThrownBy(() -> Decompressor.deflate(nowrap).decompress(src, dst))
            .isInstanceOf(DecompressorException.class)
            .hasMessage("Invalid compressed data")
            .hasCauseInstanceOf(DataFormatException.class);
    }

    @ParameterizedTest(name = "nowrap={0}")
    @ValueSource(booleans = {false, true})
    void decompressReportsTruncatedInput(boolean nowrap) {
        var compressed = deflate(data, nowrap, null);
        var src = Bytes.wrap(compressed, 0, compressed.length / 2);
        var dst = Bytes.allocate(LENGTH);

        assertThatThrownBy(() -> Decompressor.deflate(nowrap).decompress(src, dst))
            .isInstanceOf(DecompressorException.class)
            .hasMessage("Truncated input");
    }

    @ParameterizedTest(name = "nowrap={0}")
    @ValueSource(booleans = {false, true})
    void decompressReportsOutputTooShort(boolean nowrap) {
        var src = Bytes.wrap(deflate(data, nowrap, null));
        var dst = Bytes.allocate(LENGTH - 1);

        assertThatThrownBy(() -> Decompressor.deflate(nowrap).decompress(src, dst))
            .isInstanceOf(DecompressorException.class)
            .hasMessage("Output is larger than " + (LENGTH - 1) + " bytes");
    }

    @ParameterizedTest(name = "nowrap={0}")
    @ValueSource(booleans = {false, true})
    void decompressReportsOutputTooLong(boolean nowrap) {
        var src = Bytes.wrap(deflate(data, nowrap, null));
        var dst = Bytes.allocate(LENGTH + 1);

        assertThatThrownBy(() -> Decompressor.deflate(nowrap).decompress(src, dst))
            .isInstanceOf(DecompressorException.class)
            .hasMessage("Expected " + (LENGTH + 1) + " bytes, got " + LENGTH);
    }

    @ParameterizedTest(name = "nowrap={0}")
    @ValueSource(booleans = {false, true})
    void decompressAcceptsSyncFlushedStream(boolean nowrap) {
        var compressed = deflateSyncFlushed(data, nowrap);
        assertThat(Arrays.copyOfRange(compressed, compressed.length - 4, compressed.length))
            .containsExactly(0x00, 0x00, 0xFF, 0xFF);

        var src = Bytes.wrap(compressed);
        var dst = Bytes.allocate(LENGTH);
        Decompressor.deflate(nowrap).decompress(src, dst);

        assertThat(dst).isEqualTo(Bytes.wrap(data));
    }

    @Test
    void decompressReportsPresetDictionary() {
        // Only the zlib wrapper can signal a preset dictionary
        var dictionary = "the quick brown fox".getBytes(StandardCharsets.US_ASCII);
        var src = Bytes.wrap(deflate(data, false, dictionary));
        var dst = Bytes.allocate(LENGTH);

        assertThatThrownBy(() -> Decompressor.deflate(false).decompress(src, dst))
            .isInstanceOf(DecompressorException.class)
            .hasMessage("Preset dictionary not supported");
    }

    @Test
    void decompressRejectsOverlap() {
        var compressed = deflate(data, false, null);
        var array = new byte[compressed.length + LENGTH];
        System.arraycopy(compressed, 0, array, 0, compressed.length);

        // dst starts inside src
        var src = Bytes.wrap(array, 0, compressed.length);
        var dst = Bytes.Mutable.wrap(array, compressed.length - 1, LENGTH);

        assertThatThrownBy(() -> decompressor().decompress(src, dst))
            .isInstanceOf(IllegalArgumentException.class);
    }

    private byte[] generate(int length) {
        var random = new Random(0x5EED);
        var result = new byte[length];
        for (var i = 0; i < length; i++) {
            result[i] = (byte) ('a' + random.nextInt(8));
        }
        return result;
    }

    private byte[] deflate(byte[] input, boolean nowrap, byte[] dictionary) {
        var deflater = new Deflater(Deflater.DEFAULT_COMPRESSION, nowrap);
        try {
            if (dictionary != null) {
                deflater.setDictionary(dictionary);
            }
            deflater.setInput(input);
            deflater.finish();

            var out = new ByteArrayOutputStream();
            var buffer = new byte[8192];
            while (!deflater.finished()) {
                out.write(buffer, 0, deflater.deflate(buffer));
            }
            return out.toByteArray();
        } finally {
            deflater.end();
        }
    }

    private byte[] deflateSyncFlushed(byte[] input, boolean nowrap) {
        var deflater = new Deflater(Deflater.DEFAULT_COMPRESSION, nowrap);
        try {
            deflater.setInput(input);

            // No finish() explicitly
            var out = new ByteArrayOutputStream();
            var buffer = new byte[8192];
            int count;
            do {
                count = deflater.deflate(buffer, 0, buffer.length, Deflater.SYNC_FLUSH);
                out.write(buffer, 0, count);
            } while (count == buffer.length);
            return out.toByteArray();
        } finally {
            deflater.end();
        }
    }
}
