package org.basex.index.resource;

import java.io.*;

import org.basex.data.*;
import org.basex.io.*;
import org.basex.io.random.*;
import org.basex.query.*;
import org.basex.util.list.*;

/**
 * Files of the binary and value resources of a database: a directory on disk, or the files of a
 * main-memory database. Paths of files and directories are returned by {@link #path},
 * {@link #file}, {@link #root}, {@link #target} and {@link #child}, and passed on to the other
 * functions.
 *
 * @author BaseX Team, BSD License
 */
public abstract class ResourceFiles {
  /**
   * Returns the resource files of a database.
   * @param meta meta data
   * @return resource files
   */
  public static ResourceFiles get(final MetaData meta) {
    return meta.files() != null ? new MemResourceFiles(meta.files(), meta) :
      new DiskResourceFiles(meta.dir(ResourceType.BINARY).parent());
  }

  /**
   * Returns the resource files of a database on disk.
   * @param dbdir database directory
   * @return resource files
   */
  public static ResourceFiles get(final IOFile dbdir) {
    return new DiskResourceFiles(dbdir);
  }

  /**
   * Returns the resource files of a main-memory database.
   * @param files files of the database
   * @return resource files
   */
  public static ResourceFiles get(final MemFiles files) {
    return new MemResourceFiles(files, null);
  }

  /** Visitor for the children of a directory. */
  @FunctionalInterface
  public interface Visitor {
    /**
     * Visits a child.
     * @param name name of the child
     * @param dir directory flag
     * @param size size
     * @param time time of the last modification
     */
    void visit(String name, boolean dir, long size, long time);
  }

  /** Writer of the contents of a file. */
  @FunctionalInterface
  public interface Writer {
    /**
     * Writes the contents.
     * @param out output stream (will be closed by the caller)
     * @throws IOException I/O exception
     * @throws QueryException query exception
     */
    void write(OutputStream out) throws IOException, QueryException;
  }

  /**
   * Returns the directory of all resources of the specified type.
   * @param type resource type
   * @return path
   */
  public abstract String root(ResourceType type);

  /**
   * Returns the path to the directory with the specified database path, if it exists, or to the
   * file of the resource.
   * @param path database path
   * @param type resource type
   * @return path
   */
  public abstract String path(String path, ResourceType type);

  /**
   * Returns the path to the file of a resource.
   * @param path database path
   * @param type resource type
   * @return path
   */
  public abstract String file(String path, ResourceType type);

  /**
   * Returns the path that results from appending a database path to the directory of a type.
   * @param path database path
   * @param type resource type
   * @return path
   */
  public abstract String target(String path, ResourceType type);

  /**
   * Returns the path to a child of a directory.
   * @param dir path to the directory
   * @param name name or relative path of the child
   * @return path
   */
  public abstract String child(String dir, String name);

  /**
   * Checks if a file or directory exists.
   * @param path path
   * @return result of check
   */
  public abstract boolean exists(String path);

  /**
   * Checks if a directory exists.
   * @param path path
   * @return result of check
   */
  public abstract boolean isDir(String path);

  /**
   * Checks if a file exists.
   * @param path path
   * @return result of check
   */
  public final boolean isFile(final String path) {
    return exists(path) && !isDir(path);
  }

  /**
   * Returns the size of a file.
   * @param path path
   * @return size ({@code 0} if the file does not exist)
   */
  public abstract long length(String path);

  /**
   * Returns the time of the last modification of a file.
   * @param path path
   * @return time in milliseconds
   */
  public abstract long time(String path);

  /**
   * Returns the number of files at the specified path.
   * @param path path to a file or directory
   * @return number of files
   */
  public abstract int files(String path);

  /**
   * Visits the children of a directory.
   * @param dir path to the directory
   * @param visitor visitor
   */
  public abstract void children(String dir, Visitor visitor);

  /**
   * Returns the relative paths of all files below a directory.
   * @param dir path to the directory
   * @return paths
   */
  public abstract StringList descendants(String dir);

  /**
   * Returns a reference to the contents of a file.
   * @param path path
   * @param name database path of the resource
   * @return reference
   */
  public abstract IO io(String path, String name);

  /**
   * Creates or replaces a file, and replaces a directory with the same path.
   * @param path path
   * @param writer writer of the contents
   * @throws IOException I/O exception
   * @throws QueryException query exception
   */
  public abstract void write(String path, Writer writer) throws IOException, QueryException;

  /**
   * Creates a directory and its parents.
   * @param dir path to the directory
   */
  public abstract void md(String dir);

  /**
   * Moves a file or directory. Nothing happens if source and target are the same.
   * @param source source path
   * @param target target path
   * @param replace replace an existing target
   * @throws IOException I/O exception, or if the target exists and is not replaced
   */
  public abstract void move(String source, String target, boolean replace) throws IOException;

  /**
   * Moves a file of another instance to this instance.
   * @param files resource files of the source
   * @param source source path
   * @param target target path
   * @throws IOException I/O exception
   */
  public abstract void move(ResourceFiles files, String source, String target) throws IOException;

  /**
   * Deletes a file or directory.
   * @param path path
   */
  public abstract void delete(String path);

  /**
   * Deletes the parent directories of a deleted or moved file or directory that have been
   * emptied.
   * @param path path
   * @param type resource type
   */
  public abstract void discard(String path, ResourceType type);
}
