import { randomBytes } from 'node:crypto';
import { copyFileSync, constants, existsSync, readFileSync, writeFileSync } from 'node:fs';

const envFile = new URL('../.env', import.meta.url);
const template = new URL('../.env.example', import.meta.url);

if (!existsSync(envFile)) {
    copyFileSync(template, envFile, constants.COPYFILE_EXCL);
}

const config = readFileSync(envFile, 'utf8');
const secretLine = /^([ \t]*JWT_SECRET[ \t]*=[ \t]*)([^\r\n]*)/gm;
const entries = [...config.matchAll(secretLine)];

if (entries.length > 1) {
    throw new Error('Define JWT_SECRET una sola vez en backend/.env.');
}

const current = (entries[0]?.[2] ?? '').trim();
if (current && current !== '""' && current !== "''" && !current.startsWith('#')) {
    console.log('JWT_SECRET ya está configurado en backend/.env.');
} else {
    const secret = randomBytes(32).toString('base64');
    const updated = entries.length
        ? config.replace(secretLine, (_, prefix) => prefix + secret)
        : config + (config.endsWith('\n') || !config ? '' : '\n') + `JWT_SECRET=${secret}\n`;

    writeFileSync(envFile, updated, { encoding: 'utf8', mode: 0o600 });
    console.log('JWT_SECRET generado en backend/.env.');
}
