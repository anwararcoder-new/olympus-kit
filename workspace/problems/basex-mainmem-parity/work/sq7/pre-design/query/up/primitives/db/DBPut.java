package org.basex.query.up.primitives.db;

import static org.basex.query.QueryError.*;
import static org.basex.util.Token.*;

import java.io.*;

import org.basex.core.*;
import org.basex.data.*;
import org.basex.index.resource.*;
import org.basex.io.random.*;
import org.basex.io.out.DataOutput;
import org.basex.query.*;
import org.basex.query.func.*;
import org.basex.query.up.primitives.*;
import org.basex.query.value.*;
import org.basex.util.*;
import org.basex.util.hash.*;

/**
 * Update primitive for the {@link Function#_DB_PUT_VALUE} function.
 *
 * @author BaseX Team, BSD License
 * @author Christian Gruen
 */
public final class DBPut extends DBUpdate {
  /** Values to be stored. */
  private final TokenObjectMap<Value> paths = new TokenObjectMap<>();

  /**
   * Constructor.
   * @param data data
   * @param value value to be stored
   * @param path target path
   * @param info input info (can be {@code null})
   */
  public DBPut(final Data data, final Value value, final String path, final InputInfo info) {
    super(UpdateType.DBPUT, data, info);
    paths.put(token(path), value);
  }

  @Override
  public void apply() throws QueryException {
    final MemFiles files = data.meta.files();
    for(final byte[] path : paths) {
      final String pth = string(path);
      if(data.resources.isDir(pth, ResourceType.VALUE)) throw DB_PATH_DIR_X.get(info, path);
      try {
        if(files != null) {
          // the resource is only added if the value has been completely written
          final MemFile file = new MemFile();
          try(DataOutput out = new DataOutput(file.outputStream())) {
            Stores.write(out, paths.get(path), info);
          }
          files.put(ResourceType.VALUE.filePath(pth), file);
        } else {
          try(DataOutput out = new DataOutput(data.meta.file(pth, ResourceType.VALUE))) {
            Stores.write(out, paths.get(path), info);
          }
        }
      } catch(final IOException ex) {
        throw UPDBPUT_X.get(info, path).cause(ex);
      }
    }
  }

  @Override
  public void merge(final Update update) throws QueryException {
    final TokenObjectMap<Value> put = ((DBPut) update).paths;
    for(final byte[] path : put) {
      if(paths.contains(path)) throw DB_CONFLICT5_X.get(info, path);
      paths.put(path, put.get(path));
    }
  }

  @Override
  public int size() {
    return paths.size();
  }
}
