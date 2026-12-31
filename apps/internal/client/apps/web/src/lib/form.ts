import { ApiError } from './errors';

export function textOf(form: FormData, name: string): string {
  return String(form.get(name) ?? '');
}

export function fieldErrorsOf(error: Error | null): Record<string, string> {
  return error instanceof ApiError ? error.fieldErrors : {};
}

/** 칸 아래에 보여줄 문구가 없을 때만 폼 전체의 오류로 보여준다. */
export function formErrorOf(error: Error | null): Error | null {
  return Object.keys(fieldErrorsOf(error)).length > 0 ? null : error;
}
