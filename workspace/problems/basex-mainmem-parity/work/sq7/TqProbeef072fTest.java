package org.basex.core;

import java.util.*;
import java.util.List;

import org.basex.*;
import org.basex.core.cmd.*;
import org.basex.core.cmd.Set;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.Test;

/** Disposable probe: Test Quality findings. */
public final class TqProbeef072fTest extends SandboxTest {
  private static String run(final Command cmd) {
    try { final String o = cmd.execute(context); return cmd + " -> ok [" + cmd.info().trim() + "] " + o.trim(); }
    catch(final Exception ex) { return cmd + " -> ERR " + ex.getMessage().replaceAll("\\s+", " ").trim(); }
  }
  private static List<String> scenario(final boolean mem) {
    final List<String> out = new ArrayList<>();
    run(new Set(MainOptions.MAINMEM, mem));
    out.add(run(new CreateDB("m", "<a>the lazy dogs</a>")));
    out.add(run(new XQuery("hash:md5('a')")));
    out.add(run(new XQuery("ft:search('m', 'dogs', { 'content': 'at start' })")));
    out.add(run(new XQuery("db:put-binary('m', xs:hexBinary('01'), 'b'), db:put-value('m', 1, 'v')")));
    out.add(run(new XQuery("db:add('m', xs:hexBinary('09'), 'b')")));
    out.add(run(new XQuery("db:add('m', 2, 'v')")));
    out.add(run(new XQuery("db:list-details('m') ! string-join((string(), @type), ' ')")));
    out.add(run(new XQuery("db:put-binary('m', xs:hexBinary('02'), 'd/x'), db:put-binary('m', xs:hexBinary('03'), 'd/y'), db:put-binary('m', xs:hexBinary('04'), 'd/s/z')")));
    out.add(run(new Delete("d")));
    out.add(run(new Rename("missing", "dir/sub")));
    out.add(run(new BinaryGet("missing")));
    out.add(run(new XQuery("xs:hexBinary('0102') = xs:hexBinary('0102'), xs:base64Binary('AQI=') = xs:hexBinary('0102')")));
    run(new DropDB("m"));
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
