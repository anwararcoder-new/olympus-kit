A main-memory version of any database should return the same results as running the same series of commands and queries against an equivalent database on disk, with the same input data and settings, down to the outcome when a document and a resource share a path and the error returned when an operation fails. Currently, main-memory databases do not accept a full-text index, or binary or value resources.

A full-text index may be created and dropped in all the ways a disk database allows, and all valid full-text expressions and functions give the same results with any index and query options, also after updates with or without UPDINDEX and after OPTIMIZE.

Binary and value resources can be stored and used with all valid commands and db functions, just as if they were on disk.

No files are created on disk while the database is in use, not even ones that are deleted right away, except by an export into its target location. Creating an in-memory copy of a disk-based database, running OPTIMIZE ALL, and persisting the data on close are outside the scope of this task.
