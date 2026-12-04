package org.basex.index.resource;

import java.io.*;
import java.nio.file.*;

import org.basex.data.*;
import org.basex.io.*;
import org.basex.io.random.*;
import org.basex.query.*;
import org.basex.util.list.*;

/**
 * Files of the binary and value resources of a main-memory database.
 *
 * @author BaseX Team, BSD License
 */
final class MemResourceFiles extends ResourceFiles {
  /** Files of the database. */
  private final MemFiles files;
  /** Meta data (can be {@code null}). */
  private final MetaData meta;

  /**
   * Constructor.
   * @param files files of the database
   * @param meta meta data (can be {@code null})
   */
  MemResourceFiles(final MemFiles files, final MetaData meta) {
    this.files = files;
    this.meta = meta;
  }

  @Override
  public String root(final ResourceType type) {
    return type.dirName();
  }

  @Override
  public String path(final String path, final ResourceType type) {
    final String dir = type.dirPath(path);
    return files.isDir(dir) ? dir : type.filePath(path);
  }

  @Override
  public String file(final String path, final ResourceType type) {
    return type.filePath(path);
  }

  @Override
  public String target(final String path, final ResourceType type) {
    return type.dirPath(path);
  }

  @Override
  public String child(final String dir, final String name) {
    return dir + '/' + name;
  }

  @Override
  public boolean exists(final String path) {
    return files.exists(path);
  }

  @Override
  public boolean isDir(final String path) {
    return files.isDir(path);
  }

  @Override
  public long length(final String path) {
    final MemFile file = files.get(path);
    return file != null ? file.length() : 0;
  }

  @Override
  public long time(final String path) {
    final MemFile file = files.get(path);
    return file != null ? file.time() : 0;
  }

  @Override
  public int files(final String path) {
    return files.files(path);
  }

  @Override
  public void children(final String dir, final Visitor visitor) {
    // directories of a main-memory database have the time of the database
    final long time = meta != null ? meta.time : 0;
    files.children(dir, (name, file) -> visitor.visit(name, file == null,
      file != null ? file.length() : 0, file != null ? file.time() : time));
  }

  @Override
  public StringList descendants(final String dir) {
    return files.descendants(dir);
  }

  @Override
  public IO io(final String path, final String name) {
    return new IOMem(files.get(path), name);
  }

  @Override
  public void write(final String path, final Writer writer) throws IOException, QueryException {
    // the file is only added if it has been completely written
    final MemFile file = new MemFile();
    try(OutputStream out = file.outputStream()) {
      writer.write(out);
    }
    if(files.isDir(path)) files.delete(path);
    files.put(path, file);
  }

  @Override
  public void md(final String dir) {
    // directories of a main-memory database exist as long as they contain files
  }

  @Override
  public void move(final String source, final String target, final boolean replace)
      throws IOException {
    if(source.equals(target)) return;
    if(replace) files.delete(target);
    else if(files.exists(target)) throw new FileAlreadyExistsException(target);
    files.move(source, target);
  }

  @Override
  public void move(final ResourceFiles rf, final String source, final String target)
      throws IOException {
    if(rf instanceof final MemResourceFiles mrf) {
      files.put(target, mrf.files.get(source));
      mrf.files.delete(source);
    } else {
      final MemFile file = new MemFile();
      try(InputStream in = rf.io(source, source).inputStream();
          OutputStream out = file.outputStream()) {
        in.transferTo(out);
      }
      files.put(target, file);
      rf.delete(source);
    }
  }

  @Override
  public void delete(final String path) {
    files.delete(path);
  }

  @Override
  public void discard(final String path, final ResourceType type) {
    // directories of a main-memory database exist as long as they contain files
  }
}
