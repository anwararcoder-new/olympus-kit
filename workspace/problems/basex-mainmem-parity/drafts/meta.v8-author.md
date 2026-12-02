A main-memory version of any database should return the same results as running the same series of commands and queries against an equivalent database on disk, with the same input data and settings. This includes the outcome when a document and a resource share the same path, and the error returned when an operation fails. Currently, main-memory databases do not accept a full-text index, or binary or value resources.

A full-text index may be created and dropped using all valid options, and both the database and the index provide the same information about themselves. All valid full-text expressions and functions give the same results, regardless of index type and options, and whether updates were made to affected documents and nodes, with or without UPDINDEX, before and after OPTIMIZE.

All valid commands and db functions may be used to store, access, replace, rename and remove binary and value resources, which are then listed, returned with detail, included in database information and exported, just as if they were on disk.

No files are created on disk as a result of any operations on the database, including those that create and immediately delete files, and only an export creates files (in the specified location). Creating an in-memory copy of a disk-based database, running OPTIMIZE ALL, and persisting the data on close are outside the scope of this task.
