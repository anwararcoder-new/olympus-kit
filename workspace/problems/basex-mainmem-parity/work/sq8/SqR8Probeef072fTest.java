package org.basex.core;

import java.util.*;
import java.util.List;

import org.basex.*;
import org.basex.core.cmd.*;
import org.basex.core.cmd.Set;
import org.basex.io.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.Test;

/** Disposable probe: SQ round 8 (raw files of added directories in main-memory databases). */
public final class SqR8Probeef072fTest extends SandboxTest {
  private static String dir, file;

  @BeforeAll public static void files() throws Exception {
    final IOFile d = new IOFile(sandbox(), "probe8/dir");
    d.md();
    new IOFile(d, "r.bin").write("NEW");
    new IOFile(d, "d.xml").write("<d/>");
    dir = d.path();
    file = new IOFile(d, "r.bin").path();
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
  private static final String RES = "db:list-details('m') ! string-join((string(), @type), ' ')";
  private static final String BIN = "let $m := db:get-binary('m') return sort(map:keys($m)) ! " +
    "(. || '=' || string(xs:hexBinary($m(.))))";
  private static String add(final String fn, final String opts) {
    return "db:" + fn + "('m', '" + dir + "', 'x/', " + opts + ")";
  }

  private static List<String> run(final boolean mem, final int s) {
    final List<String> out = new ArrayList<>();
    c(new Set(MainOptions.MAINMEM, mem));
    out.add(c(new CreateDB("m", "<a/>")));
    c(new Set(MainOptions.MAINMEM, false));
    final String raw = "{ 'addraw': true() }";
    switch(s) {
      case 1 -> {
        out.add(q("db:put-binary('m', xs:hexBinary('4F4C44'), 'x/r.bin')"));
        out.add(q(add("add", raw)));
      }
      case 2 -> {
        out.add(q(add("add", raw)));
        out.add(q(add("add", raw)));
      }
      case 3 -> out.add(q(add("add", raw) + ", " + add("add", raw)));
      case 4 -> {
        out.add(q("db:put-binary('m', xs:hexBinary('4F4C44'), 'x/r.bin')"));
        out.add(q("db:add('m', ('" + dir + "', xs:hexBinary('01')), ('x/', 'y.bin'), " + raw + ")"));
      }
      case 5 -> {
        out.add(q("db:add('m', <old/>, 'x/old.xml'), " +
          "db:put-binary('m', xs:hexBinary('4F4C44'), 'x/r.bin')"));
        out.add(q(add("put", raw)));
      }
      case 6 -> {
        out.add(q("db:put-binary('m', xs:hexBinary('4F4C44'), 'x/r.bin')"));
        out.add(q(add("put", raw)));
      }
      case 7 -> {
        out.add(q("db:put-binary('m', xs:hexBinary('4F4C44'), 'x/r.bin')"));
        c(new Set(MainOptions.ADDRAW, true));
        out.add(c(new Add("x/", dir)));
        c(new Set(MainOptions.ADDRAW, false));
      }
      case 8 -> {
        out.add(q("db:put-binary('m', xs:hexBinary('01'), 'x/r.bin/z')"));
        out.add(q(add("add", raw)));
      }
      case 9 -> {
        out.add(q("db:put-binary('m', xs:hexBinary('01'), 'x')"));
        out.add(q(add("add", raw)));
      }
      case 10 -> {
        out.add(q("db:put-binary('m', xs:hexBinary('4F4C44'), 'x/r.bin')"));
        out.add(q(add("add", "{ 'parser': 'raw' }")));
      }
      case 11 -> {
        out.add(q("db:put-binary('m', xs:hexBinary('4F4C44'), 'x/r.bin')"));
        out.add(q("db:add('m', '" + file + "', 'x/r.bin', " + raw + ")"));
      }
      case 12 -> {
        out.add(q("db:put-binary('m', xs:hexBinary('4F4C44'), 'x/r.bin')"));
        out.add(q("db:put-value('m', 1, 'x/r.bin')"));
        out.add(q(add("add", raw)));
      }
      default -> { }
    }
    out.add(q(RES));
    out.add(q(BIN));
    c(new Close());
    return out;
  }

  @Test public void probe() {
    final String[] names = { "", "reported: raw file onto binary", "same raw dir twice",
      "twice in one query", "mixed: raw dir + binary input", "db:put dir over docs (ReplaceDoc)",
      "db:put dir, no docs below", "ADD command ADDRAW", "raw onto binary dir",
      "raw below binary file", "parser raw onto binary", "single raw file onto binary",
      "raw onto binary + value" };
    for(int s = 1; s < names.length; s++) {
      final List<String> disk = run(false, s), mem = run(true, s);
      System.out.println("== S" + s + " " + names[s]);
      for(int i = 0; i < Math.max(disk.size(), mem.size()); i++) {
        final String d = i < disk.size() ? disk.get(i) : "-", m = i < mem.size() ? mem.get(i) : "-";
        if(d.equals(m)) System.out.println("  same " + d);
        else System.out.println("  DIFF " + d + "\n       mem: " + m);
      }
    }
    c(new DropDB("m"));
  }
}
