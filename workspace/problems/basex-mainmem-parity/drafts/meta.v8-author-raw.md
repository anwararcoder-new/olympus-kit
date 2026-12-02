A main-memory version of any database should return the same results as running the same series of commands and queries against an equivalent database on disk, with the same input data. This includes returning an error if a document or resource has more than one path. Currently, main-memory does not accept a full-text index, or binary or value resources.

A full-text index may be created and dropped using all valid options, and both the database and the index provide similar information about themselves. All valid full-text expressions and functions give consistent results, regardless of index type and options, and whether updates were made to affected documents and nodes, with or without UPDINDEX, followed by OPTIMIZE.

All valid commands and db functions may be used to store, access, replace, rename and remove binary and value resources, which are then listed, returned with detail, included in database information and exported, just as if they were on disk.

No files are created on disk as a result of any operations on the database, including those that create and immediately delete files, and only an export creates files (in the specified location). Creating an in-memory copy of a disk-based database, running OPTIMIZE ALL, and persisting the data on close are outside the scope of this paper.
