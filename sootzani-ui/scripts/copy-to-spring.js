const fs = require('node:fs');
const path = require('node:path');

const source = path.resolve(__dirname, '../dist/sootzani-aa-ui/browser');
const target = path.resolve(__dirname, '../../trusted-taxpayers-rs/src/main/resources/static/aa');

if (!fs.existsSync(path.join(source, 'index.html'))) {
  throw new Error(`Angular browser output was not found at ${source}`);
}
fs.mkdirSync(target, { recursive: true });
fs.cpSync(source, target, { recursive: true });
console.log(`Angular A&A assets copied to ${target}`);
