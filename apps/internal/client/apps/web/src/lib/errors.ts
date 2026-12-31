import { commonMessages } from './labels';

/** 백엔드가 응답한 오류. 응답을 받지 못했으면 status는 0, 백엔드의 형식이 아니면 code는 null이다. */
export class ApiError extends Error {
  readonly status: number;
  readonly code: string | null;
  /** 입력 칸 이름별 문구 */
  readonly fieldErrors: Record<string, string>;
  /** 오류마다 더 담기는 값. 예: 바뀐 총액 */
  readonly properties: Record<string, unknown>;

  constructor(
    status: number,
    {
      code = null,
      message = commonMessages.unexpectedError,
      fieldErrors = {},
      properties = {},
    }: {
      code?: string | null;
      message?: string;
      fieldErrors?: Record<string, string>;
      properties?: Record<string, unknown>;
    } = {},
  ) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.code = code;
    this.fieldErrors = fieldErrors;
    this.properties = properties;
  }
}

type Problem = {
  code: string;
  detail: string;
  errors?: { field: string; message: string }[];
  [name: string]: unknown;
};

const STANDARD_FIELDS = new Set(['type', 'title', 'status', 'detail', 'instance', 'code', 'errors']);

export async function toApiError(response: Response): Promise<ApiError> {
  const body: unknown = await response.json().catch(() => null);
  if (!isProblem(body)) {
    return new ApiError(response.status);
  }
  const fieldErrors: Record<string, string> = {};
  for (const { field, message } of body.errors ?? []) {
    fieldErrors[field] ??= message;
  }
  return new ApiError(response.status, {
    code: body.code,
    message: body.detail,
    fieldErrors,
    properties: Object.fromEntries(Object.entries(body).filter(([name]) => !STANDARD_FIELDS.has(name))),
  });
}

function isProblem(body: unknown): body is Problem {
  return (
    typeof body === 'object' &&
    body !== null &&
    'code' in body &&
    typeof body.code === 'string' &&
    'detail' in body &&
    typeof body.detail === 'string'
  );
}
