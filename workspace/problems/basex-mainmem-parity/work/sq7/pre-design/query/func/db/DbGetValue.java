package org.basex.query.func.db;

import static org.basex.query.QueryError.*;

import java.io.*;

import org.basex.core.*;
import org.basex.data.*;
import org.basex.index.resource.*;
import org.basex.io.*;
import org.basex.io.random.*;
import org.basex.io.in.DataInput;
import org.basex.query.*;
import org.basex.query.expr.*;
import org.basex.query.value.*;
import org.basex.query.value.map.*;
import org.basex.query.value.type.*;

/**
 * Function implementation.
 *
 * @author BaseX Team, BSD License
 * @author Christian Gruen
 */
public class DbGetValue extends DbAccessFn {
  @Override
  public Value value(final QueryContext qc) throws QueryException {
    return value(ResourceType.VALUE, qc);
  }

  /**
   * Returns a single resource or a map with all resources of the specified type.
   * @param type resource type
   * @param qc query context
   * @return value
   * @throws QueryException query exception
   */
  final Value value(final ResourceType type, final QueryContext qc) throws QueryException {
    final Data data = toData(qc);
    final String path = toDbPathOrNull(arg(1), qc);

    try {
      if(path != null) {
        final IO bin = data.resources.io(path, type);
        if(bin == null) throw WHICHRES_X.get(info, path);
        return resource(bin, qc);
      }

      final MapBuilder mb = new MapBuilder();
      final MemFiles files = data.meta.files();
      final IOFile bin = data.meta.dir(type);
      for(final String pth : data.resources.paths("", type)) {
        final IO io = files != null ? new IOMem(files.get(type.filePath(pth)), pth) :
          type.filePath(bin, pth);
        mb.put(pth, resource(io, qc));
      }
      return mb.map();
    } catch(final IOException ex) {
      throw IOERR_X.get(info, ex);
    }
  }

  /**
   * Returns a single resource.
   * @param path path to resource
   * @param qc query context
   * @return resource
   * @throws IOException I/O exception
   * @throws QueryException query exception
   */
  Value resource(final IO path, final QueryContext qc) throws IOException, QueryException {
    try(DataInput in = new DataInput(path)) {
      return Stores.read(in, qc, info);
    }
  }

  @Override
  protected Expr opt(final CompileContext cc) throws QueryException {
    if(!defined(1)) {
      exprType.assign(Types.STRING_ITEM_SEQ_MAP.seqType());
    }
    return this;
  }
}
