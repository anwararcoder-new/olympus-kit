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
