import Link from 'next/link';
import { useId, type ComponentProps, type ReactNode } from 'react';

export function BackLink({ href, children }: { href: string; children: ReactNode }) {
  return (
    <Link href={href} className="mb-2 inline-block text-sm text-link underline-offset-4 hover:underline">
      <span aria-hidden="true">← </span>
      {children}
    </Link>
  );
}

/** @param children 제목 옆에 둘 상태나 버튼 */
export function PageTitle({ title, children }: { title: string; children?: ReactNode }) {
  return (
    <div className="mb-5.5 flex flex-wrap items-center justify-between gap-x-4 gap-y-3">
      <h1 className="text-2xl font-semibold wrap-anywhere">{title}</h1>
      {children}
    </div>
  );
}

/**
 * 처리 결과의 알림. 화면이 길어 아래쪽에서 처리해도 보이게 위쪽에 붙어 있는다.
 *
 * @param error 보여줄 곳이 따로 없는 오류
 */
export function Notice({ message, error = null }: { message: string | null; error?: Error | null }) {
  const style = 'mb-4.5 px-3.5 py-2.5 text-sm font-semibold';
  return (
    <div className="sticky top-0 z-10">
      <div role="status">{message && <p className={`${style} bg-[#eaf4e9] text-success`}>{message}</p>}</div>
      {error && (
        <p role="alert" className={`${style} bg-[#fbeaea] text-danger`}>
          {error.message}
        </p>
      )}
    </div>
  );
}

export function Section({ title, children }: { title: string; children: ReactNode }) {
  const titleId = useId();
  return (
    <section aria-labelledby={titleId} className="border-t border-line py-5.5">
      <h2 id={titleId} className="mb-3.5 font-semibold">
        {title}
      </h2>
      {children}
    </section>
  );
}

export function CheckOption({
  label,
  description,
  ...props
}: { label: string; description?: string } & Omit<ComponentProps<'input'>, 'id' | 'type' | 'className'>) {
  const descriptionId = useId();
  return (
    <div className="flex items-start gap-2.5 text-sm">
      <label className="flex cursor-pointer items-start gap-2.5 has-disabled:cursor-default has-disabled:text-muted">
        <input
          {...props}
          type="checkbox"
          aria-describedby={description ? descriptionId : undefined}
          className="mt-0.5 size-4.5 shrink-0 accent-black"
        />
        {label}
      </label>
      {description && (
        <span id={descriptionId} className="text-muted">
          {description}
        </span>
      )}
    </div>
  );
}
