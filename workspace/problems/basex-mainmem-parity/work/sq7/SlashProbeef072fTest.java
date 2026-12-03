package org.basex.core;

import java.util.*;
import java.util.List;

import org.basex.*;
import org.basex.core.cmd.*;
import org.basex.core.cmd.Set;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.Test;

/** Disposable probe: trailing slashes on resource paths, disk vs main memory. */
public final class SlashProbeef072fTest extends SandboxTest {
  private static String run(final Command cmd) {
    try { return cmd + " -> " + cmd.execute(context).trim(); }
    catch(final Exception ex) { return cmd + " -> ERR " + ex.getMessage().trim(); }
  }
  private static String q(final String query) { return run(new XQuery(query)); }

  private static List<String> scenario(final boolean mem) {
    final List<String> out = new ArrayList<>();
    final String[][] cases = {
      { "db:put-binary('m', xs:hexBinary('42'), 'bd/b2'), db:put-binary('m', xs:hexBinary('43'), 'bd/sub/b3')",
        "Q:db:rename('m', 'bd/', 'nd')", "Q:map:keys(db:get-binary('m'))" },
      { "db:put-binary('m', xs:hexBinary('42'), 'bd/b2'), db:put-binary('m', xs:hexBinary('43'), 'bd/sub/b3')",
        "Q:db:rename('m', 'bd/', 'bd')", "Q:map:keys(db:get-binary('m'))" },
      { "db:put-binary('m', xs:hexBinary('42'), 'cd/b2'), db:put-binary('m', xs:hexBinary('43'), 'cd/sub/b3')",
        "C:cd/ cd", "Q:map:keys(db:get-binary('m'))" },
      { "db:put-binary('m', xs:hexBinary('41'), 'x/bin.txt')",
        "Q:db:exists('m', 'x/bin.txt/'), db:type('m', 'x/bin.txt/')", "Q:db:get-binary('m', 'x/bin.txt/')",
        "B:x/bin.txt/", "D:x/bin.txt/", "Q:map:keys(db:get-binary('m'))" },
      { "db:put-value('m', 1 to 3, 'v/a'), db:put-value('m', 4, 'v/sub/b')",
        "Q:db:exists('m', 'v/'), db:get-value('m', 'v/a/')", "Q:db:rename('m', 'v/', 'w')",
        "Q:for $k in map:keys(db:get-value('m')) order by $k return $k", "D:w/", "Q:map:keys(db:get-value('m'))" },
      { "db:put-binary('m', xs:hexBinary('41'), 'y/b'), db:put-binary('m', xs:hexBinary('42'), 'y/c')",
        "Q:db:dir('m', 'y/') ! string()", "C:DIR", "L:y/", "Q:db:list('m', 'y/')", "Q:db:delete('m', 'y/')",
        "Q:map:keys(db:get-binary('m'))" },
    };
    for(final String[] c : cases) {
      run(new Set(MainOptions.MAINMEM, mem));
      out.add("-- " + c[0]);
      run(new CreateDB("m"));
      run(new XQuery(c[0]));
      for(int i = 1; i < c.length; i++) {
        final String s = c[i], a = s.substring(2);
        out.add(switch(s.charAt(0)) {
          case 'Q' -> q(a);
          case 'C' -> a.equals("DIR") ? run(new Dir("y/")) : run(new Rename(a.split(" ")[0], a.split(" ")[1]));
          case 'B' -> run(new BinaryGet(a));
          case 'D' -> run(new Delete(a));
          case 'L' -> run(new org.basex.core.cmd.List("m", a));
          default -> s;
        });
      }
      run(new DropDB("m"));
    }
    run(new Set(MainOptions.MAINMEM, false));
    return out;
  }

  @Test public void probe() {
    final List<String> disk = scenario(false), mem = scenario(true);
    for(int i = 0; i < disk.size(); i++) {
      final String d = disk.get(i), m = mem.get(i);
      System.out.println((d.equals(m) ? "  same " : "  DIFF ") + d);
      if(!d.equals(m)) System.out.println("       mem: " + m);
    }
  }
}
