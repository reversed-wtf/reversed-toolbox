package wtf.reversed.toolbox.collect;

import wtf.reversed.toolbox.internal.*;
import wtf.reversed.toolbox.io.*;
import wtf.reversed.toolbox.util.*;

import javax.annotation.processing.*;
import java.io.*;
import java.nio.*;
import java.nio.charset.*;
import java.util.*;
import java.util.stream.*;

@Generated("wtf.reversed.toolbox.collect.generator.SliceGenerator")
public sealed class Bytes extends Slice implements Comparable<Bytes> {
    private static final Bytes EMPTY = new Bytes(EMPTY_ARRAY, 0, 0);

    static {
        SliceAccess.set(new SliceAccess.Accessor() {
            @Override
            public byte[] array(Bytes bytes) {
                return bytes.array;
            }

            @Override
            public int offset(Bytes bytes) {
                return bytes.offset;
            }
        });
    }

    Bytes(byte[] array, int offset, int length) {
        super(array, offset, length);
    }

    /**
     * Returns an empty slice. May be shared.
     *
     * @return An empty slice.
     */
    public static Bytes empty() {
        return EMPTY;
    }

    /**
     * Wraps existing data without copying it, so later changes to the source show up in the slice.
     *
     * @param array The array to use.
     * @return A slice with the contents of the array.
     */
    public static Bytes wrap(byte[] array) {
        return wrap(array, 0, array.length);
    }

    /**
     * Wraps existing data without copying it, so later changes to the source show up in the slice.
     *
     * @param array  The array to use.
     * @param offset The index of the first element in the array.
     * @param length The number of elements.
     * @return A slice with the given range of the array.
     * @throws IndexOutOfBoundsException If the range is not within the array.
     */
    public static Bytes wrap(byte[] array, int offset, int length) {
        return new Bytes(array, offset, length);
    }

    /**
     * Wraps existing data without copying it, so later changes to the source show up in the slice.
     * Uses whatever is remaining in the buffer, the position is left as is.
     *
     * @param buffer The buffer to use, which must be backed by an accessible array.
     * @return A slice with the remaining elements of the buffer.
     * @throws IllegalArgumentException If the buffer is read-only or not backed by an array.
     */
    public static Bytes wrap(ByteBuffer buffer) {
        Check.argument(buffer.hasArray(), "buffer must be backed by an array");
        return wrap(buffer.array(), buffer.arrayOffset() + buffer.position(), buffer.remaining());
    }

    /**
     * Allocates a new slice, filled with zeros. It is mutable, as there would be no way to fill it otherwise.
     *
     * @param length The number of elements.
     * @return A new mutable slice.
     */
    public static Mutable allocate(int length) {
        int byteLength = length;
        return new Mutable(new byte[byteLength], 0, byteLength);
    }

    /**
     * Returns the element at the given index.
     *
     * @param index The index of the element.
     * @return The element.
     * @throws IndexOutOfBoundsException If the index is out of bounds.
     */
    public byte get(int index) {
        Check.index(index, this.length);
        return getInternal(index);
    }

    /**
     * Reads a little-endian {@code short}. The offset is in bytes, and does not need to be aligned.
     *
     * @param offset The offset in bytes.
     * @return The value.
     * @throws IndexOutOfBoundsException If the value does not fit in this slice at that offset.
     */
    public short getShort(int offset) {
        Check.fromIndexSize(offset, Short.BYTES, length);
        return ByteArrays.getShortLE(array, this.offset + offset);
    }

    /**
     * Reads a little-endian {@code int}. The offset is in bytes, and does not need to be aligned.
     *
     * @param offset The offset in bytes.
     * @return The value.
     * @throws IndexOutOfBoundsException If the value does not fit in this slice at that offset.
     */
    public int getInt(int offset) {
        Check.fromIndexSize(offset, Integer.BYTES, length);
        return ByteArrays.getIntLE(array, this.offset + offset);
    }

    /**
     * Reads a little-endian {@code long}. The offset is in bytes, and does not need to be aligned.
     *
     * @param offset The offset in bytes.
     * @return The value.
     * @throws IndexOutOfBoundsException If the value does not fit in this slice at that offset.
     */
    public long getLong(int offset) {
        Check.fromIndexSize(offset, Long.BYTES, length);
        return ByteArrays.getLongLE(array, this.offset + offset);
    }

    /**
     * Reads a little-endian {@code float}. The offset is in bytes, and does not need to be aligned.
     *
     * @param offset The offset in bytes.
     * @return The value.
     * @throws IndexOutOfBoundsException If the value does not fit in this slice at that offset.
     */
    public float getFloat(int offset) {
        Check.fromIndexSize(offset, Float.BYTES, length);
        return ByteArrays.getFloatLE(array, this.offset + offset);
    }

    /**
     * Reads a little-endian {@code double}. The offset is in bytes, and does not need to be aligned.
     *
     * @param offset The offset in bytes.
     * @return The value.
     * @throws IndexOutOfBoundsException If the value does not fit in this slice at that offset.
     */
    public double getDouble(int offset) {
        Check.fromIndexSize(offset, Double.BYTES, length);
        return ByteArrays.getDoubleLE(array, this.offset + offset);
    }

    /**
     * Same as {@link #get(int)}, but unsigned, hence the {@code int}.
     *
     * @param index The index, same as for {@link #get(int)}.
     * @return The unsigned value.
     * @throws IndexOutOfBoundsException If the index is out of bounds.
     */
    public int getUnsigned(int index) {
        return Byte.toUnsignedInt(get(index));
    }

    /**
     * Same as {@link #getShort(int)}, but unsigned, hence the {@code int}.
     *
     * @param offset The offset, same as for {@link #getShort(int)}.
     * @return The unsigned value.
     * @throws IndexOutOfBoundsException If the offset is out of bounds.
     */
    public int getUnsignedShort(int offset) {
        return Short.toUnsignedInt(getShort(offset));
    }

    /**
     * Same as {@link #getInt(int)}, but unsigned, hence the {@code long}.
     *
     * @param offset The offset, same as for {@link #getInt(int)}.
     * @return The unsigned value.
     * @throws IndexOutOfBoundsException If the offset is out of bounds.
     */
    public long getUnsignedInt(int offset) {
        return Integer.toUnsignedLong(getInt(offset));
    }

    byte getInternal(int index) {
        return array[offset + index];
    }

    @Override
    public int length() {
        return length;
    }

    /**
     * Checks if the given value is in this slice.
     *
     * @param value The value to look for.
     * @return Whether the value was found.
     */
    public boolean contains(byte value) {
        return indexOf(value) >= 0;
    }

    /**
     * Returns the index of the first occurrence of the given value.
     *
     * @param value The value to look for.
     * @return The index, or -1 if the value is not in this slice.
     */
    public int indexOf(byte value) {
        for (int i = 0, len = this.length; i < len; i++) {
            if (getInternal(i) == value) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Returns the index of the last occurrence of the given value.
     *
     * @param value The value to look for.
     * @return The index, or -1 if the value is not in this slice.
     */
    public int lastIndexOf(byte value) {
        for (int i = this.length - 1; i >= 0; i--) {
            if (getInternal(i) == value) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public ByteBuffer asBuffer() {
        return asByteBuffer().slice().asReadOnlyBuffer().order(ByteOrder.LITTLE_ENDIAN);
    }

    @Override
    public Bytes asBytes() {
        return this;
    }

    /**
     * Returns the same bytes, seen as little-endian {@code short} values. No data is copied, and it is only mutable
     * if this slice is.
     *
     * @return A view of the same data.
     * @throws IllegalArgumentException If the bytes do not divide evenly into {@code short} values.
     */
    public Shorts asShorts() {
        return new Shorts(array, offset, length);
    }

    /**
     * Returns the same bytes, seen as little-endian {@code int} values. No data is copied, and it is only mutable
     * if this slice is.
     *
     * @return A view of the same data.
     * @throws IllegalArgumentException If the bytes do not divide evenly into {@code int} values.
     */
    public Ints asInts() {
        return new Ints(array, offset, length);
    }

    /**
     * Returns the same bytes, seen as little-endian {@code long} values. No data is copied, and it is only mutable
     * if this slice is.
     *
     * @return A view of the same data.
     * @throws IllegalArgumentException If the bytes do not divide evenly into {@code long} values.
     */
    public Longs asLongs() {
        return new Longs(array, offset, length);
    }

    /**
     * Returns the same bytes, seen as little-endian {@code float} values. No data is copied, and it is only mutable
     * if this slice is.
     *
     * @return A view of the same data.
     * @throws IllegalArgumentException If the bytes do not divide evenly into {@code float} values.
     */
    public Floats asFloats() {
        return new Floats(array, offset, length);
    }

    /**
     * Returns the same bytes, seen as little-endian {@code double} values. No data is copied, and it is only mutable
     * if this slice is.
     *
     * @return A view of the same data.
     * @throws IllegalArgumentException If the bytes do not divide evenly into {@code double} values.
     */
    public Doubles asDoubles() {
        return new Doubles(array, offset, length);
    }

    /**
     * Returns an input stream that reads straight from this slice, no data is copied.
     *
     * @return The input stream.
     */
    public InputStream asInputStream() {
        return new ByteArrayInputStream(array, offset, length);
    }

    /**
     * Copies this entire slice into another one.
     *
     * @param target The slice to copy to.
     * @param offset The index in the target to start at.
     * @throws IndexOutOfBoundsException If this slice does not fit in the target at that offset.
     */
    public void copyTo(Mutable target, int offset) {
        Check.fromIndexSize(offset, length(), target.length());
        System.arraycopy(array, this.offset, target.array, target.offset + offset, length);
    }

    /**
     * Copies this entire slice to the start of an array. The array can be larger, the remainder is left as is.
     *
     * @param target The array to copy to.
     * @throws IndexOutOfBoundsException If this slice does not fit in the array.
     */
    public void copyTo(byte[] target) {
        copyTo(target, 0, this.length);
    }

    /**
     * Copies the start of this slice into an array. Mind that the offset is the one in the array, use
     * {@link #slice(int)} first to start somewhere else in this slice.
     *
     * @param target The array to copy to.
     * @param offset The index in the array to start at.
     * @param length The number of elements to copy.
     * @throws IndexOutOfBoundsException If either this slice or the array is too small.
     */
    public void copyTo(byte[] target, int offset, int length) {
        Check.fromIndexSize(offset, length, target.length);
        Check.fromIndexSize(0, length, this.length);
        System.arraycopy(array, this.offset, target, offset, length);
    }

    /**
     * Returns everything from the given offset as a new slice. No data is copied, and it is only mutable if this
     * slice is.
     *
     * @param offset The index of the first element.
     * @return The rest of this slice.
     * @throws IndexOutOfBoundsException If the offset is out of bounds.
     */
    public Bytes slice(int offset) {
        return slice(offset, this.length - offset);
    }

    /**
     * Returns part of this slice as a new slice. No data is copied, and it is only mutable if this slice is.
     *
     * @param offset The index of the first element.
     * @param length The number of elements.
     * @return The requested part of this slice.
     * @throws IndexOutOfBoundsException If the range is out of bounds.
     */
    public Bytes slice(int offset, int length) {
        Check.fromIndexSize(offset, length, this.length);
        return new Bytes(array, this.offset + offset, length);
    }

    /**
     * Returns a stream of all elements, in order, sign-extended to {@code int}.
     *
     * @return The stream.
     */
    public IntStream stream() {
        return IntStream.range(0, this.length).map(i -> getInternal(i));
    }

    /**
     * Copies this slice into a new array.
     *
     * @return The new array.
     */
    public byte[] toArray() {
        byte[] result = new byte[length()];
        copyTo(result);
        return result;
    }

    /**
     * Formats the bytes as hexadecimal.
     *
     * @param format The format to use.
     * @return The hexadecimal string.
     */
    public String toHexString(HexFormat format) {
        return format.formatHex(array, offset, offset + length);
    }

    /**
     * Decodes the bytes to a string. This never fails, as anything malformed is replaced.
     *
     * @param charset The charset to decode with.
     * @return The decoded string.
     */
    public String toString(Charset charset) {
        return new String(array, offset, length, charset);
    }

    /**
     * Compares two slices, in the same order as {@link Arrays#compare(byte[], byte[])}.
     *
     * @param o The slice to compare to.
     * @return Negative, zero or positive, if this slice is less than, equal to or greater than the other one.
     */
    @Override
    public int compareTo(Bytes o) {
        return Arrays.compare(array, offset, offset + length, o.array, o.offset, o.offset + o.length);
    }

    public static final class Mutable extends Bytes {
        Mutable(byte[] array, int offset, int length) {
            super(array, offset, length);
        }

        /**
         * Wraps existing data without copying it, so later changes to the source show up in the slice.
         *
         * @param array The array to use.
         * @return A slice with the contents of the array.
         */
        public static Mutable wrap(byte[] array) {
            return wrap(array, 0, array.length);
        }

        /**
         * Wraps existing data without copying it, so later changes to the source show up in the slice.
         *
         * @param array  The array to use.
         * @param offset The index of the first element in the array.
         * @param length The number of elements.
         * @return A slice with the given range of the array.
         * @throws IndexOutOfBoundsException If the range is not within the array.
         */
        public static Mutable wrap(byte[] array, int offset, int length) {
            return new Mutable(array, offset, length);
        }

        /**
         * Sets the element at the given index.
         *
         * @param index The index of the element.
         * @param value The new value.
         * @return This slice, for chaining.
         * @throws IndexOutOfBoundsException If the index is out of bounds.
         */
        public Mutable set(int index, byte value) {
            Check.index(index, this.length);
            return setInternal(index, value);
        }

        /**
         * Writes a little-endian {@code short}. The offset is in bytes, and does not need to be aligned.
         *
         * @param offset The offset in bytes.
         * @param value  The value to write.
         * @return This slice, for chaining.
         * @throws IndexOutOfBoundsException If the value does not fit in this slice at that offset.
         */
        public Mutable setShort(int offset, short value) {
            Check.fromIndexSize(offset, Short.BYTES, this.length);
            ByteArrays.setShortLE(array, this.offset + offset, value);
            return this;
        }

        /**
         * Writes a little-endian {@code int}. The offset is in bytes, and does not need to be aligned.
         *
         * @param offset The offset in bytes.
         * @param value  The value to write.
         * @return This slice, for chaining.
         * @throws IndexOutOfBoundsException If the value does not fit in this slice at that offset.
         */
        public Mutable setInt(int offset, int value) {
            Check.fromIndexSize(offset, Integer.BYTES, this.length);
            ByteArrays.setIntLE(array, this.offset + offset, value);
            return this;
        }

        /**
         * Writes a little-endian {@code long}. The offset is in bytes, and does not need to be aligned.
         *
         * @param offset The offset in bytes.
         * @param value  The value to write.
         * @return This slice, for chaining.
         * @throws IndexOutOfBoundsException If the value does not fit in this slice at that offset.
         */
        public Mutable setLong(int offset, long value) {
            Check.fromIndexSize(offset, Long.BYTES, this.length);
            ByteArrays.setLongLE(array, this.offset + offset, value);
            return this;
        }

        /**
         * Writes a little-endian {@code float}. The offset is in bytes, and does not need to be aligned.
         *
         * @param offset The offset in bytes.
         * @param value  The value to write.
         * @return This slice, for chaining.
         * @throws IndexOutOfBoundsException If the value does not fit in this slice at that offset.
         */
        public Mutable setFloat(int offset, float value) {
            Check.fromIndexSize(offset, Float.BYTES, this.length);
            ByteArrays.setFloatLE(array, this.offset + offset, value);
            return this;
        }

        /**
         * Writes a little-endian {@code double}. The offset is in bytes, and does not need to be aligned.
         *
         * @param offset The offset in bytes.
         * @param value  The value to write.
         * @return This slice, for chaining.
         * @throws IndexOutOfBoundsException If the value does not fit in this slice at that offset.
         */
        public Mutable setDouble(int offset, double value) {
            Check.fromIndexSize(offset, Double.BYTES, this.length);
            ByteArrays.setDoubleLE(array, this.offset + offset, value);
            return this;
        }

        private Mutable setInternal(int index, byte value) {
            array[offset + index] = value;
            return this;
        }

        /**
         * Returns this slice without the methods to change it. No data is copied, so changes made here still show up
         * there.
         *
         * @return A read-only view of the same data.
         */
        public Bytes asReadOnly() {
            return new Bytes(array, offset, length);
        }

        /**
         * Returns this slice as a writable, little-endian buffer. No data is copied, so writing to the buffer changes
         * this slice.
         *
         * @return A buffer over the same data.
         */
        public ByteBuffer asMutableBuffer() {
            return asByteBuffer().slice().order(ByteOrder.LITTLE_ENDIAN);
        }

        @Override
        public Bytes.Mutable asBytes() {
            return this;
        }

        /**
         * Returns the same bytes, seen as little-endian {@code short} values. No data is copied, and it is only mutable
         * if this slice is.
         *
         * @return A view of the same data.
         * @throws IllegalArgumentException If the bytes do not divide evenly into {@code short} values.
         */
        @Override
        public Shorts.Mutable asShorts() {
            return new Shorts.Mutable(array, offset, length);
        }

        /**
         * Returns the same bytes, seen as little-endian {@code int} values. No data is copied, and it is only mutable
         * if this slice is.
         *
         * @return A view of the same data.
         * @throws IllegalArgumentException If the bytes do not divide evenly into {@code int} values.
         */
        @Override
        public Ints.Mutable asInts() {
            return new Ints.Mutable(array, offset, length);
        }

        /**
         * Returns the same bytes, seen as little-endian {@code long} values. No data is copied, and it is only mutable
         * if this slice is.
         *
         * @return A view of the same data.
         * @throws IllegalArgumentException If the bytes do not divide evenly into {@code long} values.
         */
        @Override
        public Longs.Mutable asLongs() {
            return new Longs.Mutable(array, offset, length);
        }

        /**
         * Returns the same bytes, seen as little-endian {@code float} values. No data is copied, and it is only mutable
         * if this slice is.
         *
         * @return A view of the same data.
         * @throws IllegalArgumentException If the bytes do not divide evenly into {@code float} values.
         */
        @Override
        public Floats.Mutable asFloats() {
            return new Floats.Mutable(array, offset, length);
        }

        /**
         * Returns the same bytes, seen as little-endian {@code double} values. No data is copied, and it is only mutable
         * if this slice is.
         *
         * @return A view of the same data.
         * @throws IllegalArgumentException If the bytes do not divide evenly into {@code double} values.
         */
        @Override
        public Doubles.Mutable asDoubles() {
            return new Doubles.Mutable(array, offset, length);
        }

        /**
         * Returns everything from the given offset as a new slice. No data is copied, and it is only mutable if this
         * slice is.
         *
         * @param offset The index of the first element.
         * @return The rest of this slice.
         * @throws IndexOutOfBoundsException If the offset is out of bounds.
         */
        @Override
        public Mutable slice(int offset) {
            return slice(offset, this.length - offset);
        }

        /**
         * Returns part of this slice as a new slice. No data is copied, and it is only mutable if this slice is.
         *
         * @param offset The index of the first element.
         * @param length The number of elements.
         * @return The requested part of this slice.
         * @throws IndexOutOfBoundsException If the range is out of bounds.
         */
        @Override
        public Mutable slice(int offset, int length) {
            Check.fromIndexSize(offset, length, this.length);
            return new Mutable(array, this.offset + offset, length);
        }

        /**
         * Copies an entire array to the start of this slice. The slice can be larger, the remainder is left as is.
         *
         * @param source The array to copy from.
         * @return This slice, for chaining.
         * @throws IndexOutOfBoundsException If the array does not fit in this slice.
         */
        public Mutable copyFrom(byte[] source) {
            return copyFrom(source, 0, source.length);
        }

        /**
         * Copies part of an array to the start of this slice. Mind that the offset is the one in the array, use
         * {@link #slice(int)} first to start somewhere else in this slice.
         *
         * @param source The array to copy from.
         * @param offset The index in the array to start at.
         * @param length The number of elements to copy.
         * @return This slice, for chaining.
         * @throws IndexOutOfBoundsException If either the array or this slice is too small.
         */
        public Mutable copyFrom(byte[] source, int offset, int length) {
            Check.fromIndexSize(offset, length, source.length);
            Check.fromIndexSize(0, length, this.length);
            System.arraycopy(source, offset, array, this.offset, length);
            return this;
        }

        /**
         * Sets every element to the given value.
         *
         * @param value The value to set.
         * @return This slice, for chaining.
         */
        public Mutable fill(byte value) {
            Arrays.fill(array, offset, offset + length, value);
            return this;
        }

        /**
         * Reads as much as needed to fill this entire slice.
         *
         * @param reader The reader to read from, starting at its current position.
         * @return This slice, for chaining.
         * @throws IOException If reading fails, or there is not enough data left.
         */
        public Mutable fillFrom(BinaryReader reader) throws IOException {
            reader.readBytes(this);
            return this;
        }

        /**
         * Reads as much as needed to fill this entire slice. The stream is not closed.
         *
         * @param in The stream to read from.
         * @return This slice, for chaining.
         * @throws IOException If reading fails, or the stream ends too early.
         */
        public Mutable fillFrom(InputStream in) throws IOException {
            int read = in.readNBytes(array, offset, length);
            if (read != length) {
                throw new IOException("Expected " + length + " bytes, got " + read);
            }
            return this;
        }
    }
}
