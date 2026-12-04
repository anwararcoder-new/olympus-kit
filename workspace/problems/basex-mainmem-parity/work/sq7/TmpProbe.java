import java.io.File;
import java.nio.file.*;

public class TmpProbe {
  public static void main(String[] args) throws Exception {
    Path priv = Files.createTempDirectory(Path.of(args[0]), "priv");
    String old = System.getProperty("java.io.tmpdir");
    System.setProperty("java.io.tmpdir", priv.toString());
    File f = File.createTempFile("xxx", ".tmp");
    Path p = Files.createTempFile("y", ".tmp");
    System.out.println("java " + Runtime.version() + ": tmpdir at start " + old + ", set at runtime to the private dir");
    System.out.println("  File.createTempFile  -> " + (f.getParent().equals(priv.toString()) ? "private dir" : f.getParent()));
    System.out.println("  Files.createTempFile -> " + (p.getParent().equals(priv) ? "private dir" : p.getParent()));
    f.delete(); Files.delete(p); Files.delete(priv);
  }
}
