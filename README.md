# Perspective Transfer

*Exports and imports selected saved perspectives of RDi.*

Perspective Transfer is a plug-in for IBM Rational Developer for i (RDi). It transfers the
perspectives that you saved with *Window > Perspective > Save Perspective As...* from one RDi or
workspace to another, for example from RDi 9.8 to RDi 9.6 and 9.9.

Further information is available on the [Perspective Transfer web site](https://tools-400.github.io/perspective-transfer/).

## Features

* **Export**: writes the selected perspectives into a preference file (`*.epf`), without the other
  preferences of the workspace.
* **Import**: shows the perspectives of a file, whether each of them is new or replaces one of the
  workspace, and which of its views do not exist in this RDi. Only the selected ones are imported.
* **Different RDi versions**: views that do not exist in the target RDi are left out, so that
  RDi 9.6 does not show an error tab for each of them.
* **Different languages**: a perspective of a plug-in, that you saved under its own name, replaces
  the right one, for example *Resource* of an English RDi the *Ressource* of a German one.
* The preference page is available in English and German.

## Requirements

* RDi 9.6.0.13 or later, 9.8 or 9.9.

## Installation

1. Choose *Help > Install New Software...* in RDi.
2. Click *Add...* and enter the URL of the update site:
   `https://tools-400.github.io/perspective-transfer/update-site/eclipse/rdi8.0/`
3. Select *Perspective Transfer*, finish the wizard and restart RDi.

*Help > Check for Updates* finds a new version.

Without access to the Internet, download the ZIP file from the
[files page](https://tools-400.github.io/perspective-transfer/files/). Do not unpack it, but select
it with *Add...* and *Archive...* in step 2.

## Usage

How to export and import perspectives: [USAGE.md](USAGE.md).

## For developers

How the plug-in works internally, how to run the tests and how to build the update site:
[DEVELOPMENT.md](DEVELOPMENT.md).

## Liability

This software is free and provided without warranty. You use it at your own risk: test it with
non-critical data first, and back up your data before you use it. The [license](LICENSE) applies in
addition.

## See Also

* [Perspective Transfer web site](https://tools-400.github.io/perspective-transfer/)
* [Perspective Transfer Update Site](https://github.com/tools-400/perspective-transfer)
