package org.basex.query.up.primitives.db;

import java.util.*;

import org.basex.data.*;
import org.basex.index.resource.*;
import org.basex.io.*;
import org.basex.io.random.*;
import org.basex.query.func.*;
import org.basex.query.up.primitives.*;
import org.basex.util.*;

/**
 * Update primitive for the {@link Function#_DB_DELETE} function.
 *
 * @author BaseX Team, BSD License
 * @author Christian Gruen
 */
public final class DBDelete extends DBUpdate {
  /** Paths to the files or directories to be deleted, and their resource types. */
  private final HashMap<String, ResourceType> paths = new HashMap<>();
  /** Number of keys. */
  private int size;

  /**
   * Constructor.
   * @param data data
   * @param path path to the resources
   * @param type resource type
   * @param info input info (can be {@code null})
   */
  public DBDelete(final Data data, final String path, final ResourceType type,
      final InputInfo info) {
    super(UpdateType.DBDELETE, data, info);
    final MemFiles files = data.meta.files();
    if(files != null) {
      final String file = data.meta.memPath(path, type);
      size = files.files(file);
      paths.put(file, type);
    } else {
      final IOFile file = data.meta.file(path, type);
      size = file.files();
      paths.put(file.path(), type);
    }
  }

  @Override
  public void apply() {
    final MemFiles files = data.meta.files();
    paths.forEach((path, tp) -> {
      if(files != null) {
        files.delete(path);
      } else {
        final IOFile file = new IOFile(path);
        file.delete();
        file.parent().deleteEmpty(data.meta.dir(tp));
      }
    });
  }

  @Override
  public void merge(final Update update) {
    paths.putAll(((DBDelete) update).paths);
    size += update.size();
  }

  @Override
  public int size() {
    return size;
  }
}
