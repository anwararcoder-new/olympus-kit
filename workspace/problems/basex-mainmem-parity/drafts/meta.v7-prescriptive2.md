Main-memory databases should behave exactly like their disk equivalent, a disk database created from identical inputs and settings and given identical commands and queries, down to the outcome when documents and resources share a path and the error raised when an operation fails. Today a main-memory database refuses a full-text index and binary and value resources, all of which its disk equivalent accepts.

The full-text index can be created and dropped in every way the disk equivalent allows, and the database and index information report it in the same way. Full-text expressions and `ft` functions return the same results for every index and query option, also after updates to documents and nodes with or without `UPDINDEX` and after a subsequent `OPTIMIZE`.

Binary and value resources can be stored, read, replaced, renamed and deleted with the same commands and `db` functions as on disk, and they show up in listings, resource details, database information and exports in the same way.

Nothing of the database is written to disk: no new files appear under the database path or in the temp folder while it is in use, even if they are immediately removed, and only an export writes files, into its target path. Loading a pre-existing disk database into main memory, `OPTIMIZE ALL` and retaining data after the database is closed are beyond the remit of this work.
