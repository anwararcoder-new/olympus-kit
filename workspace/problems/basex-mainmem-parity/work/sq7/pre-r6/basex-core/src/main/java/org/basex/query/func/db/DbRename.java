package org.basex.query.func.db;

import static org.basex.query.QueryError.*;
import static org.basex.util.Token.*;

import org.basex.core.cmd.*;
import org.basex.data.*;
import org.basex.index.resource.*;
import org.basex.io.*;
import org.basex.query.*;
import org.basex.query.up.*;
import org.basex.query.up.primitives.db.*;
import org.basex.query.up.primitives.node.*;
import org.basex.query.value.*;
import org.basex.query.value.seq.*;
import org.basex.util.*;
import org.basex.util.list.*;

/**
 * Function implementation.
 *
 * @author BaseX Team, BSD License
 * @author Christian Gruen
 */
public final class DbRename extends DbAccessFn {
  @Override
  public Value value(final QueryContext qc) throws QueryException {
    final Data data = toData(qc);
    final String source = toDbPath(arg(1), qc), target = toDbPath(arg(2), qc);

    if(!IO.equals(source, target)) {
      // rename XML resources
      final Updates updates = qc.updates();
      final IntList docs = data.resources.docs(source);
      final int ds = docs.size();
      for(int d = 0; d < ds; d++) {
        final int pre = docs.get(d);
        final String trg = Rename.target(data, pre, source, target);
        if(trg.isEmpty() || Strings.endsWith(trg, '/')) throw DB_PATH_X.get(info, trg);
        updates.add(new ReplaceValue(pre, data, info, token(trg)), qc);
      }
      // rename file resources
      final ResourceFiles files = data.resources.files();
      for(final ResourceType type : Resources.BINARIES) {
        final String src = files.path(source, type);
        if(files.exists(src)) {
          rename(data, files, src, files.target(target, type), qc);
          updates.add(new DBDelete(data, source, type, info), qc);
        }
      }
    }
    return Empty.VALUE;
  }

  /**
   * Recursively creates rename operations for binary files.
   * @param data data reference
   * @param files resource files
   * @param src source path
   * @param trg target path
   * @param qc query context
   * @throws QueryException query exception
   */
  private void rename(final Data data, final ResourceFiles files, final String src,
      final String trg, final QueryContext qc) throws QueryException {

    if(files.isDir(src)) {
      // dir → file? error
      if(files.exists(trg) && !files.isDir(trg)) throw DB_PATH_X.get(info, src);
      // rename children
      final StringList names = new StringList();
      files.children(src, (name, dir, size, time) -> names.add(name));
      for(final String name : names) {
        rename(data, files, files.child(src, name), files.child(trg, name), qc);
      }
    } else if(files.exists(src)) {
      // file → dir? error
      if(files.isDir(trg)) throw DB_PATH_X.get(info, src);
      qc.updates().add(new DBRename(data, src, trg, info), qc);
    }
  }
}
