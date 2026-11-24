// Assembles SUSHI output (fsh-generated/resources) into a FHIR NPM package directory:
//   <out>/package/package.json, <out>/package/*.json (conformance), <out>/package/example/*.json
// Usage: node assemble-package.mjs <sushi-project-dir> <out-dir> <packageId> <version> <repo> <commit> <sushiVersion>
import { readFileSync, writeFileSync, mkdirSync, readdirSync, copyFileSync } from 'node:fs';
import { join } from 'node:path';

const [projectDir, outDir, packageId, version, repo, commit, sushiVersion] = process.argv.slice(2);
if (!sushiVersion) {
  console.error(
    'usage: assemble-package.mjs <project> <out> <id> <version> <repo> <commit> <sushiVersion>',
  );
  process.exit(2);
}

const resourcesDir = join(projectDir, 'fsh-generated', 'resources');
const pkgDir = join(outDir, 'package');
mkdirSync(join(pkgDir, 'example'), { recursive: true });

const CONFORMANCE = new Set([
  'StructureDefinition',
  'CodeSystem',
  'ValueSet',
  'ImplementationGuide',
  'CapabilityStatement',
  'SearchParameter',
  'OperationDefinition',
  'ConceptMap',
  'NamingSystem',
]);
const index = { 'index-version': 1, files: [] };
const exampleIndex = { 'index-version': 1, files: [] };
let ig;

for (const file of readdirSync(resourcesDir)
  .filter((f) => f.endsWith('.json'))
  .sort()) {
  const res = JSON.parse(readFileSync(join(resourcesDir, file), 'utf8'));
  const isConformance = CONFORMANCE.has(res.resourceType);
  copyFileSync(
    join(resourcesDir, file),
    join(isConformance ? pkgDir : join(pkgDir, 'example'), file),
  );
  const entry = {
    filename: file,
    resourceType: res.resourceType,
    id: res.id,
    url: res.url,
    version: res.version,
    kind: res.kind,
    type: res.type,
  };
  (isConformance ? index : exampleIndex).files.push(entry);
  if (res.resourceType === 'ImplementationGuide') ig = res;
}
if (!ig) throw new Error('No ImplementationGuide resource found in SUSHI output');

const dependencies = { 'hl7.fhir.r4.core': '4.0.1' };
for (const d of ig.dependsOn ?? []) dependencies[d.packageId] = d.version;

const pkg = {
  name: packageId,
  version,
  type: 'fhir.ig',
  canonical: ig.url.replace(/\/ImplementationGuide\/.*$/, ''),
  url: ig.url.replace(/\/ImplementationGuide\/.*$/, ''),
  title: ig.title,
  description: ig.description,
  fhirVersions: ig.fhirVersion,
  dependencies,
  author: ig.publisher,
  license: ig.license,
  // Provenance: this package was assembled by GWENA's tools/ig-build, not published by DHA.
  'x-build': {
    source: repo,
    commit,
    builder: `fsh-sushi@${sushiVersion} + gwena tools/ig-build`,
    official: false,
  },
};
writeFileSync(join(pkgDir, 'package.json'), JSON.stringify(pkg, null, 2) + '\n');
writeFileSync(join(pkgDir, '.index.json'), JSON.stringify(index, null, 2) + '\n');
writeFileSync(join(pkgDir, 'example', '.index.json'), JSON.stringify(exampleIndex, null, 2) + '\n');
console.log(
  `${packageId}#${version}: ${index.files.length} conformance resources, ${exampleIndex.files.length} examples; depends on ${JSON.stringify(dependencies)}`,
);
