# family, id, description, [(file, old, new)]
J='basex-core/src/main/java/org/basex/'
M = [
('A','A1','temp file created and removed while index files are written',[
 (J+'io/random/MemFile.java','''      final int len) {
    final int end = (int) pos + len;''','''      final int len) {
    try {
      java.nio.file.Files.delete(java.nio.file.Files.createTempFile("mem", ".tmp"));
    } catch(final java.io.IOException ex) {
      throw new java.io.UncheckedIOException(ex);
    }
    final int end = (int) pos + len;''')]),
('A','A2','headline path only: full-text index, resources still refused',[
 (J+'query/func/db/DbNew.java','''      final Update up, final DbOptions options, final QueryContext qc) throws QueryException {
''','''      final Update up, final DbOptions options, final QueryContext qc) throws QueryException {
    if(data.inMemory()) throw DB_MAINMEM_X.get(info, data.meta.name);
'''),
 (J+'core/cmd/BinaryPut.java','''    final Data data = context.data();
    if(path.isEmpty())''','''    final Data data = context.data();
    if(data.inMemory()) return error(NO_MAINMEM);
    if(path.isEmpty())''')]),
('A','A3','resources only: no full-text index in main memory',[
 (J+'data/MemData.java','''      case FULLTEXT               -> new FTBuilder(this);''','''      case FULLTEXT               -> throw new BaseXException(NO_MAINMEM);''')]),
('A','A4','index built once, updates not applied',[
 (J+'data/MemData.java','''    for(final ValueIndex index : valueIndexes()) index.finishUpdate();
    // the indexes''','''    // the indexes''')]),
('A','A5','stemming option ignored in main memory',[
 (J+'index/ft/FTBuilder.java','''    fto.set(FTFlag.ST, meta.stemming);''','''    fto.set(FTFlag.ST, meta.stemming && !data.inMemory());''')]),
('A','A7','resources missing in directory listings',[
 (J+'query/func/db/DbDir.java','''        files.children(data.meta.memPath(path, type), (fn, file) -> {''','''        files.children("none/", (fn, file) -> {'''),
 (J+'core/cmd/Dir.java','''        files.children(data.meta.memPath(path, type), (fn, file) -> {''','''        files.children("none/", (fn, file) -> {''')]),
('A','A8','binaries not exported',[
 (J+'core/cmd/Export.java','''mem != null ? mem.descendants(dir) :''','''mem != null ? new StringList() :''')]),
('A','A9','resources of another type at the same path not deleted',[
 (J+'index/resource/Resources.java','''      if(exists(path, type)) files.delete(type.filePath(path));''','''      if(false) files.delete(type.filePath(path));'''),
 (J+'query/up/primitives/db/DBDelete.java','''        files.delete(path);''','''        if(files == null) files.delete(path);''')]),
('A','A10','no error for a resource below a file',[
 (J+'io/random/MemFiles.java','''  public synchronized MemFile create(final String path) throws IOException {
    checkParents(path);''','''  public synchronized MemFile create(final String path) throws IOException {''')]),
('A','A11','config-only: MAINMEM ignored, database created on disk',[
 (J+'core/cmd/CreateDB.java','''      if(options.get(MainOptions.MAINMEM)) {''','''      if(false) {''')]),
('A','A12','renamed index files lost',[
 (J+'data/MetaData.java','''    else files.move(memName(source), memName(target));''','''    else files.delete(memName(source));''')]),
('B','B1','exact buffer growth',[
 (J+'io/random/MemFile.java','''Math.max(l, Array.newCapacity(length))''','''l''')]),
('B','B2','directory entries in reverse order',[
 (J+'io/random/MemFiles.java','''    for(final Map.Entry<String, MemFile> entry : below(path).entrySet()) {''','''    for(final Map.Entry<String, MemFile> entry :
        ((NavigableMap<String, MemFile>) below(path)).descendingMap().entrySet()) {''')]),
('B','B3','database size reports the size of the files in main memory',[
 (J+'data/MetaData.java','''      stats[1] = files.files(ResourceType.VALUE.dirName());''','''      stats[1] = files.files(ResourceType.VALUE.dirName());
      stats[2] = files.size("");''')]),
('B','B4','value resources report size 0',[
 (J+'query/func/db/DbListDetails.java','''            sz = file.length();''','''            sz = type == ResourceType.VALUE ? 0 : file.length();''')]),
]
M.append(('A','A13','directory moved into itself by RENAME (SQ probe finding)',[
 (J+'io/random/MemFiles.java','''    if(isDir(source) && (target.equals(source) || target.startsWith(prefix(source)))) {''','''    if(false) {''')]))
M.append(('A','A14','LIST reads resource sizes from the file system (crossing table finding)',[
 (J+'core/cmd/List.java','''            add(table, path, files != null ? files.get(type.filePath(path)).length() :
              type.filePath(bin, path).length(), type);''','''            add(table, path, type.filePath(bin, path).length(), type);''')]))
M.append(('A','A15','memory paths keep trailing slashes (SQ round 2 findings 1 and 3)',[
 (J+'index/resource/ResourceType.java','''    return path.isEmpty() ? dirName() : trim(dirName() + '/' + path);''','''    return path.isEmpty() ? dirName() : dirName() + '/' + path;'''),
 (J+'index/resource/ResourceType.java','''    return trim(dirName() + '/' + fileName(path));''','''    return dirName() + '/' + fileName(path);''')]))
M.append(('A','A16','RENAME of a source onto itself fails in main memory (SQ round 2 finding 2)',[
 (J+'core/cmd/Rename.java','''              if(!src.equals(trg)) {''','''              if(true) {''')]))

# ---- round 4: the resource storage refactor (ResourceFiles) moved the code of these mutants;
# ---- they are re-targeted with the same fault. Paths of main-memory files are relative, paths of
# ---- disk files absolute, so "!x.startsWith("/")" selects the main-memory side.
def _set(mid, desc, edits):
    for i, m in enumerate(M):
        if m[1] == mid:
            M[i] = (m[0], mid, desc, edits); return
    M.append(('A' if mid[0] != 'B' else 'B', mid, desc, edits))
R = J + 'index/resource/'
_set('A1', 'temp file created and removed while index files are written', [
 (J+'io/random/MemFile.java', '''    if(pos < 0 || len < 0) throw new IOException("Invalid position: " + pos);''',
  '''    if(pos < 0 || len < 0) throw new IOException("Invalid position: " + pos);
    java.nio.file.Files.delete(java.nio.file.Files.createTempFile("mem", ".tmp"));''')])
_set('A7', 'resources missing in directory listings', [
 (R+'MemResourceFiles.java', '''    files.children(dir, (name, file) ->''', '''    files.children("none/", (name, file) ->''')])
_set('A8', 'binaries not exported', [
 (J+'core/cmd/Export.java', '''    final StringList files = rf.descendants(dir);''',
  '''    final StringList files = dir.startsWith("/") ? rf.descendants(dir) : new StringList();''')])
_set('A9', 'resources of another type at the same path not deleted', [
 (R+'Resources.java', '''    if(files.isFile(file)) {
      files.delete(file);''', '''    if(files.isFile(file) && file.startsWith("/")) {
      files.delete(file);'''),
 (J+'query/up/primitives/db/DBDelete.java', '''      files.delete(path);
      // discard''', '''      if(path.startsWith("/")) files.delete(path);
      // discard''')])
_set('B1', 'exact buffer growth', [
 (J+'io/random/MemFile.java', '''Math.max(size, Math.min(SIZE, Array.newCapacity(cap)))''', '''size''')])
_set('B4', 'value resources report size 0', [
 (J+'query/func/db/DbListDetails.java', '''          sz = files.length(file);''',
  '''          sz = type == ResourceType.VALUE ? 0 : files.length(file);''')])
_set('A14', 'LIST reads resource sizes from the file system (crossing table finding)', [
 (J+'core/cmd/List.java', '''            add(table, path, files.length(files.file(path, type)), type);''',
  '''            add(table, path, new org.basex.io.IOFile(files.file(path, type)).length(), type);''')])
_set('A16', 'RENAME of a source onto itself fails in main memory (SQ round 2 finding 2)', [
 (R+'MemResourceFiles.java', '''    if(source.equals(target)) return;
''', '')])
# ---- round 4: wrong implementations named by the Test Quality review
_set('A17', 'input stream of a main-memory file returns the first buffer again (TQ 1)', [
 (J+'io/random/MemFile.java', '''          copy(pos, b, off, n);''', '''          copy(0, b, off, n);''')])
_set('A18', 'main-memory RENAME fails with a different message (TQ 2)', [
 (J+'core/cmd/Rename.java', '''            ok = !info(NAME_INVALID_X, target);''',
  '''            ok = !info(src.startsWith("/") ? NAME_INVALID_X : PATH_INVALID_X, target);''')])
_set('A19', 'main-memory DELETE counts a directory of binaries as one resource (TQ 3)', [
 (J+'core/cmd/Delete.java', '''    final int size = files.files(bin);''',
  '''    final int size = !bin.startsWith("/") && files.isDir(bin) ? 1 : files.files(bin);''')])
_set('A20', 'main-memory db:add replaces an existing binary or value (TQ 4)', [
 (J+'query/up/primitives/DBNew.java', '''          if(!replace) throw DB_CONFLICT5_X.get(info, path);''',
  '''          if(!replace && trgDir.startsWith("/")) throw DB_CONFLICT5_X.get(info, path);''')])
_set('A21', 'disk write truncates a binary that is read while it is stored back to its own path (SQ round 5)', [
 (J+'index/resource/DiskResourceFiles.java', '''    file.delete();
    try(BufferOutput out''', '''    if(file.isDir()) file.delete();
    try(BufferOutput out''')])
# ---- round 6: one storage abstraction (DataFiles with DiskFiles and MemFiles in org.basex.data)
# ---- replaced ResourceFiles and the main-memory store; mutants of moved code are re-targeted
# ---- with the same fault.
D = J + 'data/'
_set('A7', 'resources missing in directory listings', [
 (D+'MemFiles.java', '''    for(final Map.Entry<String, MemFile> entry : below(dir).entrySet()) {''',
  '''    for(final Map.Entry<String, MemFile> entry : below("none/").entrySet()) {''')])
_set('A10', 'no error for a resource below a file', [
 (D+'MemFiles.java', '''  private synchronized void put(final String path, final MemFile file) throws IOException {
    checkParents(path);''', '''  private synchronized void put(final String path, final MemFile file) throws IOException {''')])
_set('A12', 'renamed index files lost', [
 (D+'MetaData.java', '''    files.rename(path(source), path(target));''',
  '''    if(dir != null) files.rename(path(source), path(target));
    else files.delete(path(source));''')])
_set('B2', 'directory entries in reverse order', [
 (D+'MemFiles.java', '''    for(final Map.Entry<String, MemFile> entry : below(dir).entrySet()) {''',
  '''    for(final Map.Entry<String, MemFile> entry :
        ((NavigableMap<String, MemFile>) below(dir)).descendingMap().entrySet()) {''')])
_set('B3', 'database size reports the size of the files in main memory', [
 (D+'MetaData.java', '''        resources(ResourceType.VALUE), 0);''',
  '''        resources(ResourceType.VALUE), files.files(files.root()));''')])
_set('A13', 'directory moved into itself by RENAME (SQ probe finding)', [
 (D+'MemFiles.java', '''    if(isDir(source) && (target.equals(source) || target.startsWith(prefix(source)))) {''',
  '''    if(false) {''')])
_set('A16', 'RENAME of a source onto itself fails in main memory (SQ round 2 finding 2)', [
 (D+'MemFiles.java', '''    if(source.equals(target)) return;
''', '')])
_set('A21', 'disk write truncates a binary that is read while it is stored back to its own path (SQ round 5)', [
 (D+'DiskFiles.java', '''    file.delete();
    try(BufferOutput out''', '''    if(file.isDir()) file.delete();
    try(BufferOutput out''')])
# ---- round 6: Solution Quality finding (thesaurus databases in main memory)
_set('A22', 'thesaurus location only resolves databases on disk (SQ round 6)', [
 (J+'query/QueryParser.java', '''(qc.context.soptions.dbExists(location) ||
        qc.context.datas.pins(location) != 0)''', '''qc.context.soptions.dbExists(location)''')])
_set('A23', 'full-text options of a thesaurus database only adopted on disk (SQ round 6)', [
 (J+'query/expr/ft/ThesAccessor.java', '''    Data data = thesData;''',
  '''    Data data = thesData instanceof DiskData ? thesData : null;'''),
 (J+'query/expr/ft/ThesAccessor.java', '''      if((dt instanceof DiskData || qc.context.datas.pinned(dt)) &&''',
  '''      if(dt instanceof DiskData &&''')])

# ---- round 7 (TQ round 7): renames onto or below binaries, modification dates
_set('A24', 'RENAME replaces an existing binary in main memory (TQ round 7, finding 1)', [
 (D+'MemFiles.java', '''    if(replace) delete(target);
    else if(exists(target)) throw new FileAlreadyExistsException(target);''', '''    delete(target);''')])
_set('A25', 'renames below a binary are not refused in main memory (TQ round 7, finding 2)', [
 (D+'MemFiles.java', '''    checkParents(target);
''', '')])
_set('A26', 'main-memory files report the time 0 (TQ round 7, finding 3)', [
 (J+'io/random/MemFile.java', '''    return time;
  }''', '''    return 0;
  }''')])
_set('A27', 'resource dates keep the time of the first file at a path (TQ round 7, finding 3)', [
 (D+'MemFiles.java', '''    return file != null ? file.time() : 0;
  }''', '''    return file != null ? first.computeIfAbsent(path, p -> file.time()) : 0;
  }

  /** Times of the first files at the paths. */
  private final Map<String, Long> first = new HashMap<>();''')])
_set('A28', 'directories in listings report the time 0 (TQ round 7, finding 3, sibling)', [
 (D+'MemFiles.java', '''visitor.visit(child, true, 0, time);''', '''visitor.visit(child, true, 0, 0);'''),
 (D+'MemFiles.java', '''visitor.visit(child, true, 0, time);''', '''visitor.visit(child, true, 0, 0);''')])
_set('B5', 'time of a main-memory file is the time it was created, not of its last write', [
 (J+'io/random/MemFile.java', '''    time = System.currentTimeMillis();
''', ''),
 (J+'io/random/MemFile.java', '''    time = System.currentTimeMillis();
''', '')])

# ---- round 8 (SQ round 8): raw files of directories that are added to main-memory databases
_set('A29', 'raw files added to a main-memory database pass a temporary instance (SQ round 8)', [
 (J+'query/up/primitives/DBNew.java', '''    else if(!files) builder.binaries(target.meta.files());
''', '')])

# ---- round 9 (TQ round 9): resources stored more than one level below a binary
_CP = '''      final String parent = path.substring(0, s);
      if(!files.containsKey(parent)) continue;
      final int n = path.indexOf('/', s + 1);
      if(n == -1) throw new FileAlreadyExistsException(parent);
      throw new FileSystemException(path.substring(0, n), null, "Not a directory");'''
_NAD = '''      throw new FileSystemException(path.substring(0, n), null, "Not a directory");'''
_set('A30', 'a file parent is always reported as the existing file in main memory (TQ round 9)', [
 (D+'MemFiles.java', _CP, '''      final String parent = path.substring(0, s);
      if(files.containsKey(parent)) throw new FileAlreadyExistsException(parent);''')])
_set('A31', 'below a file parent, the parent directory is always reported (TQ round 9, sibling)', [
 (D+'MemFiles.java', _NAD, '''      throw new FileSystemException(path.substring(0, path.lastIndexOf('/')), null,
        "Not a directory");''')])
_set('B6', 'below a file parent, the paths reported by Java 21 (deeper paths name a deeper directory)', [
 (D+'MemFiles.java', _NAD, '''      final String dir = path.substring(0, path.lastIndexOf('/'));
      throw new FileSystemException(dir.lastIndexOf('/') == s ? dir :
        dir.substring(0, dir.lastIndexOf('/')), null, "Not a directory");''')])
