package wtf.reversed.toolbox.compress;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.*;
import org.junit.jupiter.params.provider.*;
import wtf.reversed.toolbox.collect.*;

import java.io.*;
import java.security.*;
import java.util.*;

import static org.assertj.core.api.Assertions.*;

class LZMADecompressorTest extends DecompressorTest {
    private static final String HASH = "12a6d908a68ccf6f9f3d799705577c28763f5deef6eddcff7643d6d8a6de543d";
    private static final int LENGTH = 138216;

    @Override
    Decompressor decompressor() {
        return Decompressor.lzma();
    }

    @Override
    byte[] compressed() throws IOException {
        return read("ls.lzma");
    }

    @Override
    byte[] decompressed() throws IOException {
        return Decompressor.lz4Block()
            .decompress(Bytes.wrap(read("ls.lz4b")), LENGTH)
            .toArray();
    }

    @ParameterizedTest
    @ValueSource(strings = {"ls.lzma", "ls-eos.lzma"})
    void decompressMatchesHash(String name) throws Exception {
        var src = Bytes.wrap(read(name));
        var dst = Bytes.allocate(LENGTH);

        decompressor().decompress(src, dst);

        var sha256 = MessageDigest.getInstance("SHA-256");
        assertThat(HexFormat.of().formatHex(sha256.digest(dst.toArray())))
            .isEqualTo(HASH);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ls.lzma", "ls-eos.lzma"})
    void decompressRejectsLongOutput(String name) throws IOException {
        var src = Bytes.wrap(read(name));
        var dst = Bytes.allocate(LENGTH + 1);

        assertThatThrownBy(() -> decompressor().decompress(src, dst))
            .isInstanceOf(DecompressorException.class);
    }

    @Test
    void decompressRejectsShortOutputWithEndMarker() throws IOException {
        var src = Bytes.wrap(read("ls-eos.lzma"));
        var dst = Bytes.allocate(LENGTH - 1);

        assertThatThrownBy(() -> decompressor().decompress(src, dst))
            .isInstanceOf(DecompressorException.class);
    }

    @Test
    void decompressRejectsInvalidProperties() throws IOException {
        var compressed = read("ls.lzma");
        compressed[0] = (byte) 225;

        assertThatThrownBy(() -> decompressor().decompress(Bytes.wrap(compressed), Bytes.allocate(LENGTH)))
            .isInstanceOf(DecompressorException.class);
    }

    @Test
    void decompressRejectsTruncatedHeader() throws IOException {
        var src = Bytes.wrap(read("ls.lzma"), 0, 12);

        assertThatThrownBy(() -> decompressor().decompress(src, Bytes.allocate(LENGTH)))
            .isInstanceOf(DecompressorException.class);
    }

    private byte[] read(String name) throws IOException {
        try (var input = getClass().getResourceAsStream(name)) {
            return input.readAllBytes();
        }
    }
}
