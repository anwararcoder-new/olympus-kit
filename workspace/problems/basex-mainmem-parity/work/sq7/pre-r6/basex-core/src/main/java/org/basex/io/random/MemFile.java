package org.basex.io.random;

import java.io.*;
import java.util.*;

import org.basex.io.*;
import org.basex.util.*;

/**
 * File of a main-memory database.
 * The contents are stored in blocks, so the size of a file is not limited by the maximum size
 * of a Java array.
 *
 * @author BaseX Team, BSD License
 */
public final class MemFile implements Storage {
  /** Number of bits of the block size. */
  private static final int BITS = 20;
  /** Block size. */
  private static final int SIZE = 1 << BITS;

  /** Blocks. All blocks except for the last one have the full block size. */
  private byte[][] blocks = {};
  /** Length of the contents. */
  private long length;
  /** Time of the last modification. */
  private long time = System.currentTimeMillis();

  @Override
  public synchronized void read(final long pos, final byte[] target, final int len)
      throws IOException {
    if(pos < 0 || len < 0 || pos + len > length) throw new EOFException();
    copy(pos, target, 0, len);
  }

  @Override
  public void write(final long pos, final byte[] source, final int len) throws IOException {
    write(pos, source, 0, len);
  }

  /**
   * Writes bytes at the specified position.
   * @param pos position
   * @param source bytes to write
   * @param off offset of the first byte
   * @param len number of bytes to write
   * @throws IOException I/O exception
   */
  private synchronized void write(final long pos, final byte[] source, final int off,
      final int len) throws IOException {
    if(pos < 0 || len < 0) throw new IOException("Invalid position: " + pos);
    final long end = pos + len;
    if(end > length) length(end);
    long p = pos;
    int o = off, l = len;
    while(l > 0) {
      final byte[] block = blocks[(int) (p >>> BITS)];
      final int bp = (int) (p & SIZE - 1), n = Math.min(l, SIZE - bp);
      System.arraycopy(source, o, block, bp, n);
      p += n;
      o += n;
      l -= n;
    }
    time = System.currentTimeMillis();
  }

  @Override
  public synchronized long length() {
    return length;
  }

  @Override
  public synchronized void length(final long len) throws IOException {
    if(len < 0) throw new IOException("Invalid length: " + len);
    final int nb = blocks(len);
    if(len > length) {
      if(nb > blocks.length) blocks = Arrays.copyOf(blocks, nb);
      // blocks before the old last block already have the full size
      for(int b = Math.max(0, blocks(length) - 1); b < nb; b++) {
        final byte[] block = blocks[b];
        final int size = b < nb - 1 ? SIZE : (int) (len - ((long) b << BITS));
        final int cap = block == null ? 0 : block.length;
        if(cap < size) {
          final int ns = b < nb - 1 ? SIZE : Math.max(size, Math.min(SIZE, Array.newCapacity(cap)));
          blocks[b] = block == null ? new byte[ns] : Arrays.copyOf(block, ns);
        }
      }
    } else if(len < length) {
      // release unused blocks and clear the remaining bytes of the last block
      blocks = Arrays.copyOf(blocks, nb);
      if(nb > 0) {
        final byte[] block = blocks[nb - 1];
        Arrays.fill(block, (int) (len - ((long) (nb - 1) << BITS)), block.length, (byte) 0);
      }
    }
    length = len;
    time = System.currentTimeMillis();
  }

  @Override
  public void close() { }

  /**
   * Returns the time of the last modification.
   * @return time in milliseconds
   */
  public synchronized long time() {
    return time;
  }

  /**
   * Returns a copy of the contents.
   * @return contents
   * @throws IOException if the file is too large to be returned as a single array
   */
  public synchronized byte[] read() throws IOException {
    if(length > Array.MAX_SIZE) {
      throw new IOException("File too large to be read at once: " + length + " bytes.");
    }
    final byte[] contents = new byte[(int) length];
    copy(0, contents, 0, contents.length);
    return contents;
  }

  /**
   * Returns an input stream that reads the contents of the file.
   * @return input stream
   */
  public InputStream inputStream() {
    return new InputStream() {
      /** Current position. */
      private long pos;

      @Override
      public int read() {
        final byte[] b = new byte[1];
        return read(b, 0, 1) == -1 ? -1 : b[0] & 0xFF;
      }

      @Override
      public int read(final byte[] b, final int off, final int len) {
        synchronized(MemFile.this) {
          if(len == 0) return 0;
          if(pos >= length) return -1;
          final int n = (int) Math.min(len, length - pos);
          copy(pos, b, off, n);
          pos += n;
          return n;
        }
      }

      @Override
      public long skip(final long n) {
        synchronized(MemFile.this) {
          final long s = Math.max(0, Math.min(n, length - pos));
          pos += s;
          return s;
        }
      }
    };
  }

  /**
   * Returns a buffered output stream that appends bytes to the file.
   * @return output stream
   */
  public OutputStream outputStream() {
    return new BufferedOutputStream(new OutputStream() {
      @Override
      public void write(final int b) throws IOException {
        write(new byte[] { (byte) b }, 0, 1);
      }

      @Override
      public void write(final byte[] b, final int off, final int len) throws IOException {
        synchronized(MemFile.this) {
          MemFile.this.write(length, b, off, len);
        }
      }
    }, IO.BLOCKSIZE);
  }

  /**
   * Copies bytes from the file to an array.
   * @param pos position in the file
   * @param target target array
   * @param off offset in the target array
   * @param len number of bytes to copy
   */
  private void copy(final long pos, final byte[] target, final int off, final int len) {
    long p = pos;
    int o = off, l = len;
    while(l > 0) {
      final byte[] block = blocks[(int) (p >>> BITS)];
      final int bp = (int) (p & SIZE - 1), n = Math.min(l, SIZE - bp);
      System.arraycopy(block, bp, target, o, n);
      p += n;
      o += n;
      l -= n;
    }
  }

  /**
   * Returns the number of blocks required for the specified length.
   * @param len length
   * @return number of blocks
   */
  private static int blocks(final long len) {
    return (int) (len + SIZE - 1 >>> BITS);
  }
}
