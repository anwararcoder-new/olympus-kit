package org.basex.core;

import java.util.*;
import java.util.List;

import org.basex.*;
import org.basex.core.cmd.*;
import org.basex.core.cmd.Set;
import org.junit.jupiter.api.Test;

/** Disposable probe: storing a resource's own contents back to its path. */
public final class SelfPutProbeef072fTest extends SandboxTest {
  private static String q(final String query) {
    try { return query + " -> " + new XQuery(query).execute(context).trim().replaceAll("\\s+", " "); }
    catch(final Exception ex) { return query + " -> ERR " + ex.getMessage().replaceAll("\\s+", " ").trim(); }
  }
  private static String c(final Command cmd) {
    try { cmd.execute(context); return cmd + " -> ok"; }
    catch(final Exception ex) { return cmd + " -> ERR " + ex.getMessage().replaceAll("\\s+", " ").trim(); }
  }
  private static final String STATE = "string(db:get-binary('m', 'log.bin')), db:list-details('m', 'log.bin')/@size/string()";
  private static List<String> scenario(final boolean mem) {
    final List<String> out = new ArrayList<>();
    c(new Set(MainOptions.MAINMEM, mem));
    out.add(c(new CreateDB("m", "<a/>")));
    out.add(q("db:put-binary('m', xs:hexBinary('414243'), 'log.bin')"));
    out.add(q("db:put-binary('m', db:get-binary('m', 'log.bin'), 'log.bin')"));
    out.add(q(STATE));
    out.add(q("let $b := db:get-binary('m', 'log.bin') return db:put-binary('m', $b, 'log.bin')"));
    out.add(q(STATE));
    out.add(q("db:put-binary('m', xs:hexBinary('44'), 'd/x.bin'), db:put-binary('m', xs:hexBinary('45'), 'd/y.bin')"));
    out.add(q("for $p in db:list('m')[db:type('m', .) = 'binary'] return db:put-binary('m', db:get-binary('m', $p), $p)"));
    out.add(q("for $p in db:list('m')[db:type('m', .) = 'binary'] return $p || '=' || string(db:get-binary('m', $p))"));
    out.add(q("db:put-binary('m', bin:join((db:get-binary('m', 'log.bin'), xs:hexBinary('44'))), 'log.bin')"));
    out.add(q(STATE));
    out.add(q("db:put-value('m', (1, 'x'), 'v')"));
    out.add(q("db:put-value('m', db:get-value('m', 'v'), 'v')"));
    out.add(q("db:get-value('m', 'v') => string-join(',')"));
    if(!mem) {
      final String raw = context.soptions.dbPath("m").path() + "/raw/log.bin";
      out.add(c(new Open("m")));
      out.add("BINARY PUT from own file: " + c(new BinaryPut("log.bin", raw)).replace(raw, "<raw>/log.bin"));
      out.add(q(STATE));
      out.add(c(new Close()));
    }
    c(new DropDB("m"));
    c(new Set(MainOptions.MAINMEM, false));
    return out;
  }
  @Test public void probe() {
    System.out.println("== DISK");
    scenario(false).forEach(s -> System.out.println("  " + s));
    System.out.println("== MEM");
    scenario(true).forEach(s -> System.out.println("  " + s));
  }
}
