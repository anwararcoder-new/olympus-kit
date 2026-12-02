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
