package wtf.reversed.toolbox.hash;

import org.junit.jupiter.api.*;

import java.util.*;

import static org.assertj.core.api.Assertions.*;

class StandardHashTest extends HashFunctionTest {
    @Override
    HashFunction hashFunction() {
        return HashFunction.standard("SHA-256");
    }

    @Test
    void hashShouldReturnCorrectValue() {
        var actual = HashFunction.standard("SHA-256").hash("abc").asBytes().toArray();
        var expected = HexFormat.of().parseHex("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
        assertThat(actual).isEqualTo(expected);
    }
}
