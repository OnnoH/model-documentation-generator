# Model Documentation Generator

[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](https://opensource.org/licenses/Apache-2.0)

![Compatible with: Camunda Platform 8](https://img.shields.io/badge/Compatible%20with-Camunda%20Platform%208-0072Ce)

Generate human-friendly documentation (HTML or Markdown) from a BPMN 2.0/DMN 1.3 diagram file.

This project parses a BPMN or DMN file (including Camunda/Zeebe extensions) and produces a structured document with:
- Overview information (definitions id, exporter, execution platform versions)
- Collaboration details and participants
- Processes, lanes, tasks, gateways, and events
- Global artifacts (messages, signals, escalations, errors, categories)

The output is rendered via FreeMarker templates and written next to your input model file. If an SVG with the same base name exists, the document will embed it for visual context.

XML schema definitions for both BPMN and DMN are maintained by the Objects Management Group Standards Development Organization (OMG-SDO for short) and can be found here : https://www.omg.org/spec/ 

---

## Features
- CLI tool powered by picocli (single command: generate)
- Output formats: HTML (default) and Markdown
- Optional behavior flags:
  - Suppress empty sections to keep docs concise
  - Open all sections by default in HTML (details/summary blocks)
- Camunda/Zeebe extension awareness (e.g., execution platform metadata, IO mappings, headers, properties, versionTag)
- Template-based rendering (easy to customize)
- Bring your own FreeMarker templates and stylesheet without rebuilding (`--template-dir`, `--style-file`)

## Requirements
- Java 21 (JDK) installed and available on your PATH
- Maven 3.9+

Note: The POM targets Java 23. If you must use an older JDK, you can lower the java.version and compiler release in `pom.xml` accordingly, but this project is configured and tested for 23.

## Build
```
mvn -q clean package
```
This will also run JAXB code generation for the BPMN/XSD schema bindings during the build.

## Run
You can run the CLI using the Maven Exec plugin without changing the POM by specifying full coordinates:

```
mvn -q org.codehaus.mojo:exec-maven-plugin:3.5.0:java \
  -Dexec.mainClass=nl.onnoh.mdg.GenerateDocumentation \
  -Dexec.args="<path/to/your.bpmn> [options]"
```

Alternatively, if you prefer running the compiled classes directly, ensure dependencies are on the classpath (e.g., via a fat jar or your IDE). The canonical entrypoint is `nl.onnoh.mdg.GenerateDocumentation`.

### Command
```
Usage: generate [-hosV] [-of=<outputFormat>] <modelFile> [COMMAND]
Generate documentation for given BPMN or DMN file.
      <modelFile>       The BPMN/DMN file to document.
  -h, --help            Show this help message and exit.
  -o, --open-sections   Open all sections (default: false).
      -of, --output-format=<outputFormat>
                        The document format (default: html).
  -s, --suppress-empty-sections
                        Suppress empty sections (default: false).
      -sf, --style-file=<styleFile>
                        Stylesheet the generated HTML links to (default:
                          ../templates/style/markdown.css).
      -td, --template-dir=<templateDir>
                        Directory with your own FreeMarker templates, laid out
                          like the bundled ones. Templates missing from the
                          directory are taken from the bundled ones.
  -V, --version         Print version information and exit.
Commands:
  bpmn  Handling BPMN files
  dmn   Handling DMN files
  help  Display help information about the specified command.
```

### Output
- Output file is written in the same directory as the input, with extension based on the chosen output format, e.g.:
  - `diagram.bpmn` -> `diagram.html`
  - `diagram.bpmn` -> `diagram.markdown`
- If an SVG is present with the same base name (e.g., `diagram.svg` next to `diagram.bpmn`), it will be referenced in the generated doc.

## Examples
Assuming you want to document the sample diagram included in this repo:

```
# HTML (default)
mvn -q org.codehaus.mojo:exec-maven-plugin:3.5.0:java \
  -Dexec.mainClass=nl.onnoh.mdg.GenerateDocumentation \
  -Dexec.args="src/main/resources/bpmn/all_elements.bpmn"

# Markdown
mvn -q org.codehaus.mojo:exec-maven-plugin:3.5.0:java \
  -Dexec.mainClass=nl.onnoh.mdg.GenerateDocumentation \
  -Dexec.args="src/main/resources/bpmn/all_elements.bpmn --output-format markdown"

# Suppress empty sections and open sections (HTML only effect)
mvn -q org.codehaus.mojo:exec-maven-plugin:3.5.0:java \
  -Dexec.mainClass=nl.onnoh.mdg.GenerateDocumentation \
  -Dexec.args="src/main/resources/bpmn/all_elements.bpmn -s -o"
```

After running, check next to your BPMN file for the new `.html` or `.markdown` file.

## BPMN

## DMN

Borrowed the constants from https://github.com/camunda/camunda-bpm-platform/blob/master/model-api/dmn-model/src/main/java/org/camunda/bpm/model/dmn/impl/DmnModelConstants.java


## How it works
- JAXB unmarshals the BPMN XML into generated classes (based on the XSDs in `src/main/resources/xsd`).
- The tool walks Definitions root elements to collect:
  - Processes, Collaboration, Messages, Signals, Escalations, Categories, Errors
- A BpmnDocumentation data object holds everything to be rendered.
- FreeMarker templates under `src/main/resources/templates/{html|markdown}` produce the final document.
  - Main templates: `bpmn-documentation.ftl`
  - Utility macros: `bpmn-template-util.ftl`
  - Partial templates: processes, tasks, events, gateways, lanes, globals, collaboration, etc.

## Customizing templates
You can tailor the output by editing the FreeMarker templates:
- HTML templates: `src/main/resources/templates/html/`
- Markdown templates: `src/main/resources/templates/markdown/`
- Shared macros: `src/main/resources/templates/bpmn-template-util.ftl`
- Stylesheet used by HTML template: `src/main/resources/templates/style/markdown.css`

When you rebuild and re-run, your changes will reflect in the generated docs.

### Without rebuilding: `--template-dir` and `--style-file`

`--template-dir` (`-td`) points at a directory laid out like the bundled resources, so
`<dir>/bpmn/templates/html/bpmn-documentation.ftl` replaces the bundled BPMN HTML template. The
directory is searched first; every template you do not provide — including the ones your own
template `<#import>`s — is still taken from the jar, so you can override a single file.

`--style-file` (`-sf`) sets the stylesheet the generated HTML links to. Without it the HTML links
the bundled `../templates/style/markdown.css`.

```
mvn -q org.codehaus.mojo:exec-maven-plugin:3.5.0:java \
  -Dexec.mainClass=nl.onnoh.mdg.GenerateDocumentation \
  -Dexec.args="bpmn src/main/resources/bpmn/models/all_elements.bpmn \
    --template-dir ./my-templates --style-file ./my-style.css"
```

Both options work the same for the `bpmn` and the `dmn` subcommand. If the directory does not
exist, the bundled templates are used and a message is written to stderr.

## Tips
- Export an SVG image from your BPMN modeler and save it beside the BPMN file (same base name). The generated docs will embed/reference it.
- Alternatively, generate an SVG/PNG from BPMN programmatically using bpmn-io's bpmn-to-image: https://github.com/bpmn-io/bpmn-to-image/blob/main/README.md
- Use `--suppress-empty-sections` to keep the output lean for sparse diagrams.
- Use `--open-sections` to expand all collapsible sections in the HTML output.
- Author rich, marked-up documentation directly in your BPMN using the Camunda Modeler plugin "Rich Documentation Editor": https://github.com/OnnoH/camunda-modeler-plugin-rich-documentation-editor — the formatted documentation will be rendered by this generator.

## Troubleshooting
- File not found / not readable: ensure the path to the BPMN file is correct and accessible.
- Unknown elements warnings: the log may show warnings for elements/extensions not handled by the current parser; output will still be generated.
- Template not found: verify output format matches a folder under `src/main/resources/templates` (html or markdown).
- Java version errors: ensure you are using JDK 23, or adjust `pom.xml` to match your environment if needed.

## Development
- Open the project in your IDE with Maven support.
- Generated JAXB sources are placed under `target/generated-sources/xjc`.
- Main class: `nl.onnoh.mdg.GenerateDocumentation`.
- Logging: SLF4J Simple; set `-Dorg.slf4j.simpleLogger.defaultLogLevel=debug` to see verbose logs when running.

### Mutation testing
CI runs [PIT](https://pitest.org): it makes small changes to the compiled code and checks that a test fails for each one.
The build fails when the share of caught changes drops below `mutationThreshold` in `pom.xml`.
Raise that number when the tests get better; don't lower it to get a change through.

```
mvn test-compile org.pitest:pitest-maven:mutationCoverage
```

The report is `target/pit-reports/index.html`, and in CI the artifact `pit-report`.

## License
This project is licensed under the MIT License - see the LICENSE file for details.

## Acknowledgements
- BPMN 2.0 XML schemas
- DMN 1.3 XML schemas
- FreeMarker template engine
- Picocli CLI library
- JAXB and SLF4J

## Caveats
In the DMN13.xsd the `substitutionGroup="namedElement"` on the `definitions` element had to be removed, in order for
JAXB to generate the class. Find out how to solve this and leave the original specification intact.
