package org.basex.core;

import java.util.*;
import java.util.List;

import org.basex.*;
import org.basex.core.cmd.*;
import org.basex.core.cmd.Set;
import org.basex.io.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.Test;

/** Disposable probe: TQ round 9 (resources stored more than one level below a binary). */
public final class TqR9Probeef072fTest extends SandboxTest {
  private static IOFile in;

  @BeforeAll public static void files() throws Exception {
    in = new IOFile(sandbox(), "probe9");
    new IOFile(in, "a.bin").write("AAA");
    new IOFile(in, "dir/c.txt").write("text");
    new IOFile(in, "dir/doc.xml").write("<doc/>");
    new IOFile(in, "dir/sub/d.bin").write("nested");
  }

  private static String p(final String name) { return new IOFile(in, name).path(); }
  private static String strip(final String s) {
    return s.replace(context.soptions.dbPath("m").path() + '/', "").replace(in.path(), "<in>")
      .replaceAll(" in [\\d.]+ ms", "").replaceAll("\\s+", " ").trim();
  }
  private static String q(final String query) {
    try { return query + " -> [" + strip(eval(query)) + "]"; }
    catch(final Exception ex) { return query + " -> ERR " + strip(String.valueOf(ex.getMessage())); }
  }
  private static String c(final Command cmd) {
    try { cmd.execute(context); return strip(cmd.toString()) + " -> ok " + strip(cmd.info()); }
    catch(final Exception ex) { return strip(cmd.toString()) + " -> ERR " + strip(String.valueOf(ex.getMessage())); }
  }
  private static final String RES = "db:list-details('m') ! string-join((string(), @type), ' ')";

  private static List<String> run(final boolean mem) {
    final List<String> out = new ArrayList<>();
    c(new Set(MainOptions.MAINMEM, mem));
    out.add(c(new CreateDB("m", "<a/>")));
    c(new Set(MainOptions.MAINMEM, false));
    out.add(c(new BinaryPut("b", p("a.bin"))));
    out.add(c(new BinaryPut("x/y", p("a.bin"))));
    out.add(c(new BinaryPut("y", p("a.bin"))));
    for(final String t : new String[] { "b/c", "b/c/d", "b/c/d/e", "b/c/d/e/f", "x/y/z", "x/y/z/w" }) {
      out.add(c(new BinaryPut(t, p("a.bin"))));
    }
    c(new Set(MainOptions.ADDRAW, true));
    out.add(c(new Add("y/", p("dir"))));
    out.add(c(new Add("y/z/", p("dir/sub"))));
    out.add(c(new Add("y/z/w/", p("dir/sub"))));
    out.add(c(new Add("b/", p("dir/sub"))));
    c(new Set(MainOptions.ADDRAW, false));
    c(new Set(MainOptions.PARSER, MainOptions.MainParser.RAW));
    out.add(c(new Add("b/x.txt", p("dir/c.txt"))));
    out.add(c(new Add("b/c/x.txt", p("dir/c.txt"))));
    c(new Set(MainOptions.PARSER, MainOptions.MainParser.XML));
    out.add(c(new Rename("x/y", "b/c/d")));
    out.add(q("db:put-binary('m', xs:hexBinary('01'), 'b/c/d')"));
    out.add(q(RES));
    c(new Close());
    return out;
  }

  @Test public void probe() {
    final List<String> disk = run(false), mem = run(true);
    for(int i = 0; i < Math.max(disk.size(), mem.size()); i++) {
      final String d = i < disk.size() ? disk.get(i) : "-", m = i < mem.size() ? mem.get(i) : "-";
      if(d.equals(m)) System.out.println("  same " + d);
      else System.out.println("  DIFF " + d + "\n       mem: " + m);
    }
    c(new DropDB("m"));
  }
}
