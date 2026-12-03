package org.basex.core;

import static org.junit.jupiter.api.Assertions.*;

import java.io.*;
import java.util.*;
import java.util.List;

import org.basex.*;
import org.basex.core.cmd.*;
import org.basex.core.cmd.Set;
import org.basex.io.*;
import org.basex.io.random.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.Test;

/** Disposable probe: block-wise MemFile and atomic resource writes. */
public final class BlockProbeef072fTest extends SandboxTest {
  @Test public void blocks() throws IOException {
    final Random rnd = new Random(7);
    final MemFile file = new MemFile();
    byte[] ref = new byte[0];
    for(int i = 0; i < 3000; i++) {
      final int op = rnd.nextInt(10);
      if(op < 6) {
        final long pos = rnd.nextInt(5_000_000);
        final byte[] src = new byte[rnd.nextInt(3_000_000)];
        rnd.nextBytes(src);
        file.write(pos, src, src.length);
        final int end = (int) pos + src.length;
        if(end > ref.length) ref = Arrays.copyOf(ref, end);
        System.arraycopy(src, 0, ref, (int) pos, src.length);
      } else if(op < 8) {
        final int len = rnd.nextInt(6_000_000);
        file.length(len);
        ref = Arrays.copyOf(ref, len);
      } else {
        if(ref.length == 0) continue;
        final int pos = rnd.nextInt(ref.length), len = rnd.nextInt(ref.length - pos + 1);
        final byte[] trg = new byte[len];
        file.read(pos, trg, len);
        assertArrayEquals(Arrays.copyOfRange(ref, pos, pos + len), trg, "read " + i);
      }
      assertEquals(ref.length, file.length());
    }
    assertArrayEquals(ref, file.read());
    final ByteArrayOutputStream bos = new ByteArrayOutputStream();
    file.inputStream().transferTo(bos);
    assertArrayEquals(ref, bos.toByteArray());
    assertThrows(EOFException.class, () -> file.read(file.length() - 1, new byte[2], 2));
    System.out.println("BLOCKS OK, final length " + ref.length);
  }

  private static String run(final Command cmd) {
    try { return cmd + " -> " + cmd.execute(context).trim(); }
    catch(final Exception ex) { return cmd + " -> ERR " + ex.getMessage().replaceAll("(?s)^.*?\\[", "[").trim(); }
  }

  private static List<String> scenario(final boolean mem, final String big, final String gone)
      throws IOException {
    final List<String> out = new ArrayList<>();
    run(new Set(MainOptions.MAINMEM, mem));
    run(new CreateDB("m"));
    out.add(run(new BinaryPut("big.bin", big)));
    out.add(run(new XQuery("db:list-details('m') ! string-join((string(), @size), ' ')")));
    out.add(run(new XQuery("deep-equal(db:get-binary('m', 'big.bin'), file:read-binary('" + big + "'))")));
    out.add(run(new XQuery("bin:length(db:get-binary('m', 'big.bin'))")));
    final String exp = sandbox().path() + "/exp" + mem;
    out.add(run(new Export(exp)).replace(exp, "EXP"));
    out.add("exported size " + new IOFile(exp, "big.bin").length());
    new IOFile(gone).write(new byte[3_000_000]);
    out.add(run(new XQuery("let $b := file:read-binary('" + gone + "') return " +
      "(file:delete('" + gone + "'), db:put-binary('m', $b, 'gone.bin'))")).replaceAll("'[^']*gone[^']*'", "'G'"));
    out.add(run(new XQuery("db:exists('m', 'gone.bin'), db:list('m')")));
    out.add(run(new XQuery("db:put-binary('m', db:get-binary('m', 'big.bin'), 'copy.bin')")));
    out.add(run(new XQuery("deep-equal(db:get-binary('m', 'copy.bin'), file:read-binary('" + big + "'))")));
    run(new DropDB("m"));
    run(new Set(MainOptions.MAINMEM, false));
    return out;
  }

  @Test public void parity() throws IOException {
    final IOFile big = new IOFile(sandbox(), "big-in.bin");
    final byte[] data = new byte[20_000_003];
    new Random(11).nextBytes(data);
    big.write(data);
    final String gone = sandbox().path() + "/gone.bin";
    final List<String> disk = scenario(false, big.path(), gone), mem = scenario(true, big.path(), gone);
    for(int i = 0; i < disk.size(); i++) {
      final String d = disk.get(i), m = mem.get(i);
      System.out.println((d.equals(m) ? "  same " : "  DIFF ") + d);
      if(!d.equals(m)) System.out.println("       mem: " + m);
    }
  }
}
