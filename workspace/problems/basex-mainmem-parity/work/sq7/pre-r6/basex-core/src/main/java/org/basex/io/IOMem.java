package org.basex.io;

import java.io.*;

import javax.xml.transform.stream.*;

import org.basex.io.random.*;
import org.xml.sax.*;

/**
 * {@link IO} reference, representing a file of a main-memory database.
 *
 * @author BaseX Team, BSD License
 */
public final class IOMem extends IO {
  /** File. */
  private final MemFile file;

  /**
   * Constructor.
   * @param file file
   * @param path path
   */
  public IOMem(final MemFile file, final String path) {
    super(path, true);
    this.file = file;
    len = file.length();
  }

  @Override
  public byte[] read() throws IOException {
    return file.read();
  }

  @Override
  public InputSource inputSource() {
    final InputSource is = new InputSource(inputStream());
    is.setSystemId(pth);
    return is;
  }

  @Override
  public StreamSource streamSource() {
    return new StreamSource(inputStream(), pth);
  }

  @Override
  public InputStream inputStream() {
    return file.inputStream();
  }

  @Override
  public long timeStamp() {
    return file.time();
  }
}
