package org.basex.io.random;

import java.io.*;

import org.basex.io.*;

/**
 * Positional access to the bytes of a file.
 *
 * @author BaseX Team, BSD License
 */
interface Storage extends Closeable {
  /**
   * Returns storage for a file on disk.
   * @param file file
   * @param write open file for writing
   * @return storage
   * @throws IOException I/O exception
   */
  static Storage get(final IOFile file, final boolean write) throws IOException {
    final RandomAccessFile raf = new RandomAccessFile(file.file(), write ? "rw" : "r");
    return new Storage() {
      @Override
      public void read(final long pos, final byte[] bytes, final int len) throws IOException {
        raf.seek(pos);
        raf.readFully(bytes, 0, len);
      }

      @Override
      public void write(final long pos, final byte[] bytes, final int len) throws IOException {
        raf.seek(pos);
        raf.write(bytes, 0, len);
      }

      @Override
      public long length() throws IOException {
        return raf.length();
      }

      @Override
      public void length(final long length) throws IOException {
        raf.setLength(length);
      }

      @Override
      public void close() throws IOException {
        raf.close();
      }
    };
  }

  /**
   * Reads bytes from the specified position.
   * @param pos position
   * @param bytes target array
   * @param len number of bytes to read
   * @throws IOException I/O exception, or if the end of the file is reached
   */
  void read(long pos, byte[] bytes, int len) throws IOException;

  /**
   * Writes bytes at the specified position.
   * @param pos position
   * @param bytes bytes to write
   * @param len number of bytes to write
   * @throws IOException I/O exception
   */
  void write(long pos, byte[] bytes, int len) throws IOException;

  /**
   * Returns the length of the file.
   * @return length
   * @throws IOException I/O exception
   */
  long length() throws IOException;

  /**
   * Sets the length of the file.
   * @param length new length
   * @throws IOException I/O exception
   */
  void length(long length) throws IOException;
}
