# Perspective Transfer – Developer notes

How the plug-in works, how to test it and how to build its update site. For its use, see
[USAGE.md](USAGE.md), for its installation [README.md](README.md).

## Setup

* The target platform is the running platform (RDi). The code is Java 8 and uses only what
  Eclipse 4.6 (RDi 9.6) has, so that the same plug-in runs in RDi 9.6, 9.8 and 9.9.
* Projects in `eclipse`:
  * `Perspective Transfer Plugin` with `Perspective Transfer Feature` is the product.
  * `Perspective Transfer JUnit` is a fragment of the plug-in with the tests, see [Tests](#tests).
  * `Perspective Transfer Update Site` builds the update site, see [Update site](#update-site).
  * `Perspective Transfer Launches (RDi 9.6)`, `(RDi 9.8)` and `(RDi 9.9)` have the launch
    configurations. Import only the project of the running RDi, because the selected bundles depend
    on the version.
* Projects in `build`:
  * `Perspective Transfer Build` sets the version and creates the files of the GitHub pages.
  * `Perspective Transfer Homepage` has the templates of the GitHub pages: the home page, the files
    page, the page of the update site and the logo.
* The GitHub pages with the update site are in the repository
  [perspective-transfer](https://github.com/tools-400/perspective-transfer), folder `docs`.
* The launch configurations `Perspective Transfer (de)` and `(en)` start a test instance with the UI
  tools of iAgentBridge on the port 39996, 39998 or 39999. The plug-ins of iAgentBridge come from
  the workspace: import and open the projects `iAgentBridge Core Plugin` and `iAgentBridge UI
  Plugin`.

## Architecture

All classes are below `de.tools400.perspectivetransfer` in `Perspective Transfer Plugin`.

| Package | Role |
|---|---|
| (root) | `PerspectiveTransferPlugin` (activator, logging), `Messages` |
| `preferencepages` | the preference page with the export |
| `dialogs` | `ImportPerspectivesDialog` and `ReadPerspectivesJob`, which reads the file in the background |
| `swt` | `CheckTable` and `FileField`, used by the page and the dialog |
| `transfer` | `PerspectiveTransfer` exports and imports, `PerspectiveFiles` reads a file |
| `model` | `SavedPerspective`, and `PerspectiveLayouts`, which reads and changes the XML of a layout |

### Eclipse does the transfer

Eclipse 4 has no API for the export and import of perspectives. The plug-in uses what the wizards of
the preferences use, the internal class
`org.eclipse.ui.internal.registry.ImportExportPespectiveHandler` of `org.eclipse.ui.workbench`. It
is the same in Eclipse 4.6, 4.23 and 4.31; check it for a new version of RDi.

* **Export**: on the event `org/eclipse/ui/internal/wizards/preferences/export/begin` the handler
  copies all saved perspectives into the preferences of `org.eclipse.ui.workbench`, one key
  `<name>_e4persp` each with the layout as XML. The plug-in exports the keys of the selected
  perspectives. The event `.../export/end` removes the keys again.
* **Import**: the handler listens to the preferences and creates a perspective as soon as a key
  `<name>_e4persp` is put. The event `.../import/end` removes the keys again.

What the plug-in adds, because Eclipse does not do it:

* **Missing views** are removed from the layout. Eclipse 4.6 shows an error tab for each of them,
  even if the view is closed in the perspective.
* **The ID decides** which perspective is replaced. The handler looks for the name only, so that a
  perspective of a plug-in from an RDi in another language would push the local one aside.
* **The old layout** of a perspective of a plug-in is removed from the snippets of the application
  model after the import. The handler leaves it there, and Eclipse uses the first one. Because it is
  removed at the end, nothing is lost if Eclipse rejects the new layout.

## Tests

| Launch configuration | Content |
|---|---|
| `Perspective Transfer JUnit` | plain JUnit tests: XML of the layouts, message texts of both languages |
| `Perspective Transfer Workbench Tests` | JUnit Plug-in Tests in a workbench of its own: export, import and the import dialog |

`fragment.xml` contributes perspectives for the tests. An import changes a perspective of a plug-in
until the restart, therefore each test uses its own one. Run both launch configurations in RDi 9.6,
9.8 and 9.9.

## Update site

Build it in RDi 9.6, the oldest supported version. This repository and `perspective-transfer` must
lie directly in the workspace folder, because the build searches the projects there.

1. Set the new version in `build.version` of
   `build/Perspective Transfer Build/build/build.properties`. RDi does not offer an update with an
   unchanged version.
2. Run the target `build` with the launch configuration `Perspective Transfer Build build.xml`. It
   writes the version into `MANIFEST.MF`, `feature.xml` and `site.xml`, and empties the update site.
3. Choose *PDE Tools > Build Site* in the context menu of `site.xml`.
4. Run the target `createGitHubFiles`. It writes the ZIP file, the update site and the pages to
   `build/Perspective Transfer Build/upload`.
5. Run the target `uploadGitHubFiles`. It empties `docs` of `perspective-transfer`, for a beta
   version `docs/beta-version`, and copies the new files there. Change the pages therefore in
   `Perspective Transfer Homepage`, never in `docs`.

The built files are not in Git of this repository.

## Release

A release version ends with `.r`, a beta version with `.bNNN`.

1. Build the update site with the release version, see [Update site](#update-site).
2. Commit `Prepare v<version>.` and push it. The workflow `.github/workflows/tag-release.yml` tags
   the commit with `v<version>`.
3. Commit `Release v<version>.` in the repository `perspective-transfer` and push it within 30 minutes.
   GitHub Pages publishes the update site, and the workflow `release.yml` tags the commit and creates
   the GitHub release with the ZIP file.

The workflow `.github/workflows/mirror-release.yml` copies this release into this repository.

## Shared build.xml

`build.xml` is shared with the other tools-400 plug-ins and must stay byte-identical: change it in
all of them or not at all. The settings of this plug-in are in `build.properties`. It has no help
and no manual.
