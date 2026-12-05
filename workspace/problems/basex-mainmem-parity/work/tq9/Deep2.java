import java.nio.file.*;

public class Deep2 {
  public static void main(String[] args) throws Exception {
    Path root = Files.createTempDirectory(Paths.get(args[0]), "deep");
    Files.createDirectories(root.resolve("x")); Files.writeString(root.resolve("x/y"), "x");
    for(String t : new String[] { "x/y/z", "x/y/z/w", "x/y/z/w/v", "x/y/z/w/v/u" }) {
      Path parent = root.resolve(t).getParent();
      try {
        Files.createDirectories(parent);
        System.out.println(t + " -> created?!");
      } catch(Exception ex) {
        System.out.println(t + " -> " + ex.getClass().getSimpleName() + ": " +
          ex.getMessage().replace(root + "/", ""));
      }
    }
    Files.delete(root.resolve("x/y")); Files.delete(root.resolve("x"));
    Files.delete(root);
  }
}
