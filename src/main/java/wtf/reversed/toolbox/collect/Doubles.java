package wtf.reversed.toolbox.collect;

import wtf.reversed.toolbox.internal.*;
import wtf.reversed.toolbox.io.*;
import wtf.reversed.toolbox.util.*;

import javax.annotation.processing.*;
import java.io.*;
import java.nio.*;
import java.util.*;
import java.util.stream.*;

@Generated("wtf.reversed.toolbox.collect.generator.SliceGenerator")
public sealed class Doubles extends Slice implements Comparable<Doubles> {
    private static final Doubles EMPTY = new Doubles(EMPTY_ARRAY, 0, 0);

    Doubles(byte[] array, int offset, int length) {
        super(array, offset, length);
        Check.argument((length & (Double.BYTES - 1)) == 0, "length must be a multiple of 8");
    }

    /**
     * Returns an empty slice. May be shared.
     *
     * @return An empty slice.
     */
    public static Doubles empty() {
        return EMPTY;
    }

    /**
     * Copies existing data into a new slice, so later changes to the source have no effect on it.
     *
     * @param array The array to use.
     * @return A slice with the contents of the array.
     */
    public static Doubles copyOf(double[] array) {
        return copyOf(array, 0, array.length);
    }

    /**
     * Copies existing data into a new slice, so later changes to the source have no effect on it.
     *
     * @param array  The array to use.
     * @param offset The index of the first element in the array.
     * @param length The number of elements.
     * @return A slice with the given range of the array.
     * @throws IndexOutOfBoundsException If the range is not within the array.
     */
    public static Doubles copyOf(double[] array, int offset, int length) {
        byte[] buffer = new byte[Math.multiplyExact(length, Double.BYTES)];
        ByteBuffer.wrap(buffer).order(ByteOrder.LITTLE_ENDIAN).asDoubleBuffer().put(array, offset, length);
        return new Doubles(buffer, 0, buffer.length);
    }

    /**
     * Copies existing data into a new slice, so later changes to the source have no effect on it.
     * Uses whatever is remaining in the buffer, the position is left as is.
     *
     * @param buffer The buffer to use, which must be backed by an accessible array.
     * @return A slice with the remaining elements of the buffer.
     * @throws IllegalArgumentException If the buffer is read-only or not backed by an array.
     */
    public static Doubles copyOf(DoubleBuffer buffer) {
        Check.argument(buffer.hasArray(), "buffer must be backed by an array");
        return copyOf(buffer.array(), buffer.arrayOffset() + buffer.position(), buffer.remaining());
    }

    /**
     * Allocates a new slice, filled with zeros. It is mutable, as there would be no way to fill it otherwise.
     *
     * @param length The number of elements.
     * @return A new mutable slice.
     */
    public static Mutable allocate(int length) {
        int byteLength = Math.multiplyExact(length, Double.BYTES);
        return new Mutable(new byte[byteLength], 0, byteLength);
    }

    /**
     * Returns the element at the given index.
     *
     * @param index The index of the element.
     * @return The element.
     * @throws IndexOutOfBoundsException If the index is out of bounds.
     */
    public double get(int index) {
        Check.index(index, length());
        return getInternal(index);
    }

    double getInternal(int index) {
        return ByteArrays.getDoubleLE(array, offset + index * Double.BYTES);
    }

    @Override
    public int length() {
        return length >>> 3;
    }

    /**
     * Checks if the given value is in this slice.
     * Values are compared by their raw bits, so {@code 0.0} does not match {@code -0.0}, and NaN only matches
     * the exact same NaN.
     *
     * @param value The value to look for.
     * @return Whether the value was found.
     */
    public boolean contains(double value) {
        return indexOf(value) >= 0;
    }

    /**
     * Returns the index of the first occurrence of the given value.
     * Values are compared by their raw bits, so {@code 0.0} does not match {@code -0.0}, and NaN only matches
     * the exact same NaN.
     *
     * @param value The value to look for.
     * @return The index, or -1 if the value is not in this slice.
     */
    public int indexOf(double value) {
        for (int i = 0, len = length(); i < len; i++) {
            if (Double.doubleToRawLongBits(getInternal(i)) == Double.doubleToRawLongBits(value)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Returns the index of the last occurrence of the given value.
     * Values are compared by their raw bits, so {@code 0.0} does not match {@code -0.0}, and NaN only matches
     * the exact same NaN.
     *
     * @param value The value to look for.
     * @return The index, or -1 if the value is not in this slice.
     */
    public int lastIndexOf(double value) {
        for (int i = length() - 1; i >= 0; i--) {
            if (Double.doubleToRawLongBits(getInternal(i)) == Double.doubleToRawLongBits(value)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public DoubleBuffer asBuffer() {
        return asTypedBuffer().slice().asReadOnlyBuffer();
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
        System.arraycopy(array, this.offset, target.array, target.offset + Math.multiplyExact(offset, Double.BYTES), length);
    }

    /**
     * Copies this entire slice to the start of an array. The array can be larger, the remainder is left as is.
     *
     * @param target The array to copy to.
     * @throws IndexOutOfBoundsException If this slice does not fit in the array.
     */
    public void copyTo(double[] target) {
        copyTo(target, 0, length());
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
    public void copyTo(double[] target, int offset, int length) {
        Check.fromIndexSize(offset, length, target.length);
        Check.fromIndexSize(0, length, length());
        asTypedBuffer().get(target, offset, length);
    }

    /**
     * Returns everything from the given offset as a new slice. No data is copied, and it is only mutable if this
     * slice is.
     *
     * @param offset The index of the first element.
     * @return The rest of this slice.
     * @throws IndexOutOfBoundsException If the offset is out of bounds.
     */
    public Doubles slice(int offset) {
        return slice(offset, length() - offset);
    }

    /**
     * Returns part of this slice as a new slice. No data is copied, and it is only mutable if this slice is.
     *
     * @param offset The index of the first element.
     * @param length The number of elements.
     * @return The requested part of this slice.
     * @throws IndexOutOfBoundsException If the range is out of bounds.
     */
    public Doubles slice(int offset, int length) {
        Check.fromIndexSize(offset, length, length());
        return new Doubles(array, this.offset + Math.multiplyExact(offset, Double.BYTES), Math.multiplyExact(length, Double.BYTES));
    }

    /**
     * Returns a stream of all elements, in order.
     *
     * @return The stream.
     */
    public DoubleStream stream() {
        return IntStream.range(0, length()).mapToDouble(i -> getInternal(i));
    }

    /**
     * Copies this slice into a new array.
     *
     * @return The new array.
     */
    public double[] toArray() {
        double[] result = new double[length()];
        copyTo(result);
        return result;
    }

    DoubleBuffer asTypedBuffer() {
        return asByteBuffer().asDoubleBuffer();
    }

    /**
     * Compares two slices, in the same order as {@link Arrays#compare(double[], double[])}.
     * The exception is NaN: different NaNs are ordered by their raw bits, to stay consistent with {@code equals}.
     *
     * @param o The slice to compare to.
     * @return Negative, zero or positive, if this slice is less than, equal to or greater than the other one.
     */
    @Override
    public int compareTo(Doubles o) {
        int prefix = Math.min(length, o.length);
        int mismatch = Arrays.mismatch(array, offset, offset + prefix, o.array, o.offset, o.offset + prefix);
        if (mismatch < 0) {
            return Integer.compare(length(), o.length());
        }
        int idx = mismatch >>> 3;
        int result = Double.compare(getInternal(idx), o.getInternal(idx));
        if (result != 0) {
            return result;
        }
        return Long.compare(Double.doubleToRawLongBits(getInternal(idx)), Double.doubleToRawLongBits(o.getInternal(idx)));
    }

    public static final class Mutable extends Doubles {
        Mutable(byte[] array, int offset, int length) {
            super(array, offset, length);
        }

        /**
         * Copies existing data into a new slice, so later changes to the source have no effect on it.
         *
         * @param array The array to use.
         * @return A slice with the contents of the array.
         */
        public static Mutable copyOf(double[] array) {
            return copyOf(array, 0, array.length);
        }

        /**
         * Copies existing data into a new slice, so later changes to the source have no effect on it.
         *
         * @param array  The array to use.
         * @param offset The index of the first element in the array.
         * @param length The number of elements.
         * @return A slice with the given range of the array.
         * @throws IndexOutOfBoundsException If the range is not within the array.
         */
        public static Mutable copyOf(double[] array, int offset, int length) {
            byte[] buffer = new byte[Math.multiplyExact(length, Double.BYTES)];
            ByteBuffer.wrap(buffer).order(ByteOrder.LITTLE_ENDIAN).asDoubleBuffer().put(array, offset, length);
            return new Mutable(buffer, 0, buffer.length);
        }

        /**
         * Sets the element at the given index.
         *
         * @param index The index of the element.
         * @param value The new value.
         * @return This slice, for chaining.
         * @throws IndexOutOfBoundsException If the index is out of bounds.
         */
        public Mutable set(int index, double value) {
            Check.index(index, length());
            return setInternal(index, value);
        }

        private Mutable setInternal(int index, double value) {
            ByteArrays.setDoubleLE(array, offset + index * Double.BYTES, value);
            return this;
        }

        /**
         * Returns this slice without the methods to change it. No data is copied, so changes made here still show up
         * there.
         *
         * @return A read-only view of the same data.
         */
        public Doubles asReadOnly() {
            return new Doubles(array, offset, length);
        }

        /**
         * Returns this slice as a writable, little-endian buffer. No data is copied, so writing to the buffer changes
         * this slice.
         *
         * @return A buffer over the same data.
         */
        public DoubleBuffer asMutableBuffer() {
            return asTypedBuffer().slice();
        }

        @Override
        public Bytes.Mutable asBytes() {
            return new Bytes.Mutable(array, offset, length);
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
            return slice(offset, length() - offset);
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
            Check.fromIndexSize(offset, length, length());
            return new Mutable(array, this.offset + Math.multiplyExact(offset, Double.BYTES), Math.multiplyExact(length, Double.BYTES));
        }

        /**
         * Copies an entire array to the start of this slice. The slice can be larger, the remainder is left as is.
         *
         * @param source The array to copy from.
         * @return This slice, for chaining.
         * @throws IndexOutOfBoundsException If the array does not fit in this slice.
         */
        public Mutable copyFrom(double[] source) {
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
        public Mutable copyFrom(double[] source, int offset, int length) {
            Check.fromIndexSize(offset, length, source.length);
            Check.fromIndexSize(0, length, length());
            asTypedBuffer().put(source, offset, length);
            return this;
        }

        /**
         * Sets every element to the given value.
         *
         * @param value The value to set.
         * @return This slice, for chaining.
         */
        public Mutable fill(double value) {
            for (int i = 0, len = length(); i < len; i++) {
                setInternal(i, value);
            }
            return this;
        }

        /**
         * Reads as much as needed to fill this entire slice.
         * The byte order of the reader is respected, so big-endian data is swapped after reading.
         *
         * @param reader The reader to read from, starting at its current position.
         * @return This slice, for chaining.
         * @throws IOException If reading fails, or there is not enough data left.
         */
        public Mutable fillFrom(BinaryReader reader) throws IOException {
            reader.readBytes(new Bytes.Mutable(array, offset, length));
            if (reader.order() == ByteOrder.BIG_ENDIAN) {
                for (int i = 0, len = length(); i < len; i++) {
                    setInternal(i, ByteArrays.getDoubleBE(array, offset + i * Double.BYTES));
                }
            }
            return this;
        }
    }
}
