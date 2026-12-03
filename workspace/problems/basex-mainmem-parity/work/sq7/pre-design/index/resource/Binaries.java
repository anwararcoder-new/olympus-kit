package org.basex.index.resource;

import static org.basex.util.Token.*;

import org.basex.data.*;
import org.basex.io.*;
import org.basex.io.random.*;
import org.basex.util.*;
import org.basex.util.hash.*;
import org.basex.util.list.*;

/**
 * This index organizes file resources (binaries, values) in a database.
 *
 * @author BaseX Team, BSD License
 * @author Christian Gruen
 */
final class Binaries {
  /** Private constructor. */
  private Binaries() { }

  /**
   * Returns the database paths to all file resources that match the specified path.
   * @param data data reference
   * @param path input path
   * @param type resource type
   * @return paths
   */
  static StringList paths(final Data data, final String path, final ResourceType type) {
    final StringList paths = new StringList();
    String norm = MetaData.normPath(path);
    final MemFiles files = data.meta.files();
    if(norm != null && files != null) {
      final String root = type.dirPath(norm);
      if(files.isDir(root)) {
        if(!(norm.isEmpty() || norm.endsWith("/"))) norm += '/';
        for(final String relative : files.descendants(root)) {
          paths.add(type.dbPath(norm + relative));
        }
      } else if(files.get(type.filePath(norm)) != null) {
        paths.add(norm);
      }
    } else if(norm != null) {
      final IOFile bin = data.meta.dir(type), root = new IOFile(bin, norm);
      if(root.isDir()) {
        if(!(norm.isEmpty() || norm.endsWith("/"))) norm += '/';
        for(final String relative : root.descendants()) {
          paths.add(type.dbPath(norm + relative));
        }
      } else if(type.filePath(bin, norm).exists()) {
        paths.add(norm);
      }
    }
    return paths.sort(Prop.CASE);
  }

  /**
   * Adds the paths of file resources to a map.
   * @param data data reference
   * @param path path
   * @param dir returns directories instead of files
   * @param map paths and resource types
   */
  static void children(final Data data, final String path, final boolean dir,
      final TokenObjectMap<ResourceType> map) {

    final MemFiles files = data.meta.files();
    for(final ResourceType type : Resources.BINARIES) {
      final boolean value = type == ResourceType.VALUE;
      if(files != null) {
        files.children(data.meta.memPath(path, type), (fn, file) -> {
          if(dir == (file == null)) {
            map.put(token(value && !dir ? type.dbPath(fn) : fn), type);
          }
        });
        continue;
      }
      final IOFile bin = data.meta.file(path, type);
      bin.children((fn, attrs) -> {
        if(dir == attrs.isDirectory()) {
          map.put(token(value && !dir ? type.dbPath(fn) : fn), type);
        }
      });
    }
  }

  /**
   * Determines whether the given path is the path to a directory with files.
   * @param data data reference
   * @param path path
   * @param type resource type
   * @return result of check
   */
  static boolean isDir(final Data data, final String path, final ResourceType type) {
    final MemFiles files = data.meta.files();
    if(files != null) return files.isDir(data.meta.memPath(path, type));
    return data.meta.file(path, type).isDir();
  }
}
