package org.basex.index.resource;

import org.basex.io.*;
import org.basex.util.*;
import org.basex.util.http.*;

/**
 * Database resource type.
 *
 * @author BaseX Team, BSD License
 * @author Christian Gruen
 */
public enum ResourceType {
  /** XML document. */
  XML {
    @Override
    public String dirName() {
      return null;
    }

    @Override
    public MediaType contentType(final String path) {
      final MediaType ct = MediaType.get(path);
      return !ct.isXml() ? MediaType.APPLICATION_XML : ct;
    }
  },

  /** Binary resource. */
  BINARY {
    @Override
    public String dirName() {
      return "raw";
    }

    @Override
    public MediaType contentType(final String path) {
      return MediaType.get(path);
    }
  },

  /** Value resource. */
  VALUE {
    @Override
    public String dirName() {
      return "values";
    }

    @Override
    public MediaType contentType(final String path) {
      return MediaType.get(path);
    }

    @Override
    public String dbPath(final String path) {
      return path.substring(0, path.length() - IO.BASEXSUFFIX.length());
    }

    @Override
    public String fileName(final String path) {
      return path + IO.BASEXSUFFIX;
    }
  };

  /**
   * Returns the name of the directory in which resources are stored.
   * @return name, or {@code null} for XML documents
   */
  public abstract String dirName();

  /**
   * Returns directory in which resources are stored.
   * @param dbpath path to database directory
   * @return directory or {@code null} for XML documents
   */
  public final IOFile dir(final IOFile dbpath) {
    final String name = dirName();
    return name != null ? new IOFile(dbpath, name) : null;
  }

  /**
   * Returns the database path to a resource.
   * @param path original file path
   * @return path
   */
  public String dbPath(final String path) {
    return path;
  }

  /**
   * Returns the file path to a resource.
   * @param root database root
   * @param path original file path
   * @return path
   */
  public final IOFile filePath(final IOFile root, final String path) {
    return new IOFile(root, fileName(path));
  }

  /**
   * Returns the path to a resource or directory of a main-memory database.
   * @param path original file path
   * @return path, relative to the database
   */
  public final String dirPath(final String path) {
    return path.isEmpty() ? dirName() : trim(dirName() + '/' + path);
  }

  /**
   * Returns the path to the file of a resource of a main-memory database.
   * @param path original file path
   * @return path, relative to the database
   */
  public final String filePath(final String path) {
    return trim(dirName() + '/' + fileName(path));
  }

  /**
   * Removes trailing slashes, as done for the file paths of disk-based databases.
   * @param path path
   * @return path without trailing slashes
   */
  private static String trim(final String path) {
    int l = path.length();
    while(l > 0 && path.charAt(l - 1) == '/') l--;
    return path.substring(0, l);
  }

  /**
   * Returns the name of the file of a resource, relative to the resource directory.
   * @param path original file path
   * @return file name
   */
  public String fileName(final String path) {
    return path;
  }

  /**
   * Returns the content type of a resource.
   * @param path path to resource
   * @return content type
   */
  public abstract MediaType contentType(String path);

  @Override
  public String toString() {
    return Enums.string(this);
  }
}
