package org.basex.io.random;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.*;
import java.util.regex.*;

import org.basex.util.list.*;

/**
 * Files of a main-memory database, organized like the files in the directory of a disk database.
 * Paths are relative and separated by slashes. Directories exist as long as they contain files.
 *
 * @author BaseX Team, BSD License
 */
public final class MemFiles {
  /** Files, sorted by their paths. */
  private final TreeMap<String, MemFile> files = new TreeMap<>();

  /**
   * Returns the file with the specified path.
   * @param path path
   * @return file, or {@code null} if it does not exist
   */
  public synchronized MemFile get(final String path) {
    return files.get(path);
  }

  /**
   * Returns the file with the specified path, creating it if it does not exist.
   * @param path path
   * @return file
   */
  public synchronized MemFile open(final String path) {
    return files.computeIfAbsent(path, p -> new MemFile());
  }

  /**
   * Creates a new, empty file with the specified path, replacing an existing file.
   * @param path path
   * @return file
   * @throws IOException if a parent of the path is a file
   */
  public synchronized MemFile create(final String path) throws IOException {
    checkParents(path);
    final MemFile file = new MemFile();
    files.put(path, file);
    return file;
  }

  /**
   * Adds a file, replacing an existing file with the same path.
   * @param path path
   * @param file file
   * @throws IOException if a parent of the path is a file
   */
  public synchronized void put(final String path, final MemFile file) throws IOException {
    checkParents(path);
    files.put(path, file);
  }

  /**
   * Checks if a file or directory exists at the specified path.
   * @param path path
   * @return result of check
   */
  public synchronized boolean exists(final String path) {
    return files.containsKey(path) || isDir(path);
  }

  /**
   * Checks if the specified path points to a directory.
   * @param path path
   * @return result of check
   */
  public synchronized boolean isDir(final String path) {
    final String prefix = prefix(path);
    final String key = files.ceilingKey(prefix);
    return key != null && key.startsWith(prefix);
  }

  /**
   * Returns the number of files at or below the specified path.
   * @param path path
   * @return number of files
   */
  public synchronized int files(final String path) {
    return files.containsKey(path) ? 1 : below(path).size();
  }

  /**
   * Returns the total length of the files at or below the specified path.
   * @param path path
   * @return length
   */
  public synchronized long size(final String path) {
    final MemFile file = files.get(path);
    if(file != null) return file.length();
    long size = 0;
    for(final MemFile mf : below(path).values()) size += mf.length();
    return size;
  }

  /**
   * Deletes the file or directory at the specified path.
   * @param path path
   * @return {@code true} if something was deleted
   */
  public synchronized boolean delete(final String path) {
    if(files.remove(path) != null) return true;
    final SortedMap<String, MemFile> below = below(path);
    final boolean deleted = !below.isEmpty();
    below.clear();
    return deleted;
  }

  /**
   * Deletes the files in the top directory whose names match the specified pattern.
   * @param pattern pattern
   */
  public synchronized void drop(final String pattern) {
    final Pattern p = Pattern.compile(pattern);
    files.keySet().removeIf(path -> path.indexOf('/') == -1 && p.matcher(path).matches());
  }

  /**
   * Moves the file or directory at the specified path to a new path.
   * Existing files at the target path are replaced.
   * @param source source path
   * @param target target path
   * @throws IOException if a parent of the target path is a file,
   *   or if a directory is moved to itself or to one of its descendants
   */
  public synchronized void move(final String source, final String target) throws IOException {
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

  /**
   * Returns the relative paths of all files below the specified directory.
   * @param path path to the directory
   * @return relative paths
   */
  public synchronized StringList descendants(final String path) {
    final StringList list = new StringList();
    final int pl = prefix(path).length();
    for(final String key : below(path).keySet()) list.add(key.substring(pl));
    return list;
  }

  /**
   * Passes on the names of the files and directories of the specified directory.
   * @param path path to the directory
   * @param visitor visitor, consuming the name and the file ({@code null} for directories)
   */
  public synchronized void children(final String path,
      final BiConsumer<String, MemFile> visitor) {
    final int pl = prefix(path).length();
    String dir = null;
    for(final Map.Entry<String, MemFile> entry : below(path).entrySet()) {
      final String name = entry.getKey().substring(pl);
      final int slash = name.indexOf('/');
      if(slash == -1) {
        visitor.accept(name, entry.getValue());
      } else {
        final String nm = name.substring(0, slash);
        if(!nm.equals(dir)) visitor.accept(nm, null);
        dir = nm;
      }
    }
  }

  /**
   * Returns the names of the files in the top directory.
   * @return names
   */
  public synchronized StringList names() {
    final StringList list = new StringList();
    for(final String path : files.keySet()) {
      if(path.indexOf('/') == -1) list.add(path);
    }
    return list;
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
