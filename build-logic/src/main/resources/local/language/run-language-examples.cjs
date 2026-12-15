const fs = require('fs');
const path = require('path');

const [bundle, planFile, resultFile] = process.argv.slice(2);
const playground = require(path.resolve(bundle)).xdl.playground;
const plan = JSON.parse(fs.readFileSync(planFile, 'utf8'));
const read = (file) => fs.readFileSync(file.path, 'utf8');
const results = {};
for (const run of plan.runs) {
  const result = { messages: [], effective: {}, notCanonical: [] };
  for (const file of run.files.filter((f) => run.canonical && run.own.includes(f.name))) {
    const text = read(file);
    const formatted = file.kind === 'schema' ? playground.formatSchema(text) : playground.formatConfig(text);
    if (formatted !== text) {
      result.notCanonical.push(file.name);
    }
  }
  if (run.tool === 'bundle') {
    const schema = read(run.files.find((f) => f.kind === 'schema'));
    const configs = run.files.filter((f) => f.kind === 'config');
    const first = JSON.parse(playground.validate(schema, configs.length > 0 ? read(configs[0]) : ''));
    result.messages.push(...first.schemaDiagnostics.map((d) => d.message));
    for (const config of configs) {
      const validated = JSON.parse(playground.validate(schema, read(config)));
      result.messages.push(...validated.configDiagnostics.map((d) => d.message));
      if (validated.effective) {
        result.effective[config.name] = validated.effective;
      }
    }
  }
  results[run.id] = result;
}
fs.writeFileSync(resultFile, JSON.stringify(results, null, 1) + '\n');
