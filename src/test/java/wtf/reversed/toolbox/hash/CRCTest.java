package wtf.reversed.toolbox.hash;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.*;
import org.junit.jupiter.params.provider.*;
import wtf.reversed.toolbox.collect.*;

import java.nio.charset.*;

import static org.assertj.core.api.Assertions.*;

class CRCTest extends HashFunctionTest {
    private static final CRCAlgorithm CRC_32 = new CRCAlgorithm(32, 0x04C11DB7L, 0xFFFFFFFFL, true, true, 0xFFFFFFFFL);
    private static final CRCAlgorithm CRC_32_BZIP2 = new CRCAlgorithm(32, 0x04C11DB7L, 0xFFFFFFFFL, false, false, 0xFFFFFFFFL);

    @Override
    HashFunction hashFunction() {
        return HashFunction.crc(CRC_32);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        // name,             width, poly,             init,             refIn, refOut, xorOut,           check
        "CRC-5/USB,          5,  05,               1F,               true,  true,  1F,               19",
        "CRC-7/MMC,          7,  09,               00,               false, false, 00,               75",
        "CRC-8/SMBUS,        8,  07,               00,               false, false, 00,               F4",
        "CRC-8/MAXIM-DOW,    8,  31,               00,               true,  true,  00,               A1",
        "CRC-12/UMTS,        12, 80F,              000,              false, true,  000,              DAF",
        "CRC-16/ARC,         16, 8005,             0000,             true,  true,  0000,             BB3D",
        "CRC-16/IBM-3740,    16, 1021,             FFFF,             false, false, 0000,             29B1",
        "CRC-16/KERMIT,      16, 1021,             0000,             true,  true,  0000,             2189",
        "CRC-16/XMODEM,      16, 1021,             0000,             false, false, 0000,             31C3",
        "CRC-32/ISO-HDLC,    32, 04C11DB7,         FFFFFFFF,         true,  true,  FFFFFFFF,         CBF43926",
        "CRC-32/BZIP2,       32, 04C11DB7,         FFFFFFFF,         false, false, FFFFFFFF,         FC891918",
        "CRC-32/MPEG-2,      32, 04C11DB7,         FFFFFFFF,         false, false, 00000000,         0376E6E7",
        "CRC-32/ISCSI,       32, 1EDC6F41,         FFFFFFFF,         true,  true,  FFFFFFFF,         E3069283",
        "CRC-64/ECMA-182,    64, 42F0E1EBA9EA3693, 0000000000000000, false, false, 0000000000000000, 6C40DF5F0B497347",
        "CRC-64/XZ,          64, 42F0E1EBA9EA3693, FFFFFFFFFFFFFFFF, true,  true,  FFFFFFFFFFFFFFFF, 995DC9BBDF1939FA",
        "CRC-64/GO-ISO,      64, 000000000000001B, FFFFFFFFFFFFFFFF, true,  true,  FFFFFFFFFFFFFFFF, B90956C775A41001",
    })
    void checkValue(String name, int width, String poly, String init, boolean refIn, boolean refOut, String xorOut, String check) {
        var algorithm = new CRCAlgorithm(width, hex(poly), hex(init), refIn, refOut, hex(xorOut));

        var actual = HashFunction.crc(algorithm).hash("123456789").asLong();
        assertThat(actual).isEqualTo(hex(check));
    }

    @Test
    void hashRespectsOffsetAndLengthNonReflected() {
        var array = "xx123456789yy".getBytes(StandardCharsets.US_ASCII);

        var crc = HashFunction.crc(CRC_32_BZIP2);
        assertThat(crc.hash(array, 2, 9).asInt()).isEqualTo(0xFC891918);
        assertThat(crc.hash(Bytes.wrap(array).slice(2, 9)).asInt()).isEqualTo(0xFC891918);
    }

    @Test
    void emptyInputReturnsInitXorOut() {
        assertThat(HashFunction.crc(CRC_32).hash("").asInt()).isEqualTo(0);
    }

    private static long hex(String s) {
        return Long.parseUnsignedLong(s, 16);
    }
}
