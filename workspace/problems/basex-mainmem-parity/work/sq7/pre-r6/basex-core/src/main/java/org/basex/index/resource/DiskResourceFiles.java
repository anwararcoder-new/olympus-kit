package org.basex.index.resource;

import java.io.*;

import org.basex.io.*;
import org.basex.io.out.*;
import org.basex.query.*;
import org.basex.util.list.*;

/**
 * Files of the binary and value resources of a database on disk.
 *
 * @author BaseX Team, BSD License
 */
final class DiskResourceFiles extends ResourceFiles {
  /** Database directory. */
  private final IOFile dbdir;

  /**
   * Constructor.
   * @param dbdir database directory
   */
  DiskResourceFiles(final IOFile dbdir) {
    this.dbdir = dbdir;
  }

  @Override
  public String root(final ResourceType type) {
    return type.dir(dbdir).path();
  }

  @Override
  public String path(final String path, final ResourceType type) {
    final IOFile bin = type.dir(dbdir), file = new IOFile(bin, path);
    return (file.isDir() ? file : type.filePath(bin, path)).path();
  }

  @Override
  public String file(final String path, final ResourceType type) {
    return type.filePath(type.dir(dbdir), path).path();
  }

  @Override
  public String target(final String path, final ResourceType type) {
    return new IOFile(type.dir(dbdir), path).path();
  }

  @Override
  public String child(final String dir, final String name) {
    return new IOFile(dir, name).path();
  }

  @Override
  public boolean exists(final String path) {
    return new IOFile(path).exists();
  }

  @Override
  public boolean isDir(final String path) {
    return new IOFile(path).isDir();
  }

  @Override
  public long length(final String path) {
    return new IOFile(path).length();
  }

  @Override
  public long time(final String path) {
    return new IOFile(path).timeStamp();
  }

  @Override
  public int files(final String path) {
    return new IOFile(path).files();
  }

  @Override
  public void children(final String dir, final Visitor visitor) {
    new IOFile(dir).children((name, attrs) -> visitor.visit(name, attrs.isDirectory(),
      attrs.size(), attrs.lastModifiedTime().toMillis()));
  }

  @Override
  public StringList descendants(final String dir) {
    return new IOFile(dir).descendants();
  }

  @Override
  public IO io(final String path, final String name) {
    return new IOFile(path);
  }

  @Override
  public void write(final String path, final Writer writer) throws IOException, QueryException {
    // replace an existing file or directory: inputs that are reading the old file keep its contents
    final IOFile file = new IOFile(path);
    file.delete();
    try(BufferOutput out = new BufferOutput(file)) {
      writer.write(out);
    }
  }

  @Override
  public void md(final String dir) {
    new IOFile(dir).md();
  }

  @Override
  public void move(final String source, final String target, final boolean replace)
      throws IOException {
    final IOFile trg = new IOFile(target);
    if(replace) trg.delete();
    new IOFile(source).moveTo(trg, false);
  }

  @Override
  public void move(final ResourceFiles files, final String source, final String target)
      throws IOException {
    if(files instanceof DiskResourceFiles) {
      new IOFile(source).moveTo(new IOFile(target), false);
    } else {
      try(InputStream in = files.io(source, source).inputStream()) {
        new IOFile(target).write(in);
      }
      files.delete(source);
    }
  }

  @Override
  public void delete(final String path) {
    new IOFile(path).delete();
  }

  @Override
  public void discard(final String path, final ResourceType type) {
    new IOFile(path).parent().deleteEmpty(type.dir(dbdir));
  }
}
