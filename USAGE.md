# Perspective Transfer – Usage

How to export and import perspectives. For what Perspective Transfer is for and how to install it,
see [README.md](README.md).

Everything is on the preference page *Window > Preferences > General > Perspectives > Import and
Export*.

## Exporting Perspectives

The page lists the perspectives that you saved in this workspace with *Window > Perspective > Save
Perspective As...*. Perspectives that come with RDi and that you did not save are not listed.

1. Select the perspectives.
2. Enter the full path of the file in *To file*, or choose it with *Browse...*.
3. Click *Export*. If the file already exists, you are asked whether to replace it.

If the export fails, an existing file stays as it is.

## Importing Perspectives

1. Click *Import...*.
2. Enter the path of the file in *From file*, or choose it with *Browse...*. The dialog also reads
   files written with *File > Export > General > Preferences*, if they contain perspectives.
3. Check the list. All perspectives of the file are selected at first:
   * *Action* tells whether a perspective is new or replaces one of the workspace. If the replaced
     one has another name, because the file comes from an RDi in another language, the column shows
     its name. It keeps this name.
   * *Missing Views* is the number of open views that do not exist in this RDi. Select a row to see
     their IDs below the list.
4. Click *Import*.

Open an imported perspective with *Window > Perspective > Open Perspective > Other...*.

If a replaced perspective is open, it keeps its old layout until you choose *Window > Perspective >
Reset Perspective*. The message after the import names these perspectives.

## Limitations

* Views that do not exist in the target RDi are left out for good. If you install the missing
  plug-in later, import the file again.
* If you export to a server that cannot be reached, RDi does not respond until Windows gives up,
  which can take more than half a minute.
