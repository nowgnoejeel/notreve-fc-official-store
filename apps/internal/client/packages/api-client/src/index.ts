import createClient, { type Client } from 'openapi-fetch';

import type { paths } from './schema';

export type { components, operations, paths } from './schema';

export type ApiClient = Client<paths>;

export function createApiClient(options: { baseUrl: string; fetch?: typeof fetch }): ApiClient {
  return createClient<paths>(options);
}
