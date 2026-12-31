// 실행 중인 스토어의 API 문서로 openapi.json과 schema.d.ts를 만든다.
import { writeFile } from 'node:fs/promises';
import openapiTS, { astToString } from 'openapi-typescript';

const url = `${process.env.API_URL ?? 'http://localhost:8080'}/v3/api-docs`;
const response = await fetch(url);
if (!response.ok) {
  throw new Error(`API 문서를 받지 못했습니다: ${url} ${response.status}`);
}

const document = await response.json();
// 서버 주소는 실행한 곳에 따라 달라지므로 뺀다.
delete document.servers;

const root = new URL('../', import.meta.url);
await writeFile(new URL('openapi.json', root), `${JSON.stringify(document, null, 2)}\n`);
await writeFile(
  new URL('src/schema.d.ts', root),
  `// 생성 파일이다. 고치지 말고 npm run api:generate를 실행한다.\n${astToString(await openapiTS(document))}`,
);
