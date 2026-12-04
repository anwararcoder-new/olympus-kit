package org.basex.index.resource;

import static org.basex.util.Token.*;

import org.basex.data.*;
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
    if(norm != null) {
      final ResourceFiles files = data.resources.files();
      final String root = files.target(norm, type);
      if(files.isDir(root)) {
        if(!(norm.isEmpty() || norm.endsWith("/"))) norm += '/';
        for(final String relative : files.descendants(root)) {
          paths.add(type.dbPath(norm + relative));
        }
      } else if(files.exists(files.file(norm, type))) {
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

    final ResourceFiles files = data.resources.files();
    for(final ResourceType type : Resources.BINARIES) {
      final boolean value = type == ResourceType.VALUE;
      files.children(files.path(path, type), (fn, d, size, time) -> {
        if(dir == d) map.put(token(value && !dir ? type.dbPath(fn) : fn), type);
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
    final ResourceFiles files = data.resources.files();
    return files.isDir(files.path(path, type));
  }
}
