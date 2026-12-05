import java.nio.file.*;

public class Deep {
  public static void main(String[] args) throws Exception {
    Path root = Files.createTempDirectory(Paths.get(args[0]), "deep");
    Files.writeString(root.resolve("b"), "x");
    for(String t : new String[] { "b/c", "b/c/d", "b/c/d/e", "b/c/d/e/f", "b/c/d/e/f/g" }) {
      Path parent = root.resolve(t).getParent();
      try {
        Files.createDirectories(parent);
        System.out.println(t + " -> created?!");
      } catch(Exception ex) {
        System.out.println(t + " -> " + ex.getClass().getSimpleName() + ": " +
          ex.getMessage().replace(root + "/", ""));
      }
    }
    Files.delete(root.resolve("b"));
    Files.delete(root);
  }
}
