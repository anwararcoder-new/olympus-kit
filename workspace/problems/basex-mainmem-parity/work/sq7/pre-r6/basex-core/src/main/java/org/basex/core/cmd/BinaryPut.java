package org.basex.core.cmd;

import static org.basex.core.Text.*;

import java.io.*;

import org.basex.core.*;
import org.basex.core.parse.*;
import org.basex.core.parse.Commands.*;
import org.basex.core.users.*;
import org.basex.data.*;
import org.basex.index.resource.*;
import org.basex.io.*;
import org.basex.io.in.*;
import org.basex.io.out.*;
import org.basex.query.*;
import org.basex.query.up.atomic.*;
import org.basex.util.*;
import org.basex.util.list.*;
import org.xml.sax.*;

/**
 * Evaluates the 'binary put' command and stores binary resources in the database.
 *
 * @author BaseX Team, BSD License
 * @author Christian Gruen
 */
public final class BinaryPut extends ACreate {
  /**
   * Constructor, specifying a target path.
   * The input needs to be set via {@link #setInput(InputStream)}.
   * @param path target path
   */
  public BinaryPut(final String path) {
    this(path, null);
  }

  /**
   * Constructor, specifying a target path and an input.
   * @param path target path (can be {@code null})
   * @param input input file
   */
  public BinaryPut(final String path, final String input) {
    super(Perm.WRITE, true, path == null ? "" : path, input);
  }

  @Override
  protected boolean run() {
    String path = MetaData.normPath(args[0]);
    if(path == null) return error(PATH_INVALID_X, args[0]);

    if(in == null) {
      final IO io = IO.get(args[1]);
      if(denied(io)) return error(PERM_REQUIRED_X, Perm.ADMIN);
      if(!io.exists() || io.isDir()) return error(RES_NOT_FOUND_X, io);
      in = io.inputSource();
      // set/add name of document
      if((path.isEmpty() || Strings.endsWith(path, '/')) && !(io instanceof IOContent)) {
        path += io.name();
      }
    }

    // ensure that the name is not empty and contains no trailing dots
    final Data data = context.data();
    if(path.isEmpty()) return error(PATH_INVALID_X, args[0]);

    final String pth = path;
    return update(data, () -> put(data, pth));
  }

  /**
   * Puts a binary resource in the specified database.
   * @param data database
   * @param path target path
   * @return success flag
   * @throws IOException I/O exception
   */
  private boolean put(final Data data, final String path) throws IOException {
    if(data.resources.isDir(path, ResourceType.BINARY)) return error(PATH_IS_DIR_X, path);

    final IntList docs = data.resources.docsAt(path);
    if(options.get(MainOptions.REPLACE) || docs.isEmpty() && data.resources.files(path) == 0) {
      // delete XML documents
      final AtomicUpdateCache auc = new AtomicUpdateCache(data);
      for(final int pre : docs.toArray()) auc.addDelete(pre);
      auc.execute(false);

      final ResourceFiles files = data.resources.files();
      put(in, files, files.path(path, ResourceType.BINARY));
      data.resources.delete(path, ResourceType.VALUE);
    }
    return info(QUERY_EXECUTED_X_X, "", jc().performance);
  }

  /**
   * Writes the specified source to a file, replacing a directory with the same name.
   * @param in input source
   * @param files resource files of the database
   * @param path path to the target file
   * @throws IOException I/O exception
   */
  public static void put(final InputSource in, final ResourceFiles files, final String path)
      throws IOException {
    try {
      files.write(path, out -> {
        final PrintOutput po = PrintOutput.get(out);
        put(in, po);
        po.flush();
      });
    } catch(final QueryException ex) {
      throw new BaseXException(ex);
    }
  }

  /**
   * Writes the specified source to the specified output.
   * @param in input source
   * @param po output
   * @throws IOException I/O exception
   */
  private static void put(final InputSource in, final PrintOutput po) throws IOException {
    final Reader r = in.getCharacterStream();
    final InputStream is = in.getByteStream();
    final String id = in.getSystemId();
    if(r != null) {
      for(int c; (c = r.read()) != -1;) po.print(c);
    } else if(is != null) {
      is.transferTo(po);
    } else if(id != null) {
      try(BufferInput bi = BufferInput.get(IO.get(id))) {
        bi.transferTo(po);
      }
    }
  }

  @Override
  public void build(final CmdBuilder cb) {
    cb.init(Cmd.BINARY + " " + CmdBinary.PUT).arg(S_TO, 0).add(1);
  }
}
