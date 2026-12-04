package org.basex.core;

import java.util.*;
import java.util.List;

import org.basex.*;
import org.basex.core.cmd.*;
import org.basex.core.cmd.Set;
import org.basex.io.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.Test;

/** Disposable probe: TQ round 7 (rename onto/below binaries, modification dates). */
public final class TqR7Probeef072fTest extends SandboxTest {
  private static String a, b;

  @BeforeAll public static void files() throws Exception {
    final IOFile dir = new IOFile(sandbox(), "probe-in");
    dir.md();
    final IOFile fa = new IOFile(dir, "a.bin"), fb = new IOFile(dir, "b.txt");
    fa.write("AAA");
    fb.write("BBB");
    a = fa.path();
    b = fb.path();
  }

  private static String q(final String query) {
    try { return query + " -> [" + eval(query).trim().replaceAll("\\s+", " ") + "]"; }
    catch(final Exception ex) { return query + " -> ERR " + String.valueOf(ex.getMessage())
      .replaceAll("\\s+", " ").replaceAll("/\\S*/", "<dir>/").trim(); }
  }
  private static String c(final Command cmd) {
    try { cmd.execute(context); return cmd + " -> ok " + cmd.info().replaceAll(" in [\\d.]+ ms", "")
      .replaceAll("\\s+", " ").trim(); }
    catch(final Exception ex) { return cmd + " -> ERR " + String.valueOf(ex.getMessage())
      .replaceAll("\\s+", " ").trim(); }
  }
  private static final String RES = "db:list-details('m') ! string-join((string(), @type, " +
    "@size[../@type != 'value']), ' ')";
  private static final String BIN = "let $m := db:get-binary('m') return sort(map:keys($m)) ! " +
    "(. || '=' || string($m(.)))";
  private static final String VAL = "let $m := db:get-value('m') return sort(map:keys($m)) ! " +
    "(. || '=' || serialize($m(.)))";

  private static List<String> renames(final boolean mem) {
    final List<String> out = new ArrayList<>();
    c(new Set(MainOptions.MAINMEM, mem));
    out.add(c(new CreateDB("m", "<a/>")));
    out.add(c(new BinaryPut("x.bin", a)));
    out.add(c(new BinaryPut("y.bin", b)));
    out.add(c(new Rename("x.bin", "y.bin")));
    out.add(q(RES));
    out.add(q(BIN));
    out.add(q("db:rename('m', 'x.bin', 'y.bin')"));
    out.add(q(RES));
    out.add(q(BIN));
    out.add(q("db:put-binary('m', xs:hexBinary('01'), 'b'), db:put-binary('m', " +
      "xs:hexBinary('02'), 'dir/x'), db:put-value('m', 2, 'vdir/x'), db:put-value('m', 3, 'v')"));
    out.add(c(new Rename("dir/x", "b/y")));
    out.add(q("db:rename('m', 'dir/x', 'b/z')"));
    out.add(c(new Rename("vdir/x", "b/y")));
    out.add(q("db:rename('m', 'vdir/x', 'b/z')"));
    out.add(c(new Rename("dir", "b/d")));
    out.add(q("db:rename('m', 'dir', 'b/e')"));
    out.add(q(RES));
    out.add(q(BIN));
    out.add(q(VAL));
    out.add(c(new DropDB("m")));
    c(new Set(MainOptions.MAINMEM, false));
    return out;
  }

  private static List<String> dates(final boolean mem) throws Exception {
    final List<String> out = new ArrayList<>();
    c(new Set(MainOptions.MAINMEM, mem));
    c(new CreateDB("m", "<a/>"));
    for(int i = 0; i < 2; i++) {
      final long before = System.currentTimeMillis();
      eval("db:put-binary('m', xs:hexBinary('0" + i + "'), 'dir/c.bin'), " +
        "db:put-value('m', " + i + ", 'dir/v')");
      final long after = System.currentTimeMillis();
      final String q = "(db:list-details('m', 'dir/c.bin'), db:list-details('m', 'dir/v'), " +
        "db:dir('m', 'dir')) ! (name() || ':' || string() || '=' || " +
        "convert:dateTime-to-integer(xs:dateTime(@modified-date)))";
      final StringBuilder sb = new StringBuilder("round " + i + " [" + before + ", " + after + "]");
      for(final String entry : eval(q).trim().split("\\s+")) {
        final long t = Long.parseLong(entry.replaceAll(".*=", ""));
        sb.append("\n    ").append(entry).append("  offset-to-before=").append(t - before)
          .append(" offset-to-after=").append(t - after);
      }
      out.add(sb.toString());
      out.add(c(new Dir("dir")) + " | output: " + new Dir("dir").execute(context)
        .replaceAll("\\s+", " "));
      Thread.sleep(1100);
    }
    c(new DropDB("m"));
    c(new Set(MainOptions.MAINMEM, false));
    return out;
  }

  @Test public void probe() throws Exception {
    final List<String> disk = renames(false), mem = renames(true);
    System.out.println("== RENAMES");
    for(int i = 0; i < Math.max(disk.size(), mem.size()); i++) {
      final String d = i < disk.size() ? disk.get(i) : "-", m = i < mem.size() ? mem.get(i) : "-";
      System.out.println((d.equals(m) ? "  same " : "  DIFF ") + d);
      if(!d.equals(m)) System.out.println("       mem: " + m);
    }
    for(final boolean m : new boolean[] { false, true }) {
      System.out.println("== DATES mainmem=" + m);
      for(final String line : dates(m)) System.out.println("  " + line);
    }
  }
}
