package org.basex.core;

import java.util.*;
import java.util.List;

import org.basex.*;
import org.basex.core.cmd.*;
import org.basex.core.cmd.Set;
import org.junit.jupiter.api.Test;

/** Disposable probe: thesaurus databases in main memory. */
public final class ThesProbeef072fTest extends SandboxTest {
  private static final String THES = "<thesaurus xmlns='http://www.w3.org/2007/xqftts/thesaurus'>" +
    "<entry><term>car</term><synonym><term>automobile</term><relationship>UF</relationship></synonym></entry>" +
    "<entry><term>café</term><synonym><term>coffee</term><relationship>UF</relationship></synonym></entry>" +
    "</thesaurus>";
  private static String q(final String query) {
    try { return query + " -> [" + new XQuery(query).execute(context).trim().replaceAll("\\s+", " ") + "]"; }
    catch(final Exception ex) { return query + " -> ERR " + ex.getMessage().replaceAll("\\s+", " ")
      .replaceAll("/\\S*/", "<dir>/").trim(); }
  }
  private static String c(final Command cmd) {
    try { cmd.execute(context); return cmd + " -> ok"; }
    catch(final Exception ex) { return cmd + " -> ERR " + ex.getMessage().replaceAll("\\s+", " ").trim(); }
  }
  private static List<String> scenario(final boolean mem, final boolean dc) {
    final List<String> out = new ArrayList<>();
    c(new Set(MainOptions.MAINMEM, mem));
    c(new Set(MainOptions.DIACRITICS, dc));
    out.add(c(new CreateDB("m", THES)));
    c(new Set(MainOptions.DIACRITICS, false));
    out.add(q("<x>automobile</x>[text() contains text 'car' using thesaurus at 'm'] ! string()"));
    out.add(q("<x>coffee</x>[text() contains text 'cafe' using thesaurus at 'm'] ! string()"));
    out.add(q("ft:thesaurus(db:get('m'), 'car')"));
    out.add(q("ft:thesaurus(db:get('m'), 'cafe')"));
    out.add(c(new DropDB("m")));
    c(new Set(MainOptions.MAINMEM, false));
    return out;
  }
  @Test public void probe() {
    for(final boolean dc : new boolean[] { false, true }) {
      final List<String> disk = scenario(false, dc), mem = scenario(true, dc);
      System.out.println("== DIACRITICS " + dc);
      for(int i = 0; i < disk.size(); i++) {
        final String d = disk.get(i), m = mem.get(i);
        System.out.println((d.equals(m) ? "  same " : "  DIFF ") + d);
        if(!d.equals(m)) System.out.println("       mem: " + m);
      }
    }
  }
}
