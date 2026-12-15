const fs = require('fs');
const path = require('path');

// The arguments: the mode, "check" or "update", the bundle, the result file of the check or "-", then for each pair
// its schema, its configuration and its effective file, or "-" when the pair has none.
const [mode, bundle, resultFile, ...files] = process.argv.slice(2);
const playground = require(path.resolve(bundle)).xdl.playground;

const problems = [];
const checked = [];
for (let i = 0; i < files.length; i += 3) {
  const [schemaFile, configFile, effectiveFile] = [files[i], files[i + 1], files[i + 2]];
  const schema = fs.readFileSync(schemaFile, 'utf8');
  const config = fs.readFileSync(configFile, 'utf8');
  const result = JSON.parse(playground.validate(schema, config));
  for (const [file, diagnostics] of [[schemaFile, result.schemaDiagnostics], [configFile, result.configDiagnostics]]) {
    for (const d of diagnostics) {
      problems.push(`${file}:${d.line}:${d.column}: ${d.severity}: ${d.message}`);
    }
  }
  if (playground.formatSchema(schema) !== schema) {
    problems.push(`${schemaFile}: not in the canonical format`);
  }
  if (playground.formatConfig(config) !== config) {
    problems.push(`${configFile}: not in the canonical format`);
  }
  checked.push(schemaFile, configFile);
  if (effectiveFile !== '-') {
    if (mode === 'update') {
      fs.mkdirSync(path.dirname(effectiveFile), { recursive: true });
      fs.writeFileSync(effectiveFile, result.effective);
    } else if (!fs.existsSync(effectiveFile) || fs.readFileSync(effectiveFile, 'utf8') !== result.effective) {
      problems.push(`${effectiveFile}: differs from the effective definition of ${configFile}. Run ./gradlew updateSnippets.`);
    }
    checked.push(effectiveFile);
  }
}

if (problems.length > 0) {
  console.error(problems.join('\n'));
  process.exit(1);
}
if (mode === 'check') {
  fs.writeFileSync(resultFile, checked.join('\n') + '\n');
}
