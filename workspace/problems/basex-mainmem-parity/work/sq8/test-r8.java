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
public final class MainMemDatabaseef072fTest extends SandboxTest {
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
  /** Thesaurus. */
  private static final String THESAURUS =
    "<thesaurus xmlns='http://www.w3.org/2007/xqftts/thesaurus'>" +
    "<entry><term>car</term><synonym><term>automobile</term>" +
    "<relationship>UF</relationship></synonym></entry>" +
    "<entry><term>café</term><synonym><term>coffee</term>" +
    "<relationship>UF</relationship></synonym></entry></thesaurus>";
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
    final byte[] large = new byte[300000];
    new Random(3).nextBytes(large);
    try {
      new IOFile(input, "large.bin").write(large);
    } catch(final IOException ex) {
      throw new UncheckedIOException(ex);
    }
  }

  /** Closes and drops the test database. */
  @AfterEach public void cleanUp() {
    execute(new Close());
    reset();
    execute(new DropDB(NAME));
  }

  /** Builds, reports, uses and drops the full-text index in all supported ways. */
  @Test public void fullTextIndexLifecycle() {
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
    for(final boolean updindex : new boolean[] { false, true }) {
      compare(r -> {
        r.cmd(new Set(MainOptions.UPDINDEX, updindex));
        r.cmd(new Set(MainOptions.FTINDEX, true));
        r.cmd(new CreateDB(NAME));
        r.index();
        r.query(search("dogs"));
        r.cmd(new Add("x.xml", DOCS));
        r.probe();
        r.cmd(new Delete("x.xml"));
        r.query(tokens());
        r.cmd(new Set(MainOptions.FTINDEX, false));
        r.cmd(new Add("y.xml", DOCS));
        r.cmd(new CreateIndex(CmdIndex.FULLTEXT));
        r.index();
        r.query("insert node <doc>late lazy dogs</doc> into db:get('" + NAME + "', 'y.xml')/docs");
        r.probe();
        r.query("db:optimize('" + NAME + "', false(), { 'ftindex': true(), 'stemming': true(), " +
          "'language': 'de', 'casesens': true() })");
        r.index();
        r.query(search("Hunde"));
        r.query(search("hund"));
        r.query(tokens());
      });
    }
    completed();
  }

  /** Full-text results for all combinations of the index options. */
  @Test public void fullTextIndexOptions() {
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
    completed();
  }

  /** Full-text results for included elements and mixed content. */
  @Test public void fullTextIndexIncludes() {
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
    completed();
  }

  /** Full-text results for query options, operators and functions. */
  @Test public void fullTextQueryOptions() {
    for(final boolean stemming : new boolean[] { false, true }) {
      compare(r -> {
        r.cmd(new Set(MainOptions.STEMMING, stemming));
        r.cmd(new Set(MainOptions.FTINDEX, true));
        r.cmd(new CreateDB(NAME, DOCS));
        for(final String options : new String[] { "'mode': 'any'", "'mode': 'any word'",
            "'mode': 'all'", "'ordered': true()",
            "'distance': { 'min': 0, 'max': 2, 'unit': 'words' }",
            "'window': { 'size': 4, 'unit': 'words' }",
            "'scope': { 'same': true(), 'unit': 'sentence' }" }) {
          for(final String term : new String[] { "the dogs", "dogs lazy", "lazy dogs", "the",
              "fox dog", "quick brown foxes jumped over the lazy dogs" }) {
            r.query(search(term, options));
          }
        }
        final String docs = "db:get('" + NAME + "')//doc";
        for(final String selection : new String[] {
            "'dogs' ftand 'fox'", "'dogs' ftor 'café'", "'dogs' ftand ftnot 'lazy'",
            "'dogs' not in 'lazy dogs'", "'the' at start", "'dogs' at end",
            "'dogs are running a fox runs and a dog ran' entire content",
            "('quick' ftand 'dogs') distance at most 6 words",
            "('quick' ftand 'dogs') window 3 words", "('dogs' ftand 'quick') ordered",
            "'dog' occurs at least 2 times", "('fox' ftand 'dog') same sentence",
            "'the lazy dogs' using stop words ('the')", "'dogs' weight { 0.5 } ftor 'fox'",
            "{ 'lazy', 'dogs' } all words", "{ 'lazy', 'brown' } any word" }) {
          r.query("string-join(" + docs + "[text() contains text " + selection +
            "] ! string(), '|')");
        }
        r.query("for $d score $s in " + docs + "[text() contains text 'dogs' ftor 'fox'] " +
          "return string($d) || ' ' || round($s, 6)");
        r.query("ft:search('" + NAME + "', ('dogs', 'fox')) ! (string() || ' ' || " +
          "round(ft:score(.), 6))");
        r.query("serialize(ft:extract(" + docs + "[text() contains text 'fox'], 'b', 1))");
        r.query("serialize(ft:mark(" + docs + "[text() contains text 'dogs' ftor 'fox'], 'hit'))");
        r.query("string-join(ft:tokens('" + NAME + "', 'd') ! (. || ':' || @count), ' ')");
      });
    }
    // thesaurus in a database, which may have been created with other full-text options
    for(final boolean diacritics : new boolean[] { false, true }) {
      compare(r -> {
        r.cmd(new Set(MainOptions.DIACRITICS, diacritics));
        r.cmd(new CreateDB(NAME, THESAURUS));
        r.cmd(new Set(MainOptions.DIACRITICS, false));
        for(final String term : new String[] { "car", "cafe", "café" }) {
          r.query("<x>automobile coffee</x>[text() contains text '" + term +
            "' using thesaurus at '" + NAME + "'] ! string()");
          r.query("ft:thesaurus(db:get('" + NAME + "'), '" + term + "')");
        }
      });
    }
    completed();
  }

  /** Full-text results after document and node updates, with and without UPDINDEX. */
  @Test public void fullTextIndexUpdates() {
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
        r.cmd(new Add("a/one.xml", "<doc>first dogs</doc>"));
        r.cmd(new Add("a/two.xml", "<doc>second fox</doc>"));
        r.cmd(new Rename("a/one.xml", "b/one.xml"));
        r.probe();
        r.query("db:rename('" + NAME + "', 'a', 'c')");
        r.query("db:put('" + NAME + "', <doc>put dogs</doc>, 'c/two.xml')");
        r.cmd(new Add("dir", path("dir")));
        r.probe();
        r.query("db:get('" + NAME + "') ! db:path(.)");
        r.cmd(new Optimize());
        r.probe();
        r.query(tokens());
      });
      assertTrue(disk.stream().anyMatch(s -> s.contains("inserted lazy fox")), disk::toString);
    }
    completed();
  }

  /** Full-text results after generated update histories. */
  @Test public void fullTextIndexHistories() {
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
    completed();
  }

  /** Binary resources: commands and functions for storing, reading, renaming and deleting. */
  @Test public void binaryResources() {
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
      r.query("db:put-binary('" + NAME + "', xs:hexBinary('01'), 'del/a.bin'), " +
        "db:put-binary('" + NAME + "', xs:hexBinary('02'), 'del/sub/b.bin')");
      r.cmd(new Delete("del"));
      r.query("db:delete('" + NAME + "', 'renamed')");
      r.resources();
      r.query("for $p in ('bin2/a2.bin', 'renamed/y.bin') return db:exists('" + NAME + "', $p)");
      r.query("let $m := db:get-binary('" + NAME + "') return " +
        "sort(map:keys($m)) ! (. || '=' || string($m(.)))");
    });
    final String target = export.path();
    compare(r -> {
      r.cmd(new CreateDB(NAME, "<root/>"));
      final String large = "file:read-binary('" + path("large.bin") + "')";
      r.cmd(new BinaryPut("large.bin", path("large.bin")));
      r.query("db:get-binary('" + NAME + "', 'large.bin') = " + large);
      r.query("db:put-binary('" + NAME + "', db:get-binary('" + NAME + "', 'large.bin'), " +
        "'copy.bin')");
      r.query("db:put-binary('" + NAME + "', db:get-binary('" + NAME + "', 'large.bin'), " +
        "'large.bin')");
      r.query("db:get-binary('" + NAME + "', 'large.bin') = " + large);
      r.query("db:put-binary('" + NAME + "', string-join((1 to 100000) ! string()), 'text.bin')");
      r.cmd(new Rename("copy.bin", "moved/copy.bin"));
      r.query("db:get-binary('" + NAME + "', 'moved/copy.bin') = " + large);
      r.query("db:get-binary('" + NAME + "', 'text.bin') = " +
        "bin:encode-string(string-join((1 to 100000) ! string()))");
      r.resources();
      r.query("db:list-details('" + NAME + "') ! string-join((string(), @size), ' ')");
      export.delete();
      r.cmd(new Export(target));
      r.query("file:read-binary('" + target + "/moved/copy.bin') = " + large);
      export.delete();
    });
    // paths with trailing slashes
    compare(r -> {
      r.cmd(new CreateDB(NAME, "<root/>"));
      r.query("db:put-binary('" + NAME + "', xs:hexBinary('41'), 'x/bin.txt'), " +
        "db:put-binary('" + NAME + "', xs:hexBinary('42'), 'bd/b2'), " +
        "db:put-binary('" + NAME + "', xs:hexBinary('43'), 'bd/sub/b3')");
      r.query("db:exists('" + NAME + "', 'x/bin.txt/'), db:type('" + NAME + "', 'x/bin.txt/'), " +
        "string(db:get-binary('" + NAME + "', 'x/bin.txt/'))");
      r.out(new BinaryGet("x/bin.txt/"));
      r.cmd(new Delete("x/bin.txt/"));
      r.resources();
      r.query("db:rename('" + NAME + "', 'bd/', 'nd')");
      r.resources();
      r.cmd(new Rename("nd/", "nd"));
      r.cmd(new Rename("nd/sub/", "sd"));
      r.query("let $m := db:get-binary('" + NAME + "') return " +
        "sort(map:keys($m)) ! (. || '=' || string($m(.)))");
    });
    completed();
  }

  /** Binary resources that are added as raw input. */
  @Test public void rawResources() {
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
    // raw files of directories that are added at the paths of existing resources or below a binary
    compare(r -> {
      r.cmd(new CreateDB(NAME, "<root/>"));
      r.query("db:put-binary('" + NAME + "', xs:hexBinary('01'), 'x/c.txt'), " +
        "db:put-binary('" + NAME + "', xs:hexBinary('02'), 'x/sub/d.bin/e'), " +
        "db:put-binary('" + NAME + "', xs:hexBinary('03'), 'y'), " +
        "db:add('" + NAME + "', <old/>, 'z/old.xml')");
      for(final String target : new String[] { "x/", "x/", "y/" }) {
        r.query("db:add('" + NAME + "', '" + path("dir") + "', '" + target + "', " +
          "{ 'addraw': true() })");
        r.resources();
      }
      r.query("db:put('" + NAME + "', '" + path("dir") + "', 'z/', { 'addraw': true() })");
      r.resources();
    });
    completed();
  }

  /** Value resources: storing, reading, replacing and deleting. */
  @Test public void valueResources() {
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
    completed();
  }

  /** Listings, resource details and database information. */
  @Test public void resourceListings() {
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
      for(final String dir : new String[] { "", "dir", "dir/sub", "missing" }) r.listing(dir);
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
      // modification dates of resources that are stored, and replaced more than a second later
      for(int i = 1; i <= 2; i++) {
        if(i == 2) Performance.sleep(1100);
        final long start = System.currentTimeMillis();
        r.query("db:put-binary('" + NAME + "', xs:hexBinary('0" + i + "'), 'dates/b.bin'), " +
          "db:put-value('" + NAME + "', " + i + ", 'dates/v')");
        r.modified(start, System.currentTimeMillis(), "dates", i == 1);
      }
    });
    completed();
  }

  /** Exports of documents and binary resources. */
  @Test public void resourceExport() {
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
    completed();
  }

  /** Documents, binaries and values that are stored at the same path. */
  @Test public void samePath() {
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
    for(final boolean updindex : new boolean[] { false, true }) {
      compare(r -> {
        r.cmd(new Set(MainOptions.UPDINDEX, updindex));
        r.cmd(new Set(MainOptions.FTINDEX, true));
        r.cmd(new CreateDB(NAME, DOCS));
        r.cmd(new Add("p.xml", "<doc>lazy dogs in p</doc>"));
        r.query("db:put-value('" + NAME + "', 'v', 'val')");
        r.query("db:put-binary('" + NAME + "', xs:hexBinary('02'), 'p.xml')");
        r.probe();
        r.query("db:put('" + NAME + "', <doc>back again dogs</doc>, 'val')");
        r.probe();
        r.cmd(new Optimize());
        r.resources();
        r.index();
        r.query("db:optimize('" + NAME + "', false(), { 'ftindex': false() })");
        r.resources();
      });
    }
    completed();
  }

  /** Errors raised for resources. */
  @Test public void resourceErrors() {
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
      r.query("db:add('" + NAME + "', xs:hexBinary('09'), 'b')");
      r.query("db:add('" + NAME + "', 2, 'v')");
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
      r.cmd(new Rename("dir", "dir/sub"));
      r.cmd(new Rename("vdir", "vdir/sub"));
      r.resources();
    });
    // renaming binaries and directories to the path of an existing resource or below a binary
    compare(r -> {
      r.cmd(new CreateDB(NAME, "<a/>"));
      r.cmd(new BinaryPut("x.bin", path("a.bin")));
      r.cmd(new BinaryPut("y.bin", path("b.txt")));
      r.query("db:put-binary('" + NAME + "', xs:hexBinary('01'), 'b'), " +
        "db:put-binary('" + NAME + "', xs:hexBinary('02'), 'dir/x')");
      r.cmd(new Rename("x.bin", "y.bin"));
      r.cmd(new Rename("x.bin", "dir"));
      r.cmd(new Rename("dir", "y.bin"));
      r.cmd(new Rename("dir/x", "b/y"));
      r.cmd(new Rename("dir", "b/d"));
      r.query("db:rename('" + NAME + "', 'dir/x', 'b/z')");
      r.query("db:rename('" + NAME + "', 'dir', 'b/e')");
      r.resources();
    });
    completed();
  }

  /** A main-memory database with a larger full-text index and resources creates no files. */
  @Test public void noFiles() {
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
    completed();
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

  /**
   * Records that the calling test has run to its end: if the system property
   * {@code ef072f.completed} names a directory, a file with the name of the test is created in it.
   * A test that is reported as successful without such a file has not run to its end, for example
   * because an error was suppressed.
   */
  private static void completed() {
    final String dir = System.getProperty("ef072f.completed");
    if(dir == null) return;
    final String name = StackWalker.getInstance().walk(frames -> frames.skip(1).findFirst()).
      orElseThrow().getMethodName();
    try {
      Files.writeString(Paths.get(dir, name), name);
    } catch(final IOException ex) {
      throw new UncheckedIOException(ex);
    }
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
     * Runs a command and records its info or error message.
     * @param cmd command
     */
    void cmd(final Command cmd) {
      list.add(cmd + " -> " + result(cmd, false));
    }

    /**
     * Runs a command and records its output or error message.
     * @param cmd command
     */
    void out(final Command cmd) {
      list.add(cmd + " -> " + result(cmd, true));
    }

    /**
     * Runs a command and returns its info or output, or its error message.
     * @param cmd command
     * @param output return output instead of info
     * @return result
     */
    private static String result(final Command cmd, final boolean output) {
      try {
        final String out = cmd.execute(context);
        return output ? out : "ok: " + timeless(cmd.info());
      } catch(final BaseXException ex) {
        return "failed: " + timeless(ex.getMessage());
      }
    }

    /**
     * Removes the measured times and the path of the database directory from an info or error
     * message.
     * @param message message
     * @return message without times and database directory
     */
    private static String timeless(final String message) {
      return message.replace(context.soptions.dbPath(NAME).path() + '/', "").
        replaceAll(" in \\d+(\\.\\d+)? ms", "").trim();
    }

    /**
     * Runs a query and records its result or the code of its error.
     * @param query query
     */
    void query(final String query) {
      query(query, query);
    }

    /**
     * Runs a query and records its result or the code of its error.
     * @param label label of the result
     * @param query query
     */
    private void query(final String label, final String query) {
      String result;
      try {
        result = eval(query);
      } catch(final QueryIOException ex) {
        result = "error " + string(ex.getCause().qname().prefixId());
      } catch(final QueryException ex) {
        result = "error " + string(ex.qname().prefixId());
      } catch(final IOException ex) {
        result = "error " + ex.getClass().getSimpleName();
      }
      list.add(label + " -> " + result);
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
     * Records the resources listed by the LIST command, without the sizes of value resources.
     * @param path path
     */
    void listing(final String path) {
      final Command cmd = new org.basex.core.cmd.List(NAME, path);
      final String output = output(cmd);
      list.add(cmd + " -> " + (output == null ? "failed" :
        output.replaceAll("(?m)^(\\S+ +value +\\S+ +)\\d+", "$1")));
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
     * Records if the modification dates of the resources in a directory lie in the time span in
     * which the resources were stored. The span is extended by a second, as file systems may store
     * dates with a lower precision or take them from a coarser clock.
     * @param start time before the resources were stored
     * @param end time after the resources were stored
     * @param dir name of a directory in the root directory of the database
     * @param created also check the date of the directory, which was created in the time span
     */
    void modified(final long start, final long end, final String dir, final boolean created) {
      query("modification dates in " + dir, "(db:list-details('" + NAME + "', '" + dir + "'), " +
        "db:dir('" + NAME + "', '" + dir + "')" +
        (created ? ", db:dir('" + NAME + "', '')[. = '" + dir + "']" : "") + ") ! " +
        "(convert:dateTime-to-integer(xs:dateTime(@modified-date)) - " + start + ") ! " +
        "(. >= -1000 and . <= " + (end - start + 1000) + ")");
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
    /** Entries of the watched directories before the scenario. */
    private final java.util.Set<Path> before;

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
        before = entries();
      } catch(final IOException ex) {
        throw new UncheckedIOException(ex);
      }
    }

    /**
     * Returns all entries of the database directory and the entries of the temporary directory.
     * @return paths
     * @throws IOException I/O exception
     */
    private static java.util.Set<Path> entries() throws IOException {
      final java.util.Set<Path> entries = new HashSet<>();
      try(Stream<Path> paths = Files.walk(context.soptions.dbPath().file().toPath())) {
        paths.forEach(entries::add);
      }
      try(Stream<Path> paths = Files.list(Paths.get(Prop.TEMPDIR))) {
        paths.forEach(entries::add);
      }
      return entries;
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
        // entries that exist now, also if no event was reported for them
        for(final Path path : entries()) {
          final String name = path.getFileName().toString();
          if(!before.contains(path) && !markers.contains(path) && !name.startsWith(MARKER) &&
              !name.startsWith("surefire") && !created.contains(path.toString())) {
            created.add(path.toString());
          }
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
