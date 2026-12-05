package org.basex.data;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

import org.basex.index.resource.*;
import org.basex.io.*;
import org.basex.io.out.DataOutput;
import org.basex.io.random.*;
import org.basex.query.*;
import org.basex.util.*;
import org.basex.util.list.*;

/**
 * Files of a main-memory database, organized like the files in the directory of a disk database.
 * Paths are relative and separated by slashes. Directories exist as long as they contain files.
 *
 * @author BaseX Team, BSD License
 */
final class MemFiles extends DataFiles {
  /** Files, sorted by their paths. */
  private final TreeMap<String, MemFile> files = new TreeMap<>();

  @Override
  public String root() {
    return "";
  }

  @Override
  public String root(final ResourceType type) {
    return type.dirName();
  }

  @Override
  public String path(final String path, final ResourceType type) {
    final String dir = type.dirPath(path);
    return isDir(dir) ? dir : type.filePath(path);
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
  public String resolve(final String path, final ResourceType type) {
    // paths are not resolved by a file system: reject paths that cannot be normalized
    final String norm = MetaData.normPath(path);
    return norm == null || norm.isEmpty() || Strings.endsWith(norm, '/') ? null :
      type.filePath(norm);
  }

  @Override
  public String child(final String dir, final String name) {
    return dir.isEmpty() ? name : dir + '/' + name;
  }

  @Override
  public synchronized boolean exists(final String path) {
    return files.containsKey(path) || isDir(path);
  }

  @Override
  public synchronized boolean isDir(final String path) {
    final String prefix = prefix(path);
    final String key = files.ceilingKey(prefix);
    return key != null && key.startsWith(prefix);
  }

  @Override
  public synchronized long length(final String path) {
    final MemFile file = files.get(path);
    return file != null ? file.length() : 0;
  }

  @Override
  public synchronized long time(final String path) {
    final MemFile file = files.get(path);
    return file != null ? file.time() : 0;
  }

  @Override
  public synchronized int files(final String path) {
    return files.containsKey(path) ? 1 : below(path).size();
  }

  @Override
  public synchronized void children(final String dir, final Visitor visitor) {
    // the files of a directory are adjacent; a directory has the time of its latest file
    final int pl = prefix(dir).length();
    String child = null;
    long time = 0;
    for(final Map.Entry<String, MemFile> entry : below(dir).entrySet()) {
      final String name = entry.getKey().substring(pl);
      final MemFile file = entry.getValue();
      final int slash = name.indexOf('/');
      final String nm = slash == -1 ? null : name.substring(0, slash);
      if(child != null && !child.equals(nm)) {
        visitor.visit(child, true, 0, time);
        child = null;
      }
      if(nm == null) {
        visitor.visit(name, false, file.length(), file.time());
      } else {
        time = child == null ? file.time() : Math.max(time, file.time());
        child = nm;
      }
    }
    if(child != null) visitor.visit(child, true, 0, time);
  }

  @Override
  public synchronized StringList descendants(final String dir) {
    final StringList list = new StringList();
    final int pl = prefix(dir).length();
    for(final String key : below(dir).keySet()) list.add(key.substring(pl));
    return list;
  }

  @Override
  public synchronized IO io(final String path, final String name) throws IOException {
    final MemFile file = files.get(path);
    if(file == null) throw new NoSuchFileException(path);
    return new IOMem(file, name);
  }

  @Override
  public void write(final String path, final Writer writer) throws IOException, QueryException {
    // the file is only added if it has been completely written
    final MemFile file = new MemFile();
    try(OutputStream out = file.outputStream()) {
      writer.write(out);
    }
    synchronized(this) {
      if(isDir(path)) delete(path);
      put(path, file);
    }
  }

  @Override
  public void md(final String dir) {
    // directories exist as long as they contain files
  }

  @Override
  public synchronized void move(final String source, final String target, final boolean replace)
      throws IOException {
    if(source.equals(target)) return;
    if(replace) delete(target);
    else if(exists(target)) throw new FileAlreadyExistsException(target);
    rename(source, target);
  }

  @Override
  public void move(final DataFiles from, final String source, final String target)
      throws IOException {
    // the source must exist: a missing file is never added
    if(!from.isFile(source)) throw new NoSuchFileException(source);
    if(from instanceof final MemFiles mf) {
      put(target, mf.get(source));
    } else {
      final MemFile file = new MemFile();
      try(InputStream in = from.io(source, source).inputStream();
          OutputStream out = file.outputStream()) {
        in.transferTo(out);
      }
      put(target, file);
    }
    from.delete(source);
  }

  @Override
  public synchronized void delete(final String path) {
    if(files.remove(path) == null) below(path).clear();
  }

  @Override
  public void discard(final String path, final ResourceType type) {
    // directories exist as long as they contain files
  }

  @Override
  public synchronized DataAccess access(final String path) throws IOException {
    return new DataAccess(files.computeIfAbsent(path, p -> new MemFile()));
  }

  @Override
  public synchronized DataOutput output(final String path) throws IOException {
    final MemFile file = new MemFile();
    put(path, file);
    return new DataOutput(file.outputStream());
  }

  @Override
  public synchronized OutputStream append(final String path) {
    return files.computeIfAbsent(path, p -> new MemFile()).outputStream();
  }

  @Override
  public synchronized void truncate(final String path, final long length) throws IOException {
    files.computeIfAbsent(path, p -> new MemFile()).length(length);
  }

  @Override
  public synchronized void rename(final String source, final String target) throws IOException {
    if(!exists(source)) throw new NoSuchFileException(source);
    checkParents(target);
    if(isDir(source) && (target.equals(source) || target.startsWith(prefix(source)))) {
      throw new FileSystemException(source, target, "Directory cannot be moved into itself");
    }
    final MemFile file = files.remove(source);
    if(file != null) {
      files.put(target, file);
    } else {
      final SortedMap<String, MemFile> below = below(source);
      final Map<String, MemFile> moved = new LinkedHashMap<>(below);
      below.clear();
      final int sl = prefix(source).length();
      final String trg = prefix(target);
      moved.forEach((path, mf) -> files.put(trg + path.substring(sl), mf));
    }
  }

  @Override
  public synchronized StringList names() {
    final StringList list = new StringList();
    for(final String path : files.keySet()) {
      if(path.indexOf('/') == -1) list.add(path);
    }
    return list;
  }

  @Override
  public synchronized boolean drop(final String pattern) {
    final Pattern p = Pattern.compile(pattern);
    files.keySet().removeIf(path -> {
      final int slash = path.indexOf('/');
      return p.matcher(slash == -1 ? path : path.substring(0, slash)).matches();
    });
    return true;
  }

  /**
   * Returns an existing file.
   * @param path path
   * @return file, or {@code null} if it does not exist
   */
  private synchronized MemFile get(final String path) {
    return files.get(path);
  }

  /**
   * Adds a file, replacing an existing file with the same path.
   * @param path path
   * @param file file
   * @throws IOException if a parent of the path is a file
   */
  private synchronized void put(final String path, final MemFile file) throws IOException {
    checkParents(path);
    files.put(path, file);
  }

  /**
   * Checks that no parent of the specified path is a file.
   * As on disk, an exception is raised for the first parent that exists as a file.
   * @param path path
   * @throws IOException I/O exception
   */
  private void checkParents(final String path) throws IOException {
    for(int s = path.indexOf('/'); s != -1; s = path.indexOf('/', s + 1)) {
      final String parent = path.substring(0, s);
      if(files.containsKey(parent)) throw new FileAlreadyExistsException(parent);
    }
  }

  /**
   * Returns the files below the specified directory.
   * @param path path to the directory
   * @return view on the files
   */
  private SortedMap<String, MemFile> below(final String path) {
    final String prefix = prefix(path);
    return prefix.isEmpty() ? files : files.subMap(prefix, prefix + Character.MAX_VALUE);
  }

  /**
   * Returns the prefix of the files below a directory.
   * @param path path to the directory
   * @return prefix
   */
  private static String prefix(final String path) {
    return path.isEmpty() || path.endsWith("/") ? path : path + '/';
  }
}
