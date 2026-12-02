package org.basex.core;

import static java.nio.file.StandardWatchEventKinds.*;
import static org.basex.util.Token.*;
import static org.junit.jupiter.api.Assertions.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.stream.*;

import org.basex.*;
import org.basex.core.cmd.*;
import org.basex.core.cmd.Set;
import org.basex.core.parse.Commands.*;
import org.basex.io.*;
import org.basex.query.*;
import org.basex.util.*;
import org.basex.util.options.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.Test;

/**
 * Main-memory databases: full-text index, binary and value resources.
 * Each scenario is run on a disk database and on a main-memory database with the same input,
 * options, commands and queries, and the results must be the same. While the main-memory
 * database is in use, no file may be created under the database path or in the temporary
 * directory.
 *
 * @author BaseX Team, BSD License
 */
public final class CrossProbeef072fTest extends SandboxTest {
  /** Documents of the full-text scenarios. */
  private static final String DOCS = "<docs>" +
    "<doc>The Quick brown foxes JUMPED over the lazy dogs</doc>" +
    "<doc>Dogs are running, a fox runs and a dog ran</doc>" +
    "<doc>Café crème and résumé, CAFE and cafe</doc>" +
    "<doc>Die schnellen Füchse sprangen über die müden Hunde</doc>" +
    "<doc>Häuser und Hausboote, HAUS und haus</doc>" +
    "<doc><p>mixed <b>con</b>tent and <i>emphasis</i> here</p></doc>" +
    "</docs>";
  /** Search terms. */
  private static final String[] TERMS = {
    "dogs", "Dogs", "dog", "fox", "foxes", "run", "running", "café", "cafe", "CAFÉ",
    "hund", "hunde", "füchse", "fuchse", "haus", "häuser", "und", "the", "content",
    "emphasis"
  };
  /** Words of generated documents. */
  private static final String[] WORDS = {
    "alpha", "beta", "gamma", "delta", "epsilon", "zeta", "theta", "kappa", "lambda", "dogs",
    "fox", "Foxes", "café", "Haus"
  };
  /** Options that are reset before each run. */
  private static final Option<?>[] OPTIONS = {
    MainOptions.FTINDEX, MainOptions.UPDINDEX, MainOptions.AUTOOPTIMIZE, MainOptions.LANGUAGE,
    MainOptions.STEMMING, MainOptions.CASESENS, MainOptions.DIACRITICS, MainOptions.STOPWORDS,
    MainOptions.FTINCLUDE, MainOptions.FTMIXED, MainOptions.PARSER, MainOptions.ADDRAW,
    MainOptions.REPLACE, MainOptions.MAINMEM
  };

  /** Directory with input files. */
  private static IOFile input;
  /** Target directory of exports. */
  private static IOFile export;

  /** Creates the input files. */
  @BeforeAll public static void inputs() {
    input = new IOFile(sandbox(), "input-ef072f");
    export = new IOFile(sandbox(), "export-ef072f");
    write(new IOFile(input, "a.bin"), "\u0001\u0002\u0003 binary");
    write(new IOFile(input, "b.txt"), "plain text");
    write(new IOFile(input, "dir/c.txt"), "text in a directory");
    write(new IOFile(input, "dir/doc.xml"), "<doc>raw input with dogs</doc>");
    write(new IOFile(input, "dir/sub/d.bin"), "nested");
    write(new IOFile(input, "stopwords.txt"), "the\nund\na\nand\ndie\n");
  }

  /** Closes and drops the test database. */
  @AfterEach public void cleanUp() {
    execute(new Close());
    reset();
    execute(new DropDB(NAME));
  }

  /** Builds, reports, uses and drops the full-text index in all supported ways. */
  public void fullTextIndexLifecycle() {
    final List<String> disk = compare(r -> {
      r.cmd(new Set(MainOptions.FTINDEX, true));
      r.cmd(new CreateDB(NAME, DOCS));
      r.index();
      r.query(search("dogs"));
      r.cmd(new DropIndex(CmdIndex.FULLTEXT));
      r.index();
      r.query(search("dogs"));
      r.cmd(new CreateIndex(CmdIndex.FULLTEXT));
      r.index();
      r.query(tokens());
      r.query("db:optimize('" + NAME + "', false(), { 'ftindex': false() })");
      r.index();
      r.query("db:optimize('" + NAME + "', false(), { 'ftindex': true() })");
      r.index();
      r.query(search("fox"));
      r.cmd(new Set(MainOptions.FTINDEX, false));
      r.cmd(new Optimize());
      r.index();
      r.cmd(new Set(MainOptions.FTINDEX, true));
      r.cmd(new Optimize());
      r.index();
      r.query(tokens());
      r.cmd(new DropIndex(CmdIndex.FULLTEXT));
      r.cmd(new DropIndex(CmdIndex.FULLTEXT));
      r.index();
    });
    assertTrue(disk.contains("db:info ftindex -> true"), disk::toString);
    assertTrue(disk.contains("db:info ftindex -> false"), disk::toString);
  }

  /** Full-text results for all combinations of the index options. */
  public void fullTextIndexOptions() {
    final String stopwords = new IOFile(input, "stopwords.txt").path();
    for(final String language : new String[] { "en", "de" }) {
      for(final boolean stemming : new boolean[] { false, true }) {
        for(final boolean casesens : new boolean[] { false, true }) {
          for(final boolean diacritics : new boolean[] { false, true }) {
            for(final String sw : new String[] { "", stopwords }) {
              compare(r -> {
                r.cmd(new Set(MainOptions.LANGUAGE, language));
                r.cmd(new Set(MainOptions.STEMMING, stemming));
                r.cmd(new Set(MainOptions.CASESENS, casesens));
                r.cmd(new Set(MainOptions.DIACRITICS, diacritics));
                r.cmd(new Set(MainOptions.STOPWORDS, sw));
                r.cmd(new Set(MainOptions.FTINDEX, true));
                r.cmd(new CreateDB(NAME, DOCS));
                r.index();
                r.query(tokens());
                final String using = " using language '" + language + "' using " +
                  (stemming ? "stemming" : "no stemming") + " using case " +
                  (casesens ? "sensitive" : "insensitive") + " using diacritics " +
                  (diacritics ? "sensitive" : "insensitive");
                for(final String term : TERMS) {
                  r.query(search(term));
                  r.query(fullText(term, using));
                }
                r.query(search("fo.*", "'wildcards': true()"));
                r.query(search("h.us.*", "'wildcards': true()"));
                r.query(search("caf.", "'wildcards': true()"));
                r.query(search("dgos", "'fuzzy': true()"));
                r.query(search("hounde", "'fuzzy': true(), 'errors': 2"));
                r.query(search("lazy dogs", "'mode': 'phrase'"));
                r.query(search("quick dogs", "'mode': 'all words'"));
                r.query("ft:count(ft:search('" + NAME + "', 'dogs'))");
                r.query("db:get('" + NAME + "')//doc[text() contains text 'fo.*' using wildcards" +
                  using + "] ! string()");
                r.query("db:get('" + NAME + "')//doc[text() contains text 'dgos' using fuzzy" +
                  using + "] ! string()");
                r.query("serialize(ft:mark(db:get('" + NAME + "')//doc[text() contains text " +
                  "'dogs'" + using + "]))");
              });
            }
          }
        }
      }
    }
  }

  /** Full-text results for included elements and mixed content. */
  public void fullTextIndexIncludes() {
    for(final String include : new String[] { "", "p", "b,i" }) {
      for(final boolean mixed : new boolean[] { false, true }) {
        compare(r -> {
          r.cmd(new Set(MainOptions.FTINCLUDE, include));
          r.cmd(new Set(MainOptions.FTMIXED, mixed));
          r.cmd(new Set(MainOptions.FTINDEX, true));
          r.cmd(new CreateDB(NAME, DOCS));
          r.index();
          r.query(tokens());
          for(final String term : new String[] { "content", "con", "emphasis", "mixed", "dogs" }) {
            r.query(search(term));
            r.query(fullText(term, ""));
          }
          r.query("db:get('" + NAME + "')//p[. contains text 'content'] ! name()");
        });
      }
    }
  }

  /** Full-text results after document and node updates, with and without UPDINDEX. */
  public void fullTextIndexUpdates() {
    for(final boolean updindex : new boolean[] { false, true }) {
      final List<String> disk = compare(r -> {
        r.cmd(new Set(MainOptions.UPDINDEX, updindex));
        r.cmd(new Set(MainOptions.FTINDEX, true));
        r.cmd(new CreateDB(NAME, DOCS));
        r.probe();
        r.cmd(new Add("more.xml", "<doc>More dogs and foxes here</doc>"));
        r.probe();
        r.query("db:add('" + NAME + "', <doc>Additional quick dogs</doc>, 'add.xml')");
        r.probe();
        final String root = "db:get('" + NAME + "', '" + NAME + ".xml')/docs";
        r.query("insert node <doc>inserted lazy fox</doc> into " + root);
        r.probe();
        r.query("replace value of node " + root + "/doc[1]/text() with 'replaced dogs text'");
        r.probe();
        r.query("delete node " + root + "/doc[contains(., 'CAFE')]");
        r.probe();
        r.query("rename node " + root + "/doc[2] as 'item'");
        r.probe();
        r.query("replace node " + root + "/doc[3] with <doc>new node with HUNDE and dogs</doc>");
        r.probe();
        r.query("insert node text { ' appended fox' } into " + root + "/doc[last()]/p");
        r.probe();
        r.query("db:put('" + NAME + "', <doc>put lazy dogs</doc>, 'more.xml')");
        r.probe();
        r.query("db:delete('" + NAME + "', 'add.xml')");
        r.probe();
        r.cmd(new Put("more.xml", "<doc>replaced again with fox</doc>"));
        r.probe();
        r.cmd(new Delete("more.xml"));
        r.probe();
        r.cmd(new Optimize());
        r.probe();
        r.query(tokens());
      });
      assertTrue(disk.stream().anyMatch(s -> s.contains("inserted lazy fox")), disk::toString);
    }
  }

  /** Full-text results after generated update histories. */
  public void fullTextIndexHistories() {
    for(int seed = 1; seed <= 4; seed++) {
      for(final boolean updindex : new boolean[] { false, true }) {
        final int s = seed;
        compare(r -> {
          final Random rnd = new Random(s);
          final StringBuilder doc = new StringBuilder("<r>");
          for(int w = 0; w < 120; w++) doc.append("<w>").append(words(rnd, 4)).append("</w>");
          r.cmd(new Set(MainOptions.UPDINDEX, updindex));
          r.cmd(new Set(MainOptions.AUTOOPTIMIZE, s % 2 == 0));
          r.cmd(new Set(MainOptions.FTINDEX, true));
          r.cmd(new CreateDB(NAME, doc.append("</r>").toString()));
          final String ws = "db:get('" + NAME + "')//w";
          for(int op = 1; op <= 40; op++) {
            final int n = rnd.nextInt(1000);
            final String w = "let $w := " + ws + " return $w[" + n + " mod count($w) + 1]";
            r.query(switch(rnd.nextInt(5)) {
              case 0 -> "insert node <w>" + words(rnd, 3) + "</w> after (" + w + ")";
              case 1 -> "replace value of node (" + w + ") with '" + words(rnd, 5) + "'";
              case 2 -> "delete node (" + w + ")";
              case 3 -> "insert node text { ' " + words(rnd, 2) + "' } into (" + w + ")";
              default -> "insert nodes (<w>" + words(rnd, 2) + "</w>, <w>" + words(rnd, 2) +
                "</w>) before (" + w + ")";
            });
            if(op % 10 == 0) {
              for(int i = 0; i < WORDS.length; i += 2) r.query(search(WORDS[i]));
              r.query("count(" + ws + "[text() contains text 'fox' using stemming])");
            }
          }
          r.cmd(new Optimize());
          for(final String word : WORDS) r.query(search(word));
          r.query(tokens());
        });
      }
    }
  }

  /** Binary resources: commands and functions for storing, reading, renaming and deleting. */
  public void binaryResources() {
    compare(r -> {
      r.cmd(new CreateDB(NAME, "<root/>"));
      r.cmd(new BinaryPut("bin/a.bin", path("a.bin")));
      r.out(new BinaryGet("bin/a.bin"));
      r.cmd(new BinaryPut("bin/", path("b.txt")));
      r.out(new BinaryGet("bin/b.txt"));
      r.cmd(new BinaryPut("bin/a.bin", path("b.txt")));
      r.out(new BinaryGet("bin/a.bin"));
      r.resources();
      r.query("db:put-binary('" + NAME + "', xs:base64Binary('AQIDBA=='), 'x/y.bin')");
      r.query("db:get-binary('" + NAME + "', 'x/y.bin') => string()");
      r.query("db:put-binary('" + NAME + "', xs:hexBinary('CAFE'), 'x/y.bin')");
      r.query("db:get-binary('" + NAME + "', 'x/y.bin') => string()");
      r.query("db:put-binary('" + NAME + "', xs:hexBinary('0102'), 'x/z/w.bin')");
      r.resources();
      r.cmd(new Rename("bin/a.bin", "bin2/a2.bin"));
      r.resources();
      r.query("db:rename('" + NAME + "', 'x', 'renamed')");
      r.resources();
      r.out(new BinaryGet("renamed/z/w.bin"));
      r.cmd(new Delete("bin/b.txt"));
      r.resources();
      r.query("db:delete('" + NAME + "', 'renamed')");
      r.resources();
      r.query("for $p in ('bin2/a2.bin', 'renamed/y.bin') return db:exists('" + NAME + "', $p)");
      r.query("let $m := db:get-binary('" + NAME + "') return " +
        "sort(map:keys($m)) ! (. || '=' || string($m(.)))");
    });
  }

  /** Binary resources that are added as raw input. */
  public void rawResources() {
    compare(r -> {
      r.cmd(new CreateDB(NAME, "<root/>"));
      r.cmd(new Set(MainOptions.PARSER, MainOptions.MainParser.RAW));
      r.cmd(new Add("raw/c.txt", path("dir/c.txt")));
      r.cmd(new Set(MainOptions.PARSER, MainOptions.MainParser.XML));
      r.out(new BinaryGet("raw/c.txt"));
      r.query("db:add('" + NAME + "', xs:base64Binary('AQID'), 'added.bin')");
      r.query("db:add('" + NAME + "', 123, 'added-value')");
      r.query("db:add('" + NAME + "', <a>added doc</a>, 'added.xml')");
      r.query("db:add('" + NAME + "', '" + path("dir/doc.xml") + "', 'raw.xml', " +
        "{ 'parser': 'raw' })");
      r.query("db:get-binary('" + NAME + "', 'added.bin') => string()");
      r.query("db:get-value('" + NAME + "', 'added-value')");
      r.resources();
    });
    compare(r -> {
      r.cmd(new Set(MainOptions.ADDRAW, true));
      r.cmd(new CreateDB(NAME, input.path() + "/dir"));
      r.resources();
      r.out(new BinaryGet("c.txt"));
      r.out(new BinaryGet("sub/d.bin"));
      r.query("db:get('" + NAME + "') ! string()");
    });
  }

  /** Value resources: storing, reading, replacing and deleting. */
  public void valueResources() {
    compare(r -> {
      r.cmd(new CreateDB(NAME, "<root/>"));
      r.query("db:put-value('" + NAME + "', (1, 'two', 3.0e0, xs:date('2001-01-01')), 'v/seq')");
      r.query(value("v/seq"));
      r.query("db:put-value('" + NAME + "', { 'a': [ 1, 2 ], 'b': <x>node</x> }, 'v/map')");
      r.query(value("v/map"));
      r.query("db:put-value('" + NAME + "', [], 'empty-array')");
      r.query("db:put-value('" + NAME + "', (), 'nothing')");
      r.query(value("nothing"));
      r.query("db:put-value('" + NAME + "', 42, 'v/seq')");
      r.query(value("v/seq"));
      r.query("let $m := db:get-value('" + NAME + "') return " +
        "sort(map:keys($m)) ! (. || '=' || serialize($m(.), { 'method': 'adaptive' }))");
      r.resources();
      r.query("db:delete('" + NAME + "', 'v/map')");
      r.resources();
      r.cmd(new Delete("nothing"));
      r.resources();
      r.query("db:delete('" + NAME + "', 'v')");
      r.resources();
    });
  }

  /** Listings, resource details and database information. */
  public void resourceListings() {
    compare(r -> {
      r.cmd(new CreateDB(NAME, "<a/>"));
      r.query("db:add('" + NAME + "', <b/>, 'dir/b.xml')");
      r.cmd(new BinaryPut("dir/c.bin", path("a.bin")));
      r.cmd(new BinaryPut("dir/sub/d.bin", path("dir/sub/d.bin")));
      for(final String dir : new String[] { "", "dir", "dir/sub", "missing" }) {
        r.out(new Dir(dir));
      }
      r.query("db:put-value('" + NAME + "', 'value', 'dir/v')");
      r.query("db:put-value('" + NAME + "', 'top', 'top')");
      r.info();
      r.query("db:info('" + NAME + "')//(documents, binaries, values) ! string()");
      for(final String dir : new String[] { "", "dir", "dir/sub", "dir/", "missing" }) {
        r.query("db:list('" + NAME + "', '" + dir + "')");
        r.query("sort(db:dir('" + NAME + "', '" + dir + "') ! string-join((name(), string(), " +
          "@type, @content-type, @size[../@type != 'value']), ' '))");
        r.query("db:list-details('" + NAME + "', '" + dir + "') ! string-join((string(), " +
          "@type, @content-type, @size[../@type != 'value']), ' ')");
      }
      for(final String path : new String[] { "a.xml", NAME + ".xml", "dir/b.xml", "dir/c.bin",
          "dir/sub/d.bin", "dir/v", "top", "dir", "missing" }) {
        r.query("db:exists('" + NAME + "', '" + path + "')");
        r.query("db:type('" + NAME + "', '" + path + "')");
        r.query("db:content-type('" + NAME + "', '" + path + "')");
      }
      r.query("sort(map:keys(db:get-value('" + NAME + "')))");
      r.query("sort(map:keys(db:get-binary('" + NAME + "')))");
    });
  }

  /** Exports of documents and binary resources. */
  public void resourceExport() {
    final String target = export.path();
    compare(r -> {
      r.cmd(new CreateDB(NAME, "<a>doc</a>"));
      r.query("db:add('" + NAME + "', <b>nested</b>, 'dir/b.xml')");
      r.cmd(new BinaryPut("dir/c.bin", path("a.bin")));
      r.query("db:put-binary('" + NAME + "', xs:hexBinary('0102'), 'top.bin')");
      r.query("db:put-value('" + NAME + "', 'value', 'dir/v')");
      export.delete();
      r.cmd(new Export(target));
      r.exported(target, NAME + ".xml", "dir/b.xml", "dir/c.bin", "top.bin");
      export.delete();
      r.query("db:export('" + NAME + "', '" + target + "')");
      r.exported(target, NAME + ".xml", "dir/b.xml", "dir/c.bin", "top.bin");
      export.delete();
    });
  }

  /** Documents, binaries and values that are stored at the same path. */
  public void samePath() {
    compare(r -> {
      r.cmd(new CreateDB(NAME, "<a/>"));
      r.query("db:add('" + NAME + "', <p/>, 'p')");
      r.resources();
      r.query("db:put-binary('" + NAME + "', xs:hexBinary('01'), 'p')");
      r.resources();
      r.query("db:put-value('" + NAME + "', 'v', 'p')");
      r.resources();
      r.query("db:put-binary('" + NAME + "', xs:hexBinary('02'), 'p')");
      r.resources();
      r.query("db:put('" + NAME + "', <p2/>, 'p')");
      r.resources();
      r.query("db:put-binary('" + NAME + "', xs:hexBinary('03'), 'p', { 'replace': false() })");
      r.query("db:put-value('" + NAME + "', 'w', 'p', { 'replace': false() })");
      r.resources();
      r.cmd(new BinaryPut("p", path("b.txt")));
      r.resources();
      r.cmd(new Set(MainOptions.REPLACE, false));
      r.cmd(new BinaryPut("p", path("a.bin")));
      r.cmd(new Put("p", "<p3/>"));
      r.resources();
      r.cmd(new Set(MainOptions.REPLACE, true));
      r.cmd(new Put("p", "<p4/>"));
      r.resources();
      r.query("db:put-value('" + NAME + "', 'x', 'd/x')");
      r.query("db:put-binary('" + NAME + "', xs:hexBinary('04'), 'd/x')");
      r.query("db:put-binary('" + NAME + "', xs:hexBinary('05'), 'f')");
      r.query("db:rename('" + NAME + "', 'f', 'd/x')");
      r.resources();
      r.cmd(new Rename("d", "e"));
      r.resources();
      r.cmd(new Delete("e"));
      r.resources();
    });
  }

  /** Errors raised for resources. */
  public void resourceErrors() {
    compare(r -> {
      r.cmd(new CreateDB(NAME, "<a/>"));
      r.query("db:put-binary('" + NAME + "', xs:hexBinary('01'), 'b')");
      r.query("db:put-value('" + NAME + "', 1, 'v')");
      r.query("db:put-binary('" + NAME + "', xs:hexBinary('02'), 'dir/x')");
      r.query("db:put-value('" + NAME + "', 2, 'vdir/x')");
      for(final String path : new String[] { "missing", "dir", "vdir", "v", "b" }) {
        r.query("db:get-binary('" + NAME + "', '" + path + "')");
        r.query("db:get-value('" + NAME + "', '" + path + "')");
        r.query("db:type('" + NAME + "', '" + path + "')");
        r.query("db:content-type('" + NAME + "', '" + path + "')");
        r.out(new BinaryGet(path));
      }
      r.query("db:put-binary('" + NAME + "', xs:hexBinary('03'), 'dir')");
      r.query("db:put-value('" + NAME + "', 3, 'vdir')");
      r.query("db:put-binary('" + NAME + "', xs:hexBinary('04'), 'b/c')");
      r.query("db:put-value('" + NAME + "', 4, 'v/w')");
      r.query("db:put-binary('" + NAME + "', xs:hexBinary('05'), '')");
      r.query("db:put-value('" + NAME + "', 5, 'x/')");
      r.query("db:put-binary('" + NAME + "', xs:hexBinary('06'), 'p'), " +
        "db:put-binary('" + NAME + "', xs:hexBinary('07'), 'p')");
      r.query("db:put-value('" + NAME + "', 6, 'q'), db:put-value('" + NAME + "', 7, 'q')");
      r.query("db:add('" + NAME + "', xs:hexBinary('08'), 's'), " +
        "db:add('" + NAME + "', xs:hexBinary('09'), 's')");
      r.query("db:rename('" + NAME + "', 'b', 'r1'), db:rename('" + NAME + "', 'b', 'r2')");
      r.query("db:rename('" + NAME + "', 'dir', 'b')");
      r.query("db:rename('" + NAME + "', 'b', 'dir')");
      r.cmd(new BinaryPut("dir", path("a.bin")));
      r.cmd(new BinaryPut("b/c", path("a.bin")));
      r.resources();
    });
  }

  /** A main-memory database with a larger full-text index and resources creates no files. */
  public void noFiles() {
    final Random rnd = new Random(7);
    final StringBuilder doc = new StringBuilder("<r>");
    for(int w = 0; w < 4000; w++) doc.append("<w>").append(words(rnd, 6)).append("</w>");
    final String xml = doc.append("</r>").toString(), replaced = words(rnd, 3);
    compare(r -> {
      r.cmd(new Set(MainOptions.UPDINDEX, true));
      r.cmd(new Set(MainOptions.STOPWORDS, new IOFile(input, "stopwords.txt").path()));
      r.cmd(new Set(MainOptions.FTINDEX, true));
      r.cmd(new CreateDB(NAME, xml));
      r.query(search("dogs"));
      final String ws = "db:get('" + NAME + "')//w";
      r.query("for $w in " + ws + "[position() mod 7 = 0] return " +
        "replace value of node $w with 'replaced dogs " + replaced + "'");
      r.query("delete node " + ws + "[position() mod 11 = 0]");
      r.query("insert node (1 to 500) ! <w>new fox {.}</w> into db:get('" + NAME + "')/r");
      r.query(search("dogs"));
      r.query(search("fox"));
      r.cmd(new Optimize());
      r.query(search("dogs"));
      r.query(tokens());
      r.query("db:put-binary('" + NAME + "', xs:hexBinary('0102'), 'b/c.bin')");
      r.query("db:put-value('" + NAME + "', (1 to 1000), 'v/numbers')");
      r.cmd(new BinaryPut("b/a.bin", path("a.bin")));
      r.query("db:rename('" + NAME + "', 'b', 'c')");
      r.query("db:delete('" + NAME + "', 'c/c.bin')");
      r.resources();
    });
  }
  /** X1: LIST command with a database name. */
  @Test public void xList() {
    compare(r -> {
      r.cmd(new CreateDB(NAME, "<a/>"));
      r.query("db:add('" + NAME + "', <b/>, 'dir/b.xml')");
      r.cmd(new BinaryPut("dir/c.bin", path("a.bin")));
      r.query("db:put-binary('" + NAME + "', xs:hexBinary('0102'), 'top.bin')");
      r.query("db:put-value('" + NAME + "', 'value', 'dir/v')");
      r.out(new org.basex.core.cmd.List(NAME));
      r.out(new org.basex.core.cmd.List(NAME, "dir"));
      r.out(new org.basex.core.cmd.List(NAME, "missing"));
    });
  }

  /** X2: full-text query options, operators and functions. */
  @Test public void xQueryOptions() {
    for(final boolean stemming : new boolean[] { false, true }) {
      compare(r -> {
        r.cmd(new Set(MainOptions.STEMMING, stemming));
        r.cmd(new Set(MainOptions.FTINDEX, true));
        r.cmd(new CreateDB(NAME, DOCS));
        final String d = "db:get('" + NAME + "')//doc";
        for(final String opts : new String[] { "'mode': 'any'", "'mode': 'any word'",
            "'mode': 'all'", "'mode': 'all words'", "'mode': 'phrase'", "'ordered': true()",
            "'distance': { 'min': 0, 'max': 2, 'unit': 'words' }",
            "'window': { 'size': 4, 'unit': 'words' }",
            "'scope': { 'same': true(), 'unit': 'sentence' }", "'content': 'at start'",
            "'content': 'at end'", "'content': 'entire content'" }) {
          for(final String term : new String[] { "the dogs", "dogs lazy", "lazy dogs", "the",
              "dogs", "fox dog", "quick brown foxes jumped over the lazy dogs" }) {
            r.query(search(term, opts));
          }
        }
        for(final String ft : new String[] {
            "'dogs' ftand 'fox'", "'dogs' ftor 'café'", "'dogs' ftand ftnot 'lazy'",
            "'dogs' not in 'lazy dogs'", "'the' at start", "'dogs' at end",
            "'dogs are running a fox runs and a dog ran' entire content",
            "('quick' ftand 'dogs') distance at most 6 words",
            "('quick' ftand 'dogs') window 3 words", "('dogs' ftand 'quick') ordered",
            "'dog' occurs at least 2 times", "('fox' ftand 'dog') same sentence",
            "'the lazy dogs' using stop words ('the')", "'dogs' weight { 0.5 } ftor 'fox'",
            "{ 'lazy', 'dogs' } all words", "{ 'lazy', 'brown' } any word" }) {
          r.query("string-join(" + d + "[text() contains text " + ft + "] ! string(), '|')");
        }
        r.query("for $x score $s in " + d + "[text() contains text 'dogs' ftor 'fox'] " +
          "return string($x) || ' ' || round($s, 6)");
        r.query("ft:search('" + NAME + "', ('dogs', 'fox')) ! (string() || ' ' || " +
          "round(ft:score(.), 6))");
        r.query("serialize(ft:extract(" + d + "[text() contains text 'fox'], 'b', 1))");
        r.query("serialize(ft:mark(" + d + "[text() contains text 'dogs' ftor 'fox'], 'hit'))");
        r.query("ft:count(" + d + "[text() contains text 'dog'])");
        r.query("string-join(ft:tokens('" + NAME + "', 'd') ! (. || ':' || @count), ' ')");
        r.query("string-join(ft:tokens('" + NAME + "', 'Dog') ! (. || ':' || @count), ' ')");
        r.query("ft:contains(" + d + "[1], 'lazy', { 'stemming': true() })");
      });
    }
  }

  /** X3: document renames and replacements with the full-text index. */
  @Test public void xDocumentRename() {
    for(final boolean updindex : new boolean[] { false, true }) {
      compare(r -> {
        r.cmd(new Set(MainOptions.UPDINDEX, updindex));
        r.cmd(new Set(MainOptions.FTINDEX, true));
        r.cmd(new CreateDB(NAME, DOCS));
        r.cmd(new Add("a/one.xml", "<doc>first dogs</doc>"));
        r.cmd(new Add("a/two.xml", "<doc>second fox</doc>"));
        r.probe();
        r.cmd(new Rename("a/one.xml", "b/one.xml"));
        r.probe();
        r.query("db:rename('" + NAME + "', 'a', 'c')");
        r.probe();
        r.query("db:get('" + NAME + "') ! db:path(.)");
        r.cmd(new Add("dirdocs", path("dir")));
        r.probe();
        r.query("db:put('" + NAME + "', <doc>put dogs</doc>, 'c/two.xml')");
        r.probe();
        r.cmd(new Optimize());
        r.probe();
        r.query(tokens());
      });
    }
  }

  /** X4: index created after the fact, updates, index options changed by optimize. */
  @Test public void xCreateIndexThenUpdate() {
    for(final boolean updindex : new boolean[] { false, true }) {
      compare(r -> {
        r.cmd(new Set(MainOptions.UPDINDEX, updindex));
        r.cmd(new CreateDB(NAME, DOCS));
        r.cmd(new CreateIndex(CmdIndex.FULLTEXT));
        r.index();
        r.query("insert node <doc>late lazy dogs</doc> into db:get('" + NAME + "')/docs");
        r.probe();
        r.query("db:optimize('" + NAME + "', false(), { 'ftindex': true(), 'stemming': true(), " +
          "'language': 'de', 'casesens': true() })");
        r.index();
        r.probe();
        r.query(search("Hunde"));
        r.query(search("hund"));
        r.query(tokens());
        r.query("db:info('" + NAME + "')//(stemming, casesens, language) ! string()");
        r.cmd(new DropIndex(CmdIndex.FULLTEXT));
        r.query("delete node db:get('" + NAME + "')//doc[1]");
        r.cmd(new CreateIndex(CmdIndex.FULLTEXT));
        r.probe();
        r.query(tokens());
      });
    }
  }

  /** X5: empty database, documents added later. */
  @Test public void xEmptyDatabase() {
    for(final boolean updindex : new boolean[] { false, true }) {
      compare(r -> {
        r.cmd(new Set(MainOptions.UPDINDEX, updindex));
        r.cmd(new Set(MainOptions.FTINDEX, true));
        r.cmd(new CreateDB(NAME));
        r.index();
        r.query(search("dogs"));
        r.query(tokens());
        r.cmd(new Add("x.xml", DOCS));
        r.probe();
        r.cmd(new Delete("x.xml"));
        r.probe();
        r.query(tokens());
        r.cmd(new CreateIndex(CmdIndex.FULLTEXT));
        r.index();
        r.cmd(new Add("y.xml", "<doc>dogs again</doc>"));
        r.probe();
      });
    }
  }

  /** X6: large binary resources. */
  @Test public void xLargeBinary() {
    final IOFile big = new IOFile(sandbox(), "big-ef072f.bin");
    final byte[] bytes = new byte[300_000];
    new Random(3).nextBytes(bytes);
    try { big.write(bytes); } catch(final IOException ex) { throw new UncheckedIOException(ex); }
    final String target = export.path();
    compare(r -> {
      r.cmd(new CreateDB(NAME, "<a/>"));
      r.cmd(new BinaryPut("big.bin", big.path()));
      r.query("string(hash:md5(db:get-binary('" + NAME + "', 'big.bin')))");
      r.query("db:put-binary('" + NAME + "', db:get-binary('" + NAME + "', 'big.bin'), 'copy.bin')");
      r.query("string(hash:md5(db:get-binary('" + NAME + "', 'copy.bin')))");
      r.query("db:put-binary('" + NAME + "', string-join((1 to 100000) ! string()), 'text.bin')");
      r.query("string(hash:md5(db:get-binary('" + NAME + "', 'text.bin')))");
      r.query("db:list-details('" + NAME + "') ! string-join((string(), @size), ' ')");
      r.query("let $b := db:get-binary('" + NAME + "', 'big.bin') return (" +
        "db:put-binary('" + NAME + "', xs:hexBinary('FF'), 'big.bin'), " +
        "update:output(string(hash:md5($b))))");
      r.query("string(hash:md5(db:get-binary('" + NAME + "', 'big.bin')))");
      r.cmd(new Rename("copy.bin", "moved/copy.bin"));
      r.query("string(hash:md5(db:get-binary('" + NAME + "', 'moved/copy.bin')))");
      export.delete();
      r.cmd(new Export(target));
      r.query("string(hash:md5(file:read-binary('" + target + "/moved/copy.bin')))");
      export.delete();
    });
  }

  /** X7: resources next to a full-text index; documents replaced by resources. */
  @Test public void xResourcesWithIndex() {
    for(final boolean updindex : new boolean[] { false, true }) {
      compare(r -> {
        r.cmd(new Set(MainOptions.UPDINDEX, updindex));
        r.cmd(new Set(MainOptions.AUTOOPTIMIZE, !updindex));
        r.cmd(new Set(MainOptions.FTINDEX, true));
        r.cmd(new CreateDB(NAME, DOCS));
        r.cmd(new Add("p.xml", "<doc>lazy dogs in p</doc>"));
        r.query("db:put-binary('" + NAME + "', xs:hexBinary('01'), 'bin/x')");
        r.query("db:put-value('" + NAME + "', 'v', 'val')");
        r.probe();
        r.query("db:put-binary('" + NAME + "', xs:hexBinary('02'), 'p.xml')");
        r.probe();
        r.resources();
        r.query("db:put('" + NAME + "', <doc>back again dogs</doc>, 'bin/x')");
        r.probe();
        r.resources();
        r.cmd(new Optimize());
        r.resources();
        r.index();
        r.query("db:optimize('" + NAME + "', false(), { 'ftindex': false() })");
        r.resources();
        r.cmd(new CreateIndex(CmdIndex.FULLTEXT));
        r.cmd(new DropIndex(CmdIndex.FULLTEXT));
        r.resources();
        r.info();
      });
    }
  }

  // HELPERS ======================================================================================

  /**
   * Runs a scenario on a disk database and on a main-memory database and compares the results.
   * @param scenario scenario
   * @return results of the disk database
   */
  private static List<String> compare(final Scenario scenario) {
    final List<String> disk = run(false, scenario);
    final List<String> mainmem;
    try(Watch watch = new Watch()) {
      mainmem = run(true, scenario);
      assertEquals(List.of(), watch.created(), "Files were created for a main-memory database");
    }
    assertFalse(context.soptions.dbPath(NAME).exists(), "Database directory was created");
    try {
      java.nio.file.Files.write(java.nio.file.Paths.get("/mnt/Tota/olympus-kit/workspace/problems/basex-mainmem-parity/work/mutation/x-disk.txt"), disk);
      java.nio.file.Files.write(java.nio.file.Paths.get("/mnt/Tota/olympus-kit/workspace/problems/basex-mainmem-parity/work/mutation/x-mem.txt"), mainmem);
    } catch(final IOException ex) { throw new UncheckedIOException(ex); }
    final int ds = disk.size(), ms = mainmem.size();
    for(int i = 0; i < Math.min(ds, ms); i++) {
      assertEquals(disk.get(i), mainmem.get(i), "Step " + (i + 1) + " differs");
    }
    assertEquals(ds, ms, "Number of steps differs");
    return disk;
  }

  /**
   * Runs a scenario.
   * @param mainmem main-memory flag
   * @param scenario scenario
   * @return results
   */
  private static List<String> run(final boolean mainmem, final Scenario scenario) {
    reset();
    set(MainOptions.MAINMEM, mainmem);
    final Results results = new Results();
    try {
      scenario.run(results);
    } finally {
      execute(new Close());
      reset();
      execute(new DropDB(NAME));
    }
    return results.list;
  }

  /** Resets the options that are changed by the scenarios. */
  private static void reset() {
    for(final Option<?> option : OPTIONS) set(option, option.value());
  }

  /**
   * Returns the path to an input file.
   * @param name name of the file
   * @return path
   */
  private static String path(final String name) {
    return new IOFile(input, name).path();
  }

  /**
   * Returns random words.
   * @param rnd random generator
   * @param count number of words
   * @return words
   */
  private static String words(final Random rnd, final int count) {
    return IntStream.range(0, count).mapToObj(i -> WORDS[rnd.nextInt(WORDS.length)]).
      collect(Collectors.joining(" "));
  }

  /**
   * Returns a query that searches the full-text index.
   * @param term search term
   * @return query
   */
  private static String search(final String term) {
    return "string-join(ft:search('" + NAME + "', '" + term + "') ! string(), '|')";
  }

  /**
   * Returns a query that searches the full-text index with options.
   * @param term search term
   * @param options options
   * @return query
   */
  private static String search(final String term, final String options) {
    return "string-join(ft:search('" + NAME + "', '" + term + "', { " + options +
      " }) ! string(), '|')";
  }

  /**
   * Returns a query with a full-text expression.
   * @param term search term
   * @param using match options
   * @return query
   */
  private static String fullText(final String term, final String using) {
    return "string-join(db:get('" + NAME + "')//*[text() contains text '" + term + "'" + using +
      "] ! string(), '|')";
  }

  /**
   * Returns a query that lists the tokens of the full-text index.
   * @return query
   */
  private static String tokens() {
    return "string-join(ft:tokens('" + NAME + "') ! (. || ':' || @count), ' ')";
  }

  /**
   * Returns a query that returns a value resource.
   * @param path path
   * @return query
   */
  private static String value(final String path) {
    return "serialize(db:get-value('" + NAME + "', '" + path + "'), { 'method': 'adaptive' })";
  }

  /** Scenario. */
  @FunctionalInterface
  private interface Scenario {
    /**
     * Runs the scenario.
     * @param results results
     */
    void run(Results results);
  }

  /** Results of a scenario. */
  private static final class Results {
    /** Results. */
    private final List<String> list = new ArrayList<>();

    /**
     * Runs a command and records if it was successful.
     * @param cmd command
     */
    void cmd(final Command cmd) {
      list.add(cmd + " -> " + (output(cmd) != null ? "ok" : "failed"));
    }

    /**
     * Runs a command and records its output.
     * @param cmd command
     */
    void out(final Command cmd) {
      final String output = output(cmd);
      list.add(cmd + " -> " + (output != null ? output : "failed"));
    }

    /**
     * Runs a query and records its result or the code of its error.
     * @param query query
     */
    void query(final String query) {
      String result;
      try {
        result = eval(query);
      } catch(final QueryIOException ex) {
        result = "error " + string(ex.getCause().qname().prefixId());
      } catch(final QueryException ex) {
        result = "error " + string(ex.qname().prefixId());
      } catch(final IOException | RuntimeException ex) {
        result = "error " + ex.getClass().getSimpleName();
      }
      list.add(query + " -> " + result);
    }

    /**
     * Records whether the database has a full-text index.
     */
    void index() {
      try {
        list.add("db:info ftindex -> " + eval("db:info('" + NAME + "')//ftindex/string()"));
      } catch(final QueryException | IOException ex) {
        list.add("db:info ftindex -> " + ex);
      }
      info();
      final String output = output(new InfoIndex(CmdIndexInfo.FULLTEXT));
      list.add("INFO INDEX FULLTEXT -> " +
        (output == null ? "failed" : output.contains(Text.NOT_AVAILABLE) ? "absent" : "present"));
    }

    /**
     * Records the resource counts and index flags of the database information.
     */
    void info() {
      final String output = output(new InfoDB());
      final String props = output == null ? "failed" : Stream.of(output.split("\\R")).
        map(String::trim).filter(l -> l.matches("(DOCUMENTS|BINARIES|VALUES|FTINDEX): .*")).
        collect(Collectors.joining(", "));
      list.add("INFO DB -> " + props);
    }

    /**
     * Records the full-text results of the database.
     */
    void probe() {
      for(final String term : new String[] { "dogs", "fox", "lazy", "replaced", "hunde", "put",
          "more", "inserted", "additional", "appended" }) {
        query(search(term));
      }
      query("count(db:get('" + NAME + "')//*[text() contains text 'dogs'])");
      query("ft:count(ft:search('" + NAME + "', 'dogs'))");
      query("db:get('" + NAME + "')//text()[. contains text 'fo.*' using wildcards] ! string()");
    }

    /**
     * Records the resources of the database.
     */
    void resources() {
      query("db:list-details('" + NAME + "') ! string-join((string(), @type, @content-type, " +
        "@size[../@type != 'value']), ' ')");
      query("let $m := db:get-binary('" + NAME + "') return " +
        "sort(map:keys($m)) ! (. || '=' || string($m(.)))");
      query("let $m := db:get-value('" + NAME + "') return " +
        "sort(map:keys($m)) ! (. || '=' || serialize($m(.), { 'method': 'adaptive' }))");
      query("db:get('" + NAME + "') ! (db:path(.) || '=' || serialize(.))");
    }

    /**
     * Records the exported documents and binary resources.
     * @param target target directory
     * @param paths paths of the exported documents and binary resources
     */
    void exported(final String target, final String... paths) {
      for(final String path : paths) {
        final IOFile file = new IOFile(target, path);
        try {
          list.add("exported " + path + " -> " + (file.exists() ? string(file.read()) : "missing"));
        } catch(final IOException ex) {
          list.add("exported " + path + " -> " + ex);
        }
      }
    }

    /**
     * Runs a command.
     * @param cmd command
     * @return output, or {@code null} if the command failed
     */
    private static String output(final Command cmd) {
      try {
        return cmd.execute(context);
      } catch(final BaseXException ex) {
        Util.debug(ex);
        return null;
      }
    }
  }

  /** Records files that are created in the database directory and the temporary directory. */
  private static final class Watch implements AutoCloseable {
    /** Prefix of the marker files. */
    private static final String MARKER = "marker-ef072f-";
    /** Watch service. */
    private final WatchService service;
    /** Watched directories. */
    private final Map<WatchKey, Path> dirs = new HashMap<>();
    /** Markers that are created after the scenario. */
    private final List<Path> markers = new ArrayList<>();

    /**
     * Constructor.
     */
    Watch() {
      try {
        service = FileSystems.getDefault().newWatchService();
        final IOFile dbpath = context.soptions.dbPath();
        dbpath.md();
        try(Stream<Path> paths = Files.walk(dbpath.file().toPath())) {
          for(final Path path : paths.filter(Files::isDirectory).toList()) register(path);
        }
        register(Paths.get(Prop.TEMPDIR));
      } catch(final IOException ex) {
        throw new UncheckedIOException(ex);
      }
    }

    /**
     * Registers a directory.
     * @param dir directory
     * @throws IOException I/O exception
     */
    private void register(final Path dir) throws IOException {
      dirs.put(dir.register(service, ENTRY_CREATE), dir);
    }

    /**
     * Returns the paths of all files and directories that have been created.
     * @return paths
     */
    List<String> created() {
      final List<String> created = new ArrayList<>();
      try {
        // a marker in each watched directory: all earlier events have been reported once it is seen
        for(final Path dir : new HashSet<>(dirs.values())) {
          if(Files.isDirectory(dir)) {
            markers.add(Files.createTempFile(dir, MARKER, ".tmp"));
          }
        }
        final java.util.Set<Path> pending = new HashSet<>(markers);
        while(!pending.isEmpty()) {
          final WatchKey key = service.poll(30, TimeUnit.SECONDS);
          assertNotNull(key, "Missing file events: " + pending);
          final Path dir = dirs.get(key);
          for(final WatchEvent<?> event : key.pollEvents()) {
            if(event.kind() == OVERFLOW) fail("Too many file events");
            final Path path = dir.resolve((Path) event.context());
            final String name = path.getFileName().toString();
            // ignored: markers (also of other test runs), temporary directory of the test runner
            if(!pending.remove(path) && !name.startsWith(MARKER) &&
                !name.startsWith("surefire")) {
              created.add(path.toString());
            }
          }
          key.reset();
        }
      } catch(final IOException ex) {
        throw new UncheckedIOException(ex);
      } catch(final InterruptedException ex) {
        throw new IllegalStateException(ex);
      }
      return created;
    }

    @Override
    public void close() {
      try {
        for(final Path marker : markers) Files.deleteIfExists(marker);
        service.close();
      } catch(final IOException ex) {
        throw new UncheckedIOException(ex);
      }
    }
  }
}
