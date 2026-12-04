package org.basex.core;

import org.basex.*;
import org.basex.core.cmd.*;
import org.basex.core.cmd.Set;
import org.basex.data.*;
import org.junit.jupiter.api.Test;

/** Disposable probe: SQ round 7 (reading a missing file of a database). */
public final class SqR7Probeef072fTest extends SandboxTest {
  private static String attempt(final String label, final Run run) {
    try {
      run.run();
      return label + " -> no error";
    } catch(final Throwable th) {
      return label + " -> " + th.getClass().getName() + ": " + th.getMessage();
    }
  }

  @FunctionalInterface private interface Run { void run() throws Exception; }

  @Test public void probe() throws Exception {
    for(final boolean mem : new boolean[] { false, true }) {
      execute(new Set(MainOptions.MAINMEM, mem));
      execute(new CreateDB("m", "<a/>"));
      final DataFiles files = context.data().meta.files();
      final String missing = files.child(files.root(), "missing.basex");
      System.out.println("== mainmem=" + mem + " " + files.getClass().getSimpleName());
      System.out.println("  " + attempt("io", () -> files.io(missing, "missing")));
      System.out.println("  " + attempt("io.read", () -> files.io(missing, "missing").read()));
      System.out.println("  " + attempt("input", () -> files.input(missing).close()));
      System.out.println("  " + attempt("read", () -> files.read(missing)));
      execute(new DropDB("m"));
      execute(new Set(MainOptions.MAINMEM, false));
    }
  }
}
