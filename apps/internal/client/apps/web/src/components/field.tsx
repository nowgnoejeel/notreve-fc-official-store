import { useId, type ComponentProps, type ReactNode } from 'react';

import { Select } from './select';

type FieldProps = { label: string; error?: string; className?: string };

const LABEL = 'pointer-events-none absolute left-3 top-1.5 text-xs text-muted';
const CONTROL = 'h-12.5 w-full rounded-[3px] border';

/**
 * 라벨과 오류 문구가 붙은 입력 칸. 값은 백엔드가 검사하므로 브라우저의 검사는 쓰지 않는다.
 * 아이콘을 넣으면 라벨은 화면 낭독기에만 알리고, 보이는 문구는 placeholder로 대신한다.
 * 라벨은 기본으로 칸 안에 두고, labelAbove면 칸 위에 둔다.
 */
export function Field({
  label,
  error,
  className,
  required,
  icon,
  labelAbove = false,
  ...props
}: FieldProps & { icon?: ReactNode; labelAbove?: boolean } & Omit<ComponentProps<'input'>, 'id'>) {
  const id = useId();
  const labelStyle = icon ? 'hidden' : labelAbove ? 'above' : 'inside';
  const style = {
    hidden: 'bg-[#fcfcfc] pl-10 pr-3 text-sm placeholder:text-muted',
    above: 'bg-[#fcfcfc] px-3',
    inside: 'bg-white px-3 pt-4',
  }[labelStyle];
  return (
    <FieldFrame
      id={id}
      label={label}
      error={error}
      className={className}
      required={required}
      labelStyle={labelStyle}
    >
      {icon && (
        <span aria-hidden="true" className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-muted">
          {icon}
        </span>
      )}
      <input
        placeholder={icon ? label : undefined}
        {...props}
        {...controlProps(id, error)}
        aria-required={required}
        className={`${CONTROL} ${borderOf(error)} ${style}`}
      />
    </FieldFrame>
  );
}

export function SelectField({
  label,
  error,
  className,
  labelAbove = false,
  ...props
}: FieldProps & { labelAbove?: boolean } & Omit<ComponentProps<'select'>, 'id'>) {
  const id = useId();
  return (
    <FieldFrame id={id} label={label} error={error} className={className} labelStyle={labelAbove ? 'above' : 'inside'}>
      <Select
        {...props}
        {...controlProps(id, error)}
        className={`w-full ${labelAbove ? '' : 'pt-4'} ${borderOf(error)}`}
      />
    </FieldFrame>
  );
}

/** 여러 줄 입력 칸. 글이 라벨 밑으로 지나가지 않게 라벨은 칸 위에 둔다. */
export function TextareaField({
  label,
  error,
  className,
  required,
  ...props
}: FieldProps & Omit<ComponentProps<'textarea'>, 'id'>) {
  const id = useId();
  return (
    <FieldFrame id={id} label={label} error={error} className={className} required={required} labelStyle="above">
      <textarea
        {...props}
        {...controlProps(id, error)}
        aria-required={required}
        className={`block w-full rounded-[3px] border bg-[#fcfcfc] px-3 py-2.5 ${borderOf(error)}`}
      />
    </FieldFrame>
  );
}

function FieldFrame({
  id,
  label,
  error,
  className = '',
  required = false,
  labelStyle = 'inside',
  children,
}: FieldProps & { id: string; required?: boolean; labelStyle?: 'hidden' | 'above' | 'inside'; children: ReactNode }) {
  return (
    <div className={className}>
      {labelStyle === 'above' && (
        <div className="mb-1.5 text-sm text-muted">
          {required && (
            <span aria-hidden="true" className="mr-1 text-required">
              *
            </span>
          )}
          <label htmlFor={id}>{label}</label>
        </div>
      )}
      <div className="relative">
        {children}
        {labelStyle !== 'above' && (
          <label htmlFor={id} className={labelStyle === 'hidden' ? 'sr-only' : LABEL}>
            {label}
            {required && <span aria-hidden="true"> *</span>}
          </label>
        )}
      </div>
      {error && (
        <p id={errorId(id)} role="alert" className="mt-1 text-[13px] text-danger">
          {error}
        </p>
      )}
    </div>
  );
}

function controlProps(id: string, error: string | undefined) {
  return { id, 'aria-invalid': error ? true : undefined, 'aria-describedby': error ? errorId(id) : undefined };
}

function errorId(id: string): string {
  return `${id}-error`;
}

function borderOf(error: string | undefined): string {
  return error ? 'border-danger' : 'border-control';
}
